"""验收数据覆盖、评分边界、并发日志、HTTP错误和模型重试；不冒充真实模型评测。"""
import asyncio
from collections import Counter
import json

import httpx
from langchain_core.messages import HumanMessage
from langchain_openai import ChatOpenAI
import pytest

from app.evaluation.dataset import build_dataset
from app.evaluation.scoring import score_response
from app.observability.review_trace import TraceRecorder, read_events, span, trace_session, traced
from app.settings import Settings
import app.main as main_module
import app.model.deepseek as model_module


def test_dataset_matrix_and_valid_python():
    """每题四种场景、三个错误变体；正确答案先过语法，异常语法单独标明。"""
    cases,contracts=build_dataset()
    assert len(cases)==60 and len(contracts)==6
    for question in range(1,11):
        rows=[c for c in cases if c['question']==question]
        assert Counter(c['scenario'] for c in rows)=={'normal':1,'incorrect':3,'boundary':1,'exception':1}
    for case in cases:
        if case['request']['language']=='python':
            for file in case['request'].get('files',[]) or [{'path':'fixture','content':case['request']['code']}]:
                if not case['request']['compile_output']:
                    compile(file['content'],file['path'],'exec')
    assert any(c['request'].get('files') for c in cases)
    assert any(len(c['request'].get('failed_cases',[]))>1 for c in cases)
    for question in range(1,11):
        rows=[c for c in cases if c['question']==question]
        normal=next(c for c in rows if c['scenario']=='normal')
        boundary=next(c for c in rows if c['scenario']=='boundary')
        assert normal['request']!=boundary['request']


@pytest.mark.asyncio
async def test_parallel_context_and_complete_blob_redaction(tmp_path):
    """异步任务及工作线程隔离父span，完整大上下文可回读，真实密钥不能落盘。"""
    @traced('tool','local.operation')
    def work(value):
        return value
    async def run(name):
        recorder=TraceRecorder(tmp_path,name,secrets=('actual-secret',))
        with trace_session(recorder),span('request',name) as complete:
            complete(await asyncio.to_thread(work,{'name':name,'text':'x'*20000,
                'api_key':'actual-secret','public':'contains actual-secret','reasoning_content':'private'}))
    await asyncio.gather(run('left'),run('right'))
    for name in ['left','right']:
        events=read_events(tmp_path/name,resolve_blobs=True)
        tool_end=next(e for e in events if e['kind']=='tool' and e['phase']=='end')
        assert tool_end['payload']['name']==name
        assert len(tool_end['payload']['text'])==20000
        assert 'actual-secret' not in json.dumps(events)
        assert tool_end['payload']['reasoning_content']=='[PRIVATE_REASONING_NOT_RECORDED]'
        assert tool_end['parent_span_id']==events[0]['span_id']


@pytest.mark.asyncio
async def test_http_trace_covers_validation_and_configuration_failures(tmp_path,monkeypatch):
    """422与503都保存请求和终态；非法ID与重复ID禁止覆盖旧日志。"""
    settings=Settings(_env_file=None,deepseek_api_key='',internal_token='',
        evaluation_trace_enabled=True,evaluation_trace_path=str(tmp_path))
    monkeypatch.setattr(main_module,'get_settings',lambda:settings)
    monkeypatch.setattr(main_module.app.state,'settings',settings,raising=False)
    monkeypatch.setattr(main_module.app.state,'review_agent',None,raising=False)
    async with httpx.AsyncClient(transport=httpx.ASGITransport(app=main_module.app),base_url='http://test') as client:
        response=await client.post('/api/v1/code-reviews',json={},headers={'X-Evaluation-Trace-Id':'invalid-request'})
        assert response.status_code==422
        response=await client.post('/api/v1/code-reviews',json={'exercise_id':1,'language':'python','code':'x=1'},headers={'X-Evaluation-Trace-Id':'no-model'})
        assert response.status_code==503
        for name,status in [('invalid-request',422),('no-model',503)]:
            events=read_events(tmp_path/name)
            assert events[0]['kind']=='request'
            assert events[-1]['payload']['status_code']==status
        assert (await client.post('/api/v1/code-reviews',json={},headers={'X-Evaluation-Trace-Id':'no-model'})).status_code==409
        assert (await client.post('/api/v1/code-reviews',json={},headers={'X-Evaluation-Trace-Id':'../escape'})).status_code==409


@pytest.mark.asyncio
async def test_explicit_model_retry_and_usage_recorded(tmp_path,monkeypatch):
    """前两次429、第三次成功，记录三次真实调用和两次等待，不使用SDK隐式重试。"""
    calls=[]
    def respond(request):
        calls.append(json.loads(request.content))
        if len(calls)<3:
            return httpx.Response(429,json={'error':{'message':'slow down','type':'rate_limit'}})
        return httpx.Response(200,json={'id':'test','object':'chat.completion','created':1,'model':'fixture',
            'usage':{'prompt_tokens':10,'completion_tokens':5,'total_tokens':15},
            'choices':[{'index':0,'finish_reason':'stop','message':{'role':'assistant','content':'{"summary":"ok"}'}}]})
    async def no_wait(seconds):
        return None
    monkeypatch.setattr(model_module.asyncio,'sleep',no_wait)
    async with httpx.AsyncClient(transport=httpx.MockTransport(respond)) as client:
        monkeypatch.setattr(model_module,'ChatOpenAI',lambda **kwargs:ChatOpenAI(http_async_client=client,**kwargs))
        model=model_module.DeepSeekModel(Settings(_env_file=None,deepseek_api_key='test-secret',model_max_retries=2))
        with trace_session(TraceRecorder(tmp_path,'retry',secrets=('test-secret',))):
            assert (await model.review([HumanMessage(content='x=1')])).summary=='ok'
    events=read_events(tmp_path/'retry',resolve_blobs=True)
    assert len(calls)==3
    assert sum(e['kind']=='retry' for e in events)==2
    assert sum(e['kind']=='model' and e['phase']=='error' for e in events)==2
    assert next(e for e in events if e['kind']=='model' and e['phase']=='end')['payload']['raw']['usage_metadata']['total_tokens']==15
    assert 'test-secret' not in json.dumps(events)


def test_score_separates_failure_false_positive_and_invalid_judge():
    """错误状态没有质量分；正常答案的无依据诊断不能因字段完整获得通过。"""
    cases,_=build_dataset()
    case=cases[0]
    failed=score_response(case,503,{},True)
    assert failed['quality_score'] is None and failed['effective_score']==0
    body={'summary':'没有问题','knowledge_versions':{'adaptive':'a','corrective':'c','self':'s'}}
    assert score_response(case,200,body,True)['passed']
    body['diagnoses']=[{'category':'runtime','reason':'int 一定溢出','evidence':'猜测',
        'trigger_condition':'所有输入','suggested_fix':'改类型','file_path':'Solution.java','line':4}]
    assert score_response(case,200,body,True)['false_positive_indices']==[0]
    assert not score_response(case,200,body,True)['passed']
    invalid={'matches':[{'issue_id':'invented','diagnosis_index':0,'reason':'bad'}],
             'evidence_quality':1,'fix_quality':1,'explanation':'invalid mapping'}
    with pytest.raises(ValueError):
        score_response(case,200,body,True,invalid)


def test_long_trace_path_and_non_issue_classification(tmp_path):
    """Windows长blob路径可读；无缺陷说明与真正误报分别计数。"""
    root=tmp_path/('deep-'+'x'*80)/('nested-'+'y'*80)
    recorder=TraceRecorder(root,'long-trace')
    recorder.emit('model','test','end',{'content':'z'*20000})
    assert len(read_events(root/'long-trace',True)[0]['payload']['content'])==20000
    cases,_=build_dataset()
    body={'summary':'correct','knowledge_versions':{'adaptive':'a','corrective':'c','self':'s'},
        'diagnoses':[{'category':'no_defect_found','reason':'未发现问题','file_path':'Solution.java','line':4}]}
    judgment={'matches':[],'supported_extra_indices':[],'non_issue_indices':[0],
              'evidence_quality':1,'fix_quality':1,'explanation':'无问题说明混入diagnoses'}
    score=score_response(cases[0],200,body,True,judgment)
    assert score['false_positive_indices']==[] and score['non_issue_diagnosis_indices']==[0]
    assert score['precision']==1 and not score['passed']
