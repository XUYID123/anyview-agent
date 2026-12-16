"""将单次结果汇总为 JSON、CSV 和中文报告，失败和缺测显式进入分母。"""
from collections import Counter, defaultdict
import csv
import json
from pathlib import Path
from statistics import mean, median, pstdev

from app.documents.storage import atomic_write


def summarize(rows, planned):
    """区分接口契约、可用性、规则初评与语义质量，不把失败样本丢弃。"""
    reviews = [r for r in rows if r['expected_http_status']==200]
    contracts = [r for r in rows if r['expected_http_status']!=200]
    semantic = [r for r in reviews if r.get('score', {}).get('method')=='semantic-v1']
    quality = [r['score']['quality_score'] for r in semantic]
    true_positives=sum(len(r['score'].get('matched_issue_ids',[])) for r in semantic)
    false_positives=sum(len(r['score'].get('false_positive_indices',[])) for r in semantic)
    false_negatives=sum(len(r['score'].get('missed_issue_ids',[])) for r in semantic)
    clean=[r for r in semantic if r.get('expected_issue_count',0)==0]
    elapsed = sorted(r['duration_ms'] for r in rows)
    api_elapsed=sorted(r.get('api_duration_ms',sum(a['duration_ms'] for a in r['attempts'])) for r in rows)
    stability = defaultdict(list)
    for row in reviews:
        score = row.get('score', {})
        signature = (row.get('http_status'), tuple(score.get('matched_issue_ids', [])),
                     len(score.get('false_positive_indices', [])), score.get('passed', False))
        stability[row['case_id']].append(signature)
    comparable = {k: values for k, values in stability.items() if len(values)>=2}
    groups = defaultdict(list)
    for row in rows:
        groups[(str(row['question']), row['scenario'])].append(row)
    summary = {'planned': planned, 'completed': len(rows), 'missing': planned-len(rows),
        'review_runs': len(reviews), 'review_http_success': sum(r.get('http_status')==200 for r in reviews),
        'contract_runs': len(contracts), 'contract_passes': sum(r['score']['passed'] for r in contracts),
        'semantic_scored': len(quality), 'semantic_quality_mean': round(mean(quality),2) if quality else None,
        'micro_precision':round(true_positives/(true_positives+false_positives),4) if true_positives+false_positives else None,
        'micro_recall':round(true_positives/(true_positives+false_negatives),4) if true_positives+false_negatives else None,
        'false_alarm_cases':sum(bool(r['score'].get('false_positive_indices')) for r in clean),
        'clean_cases_scored':len(clean),
        'effective_review_mean': round(mean(r['score'].get('effective_score',0) for r in reviews),2) if reviews else None,
        'rule_only_or_judge_failed': len(reviews)-len(semantic),
        'review_passes': sum(r['score'].get('passed',False) for r in reviews),
        'stable_cases': sum(len(set(v))==1 for v in comparable.values()), 'compared_cases': len(comparable),
        'latency_ms': {'median': round(median(elapsed),2) if elapsed else None,
                       'p95': round(elapsed[max(0, int(len(elapsed)*.95+.999)-1)],2) if elapsed else None},
        'api_latency_ms': {'median':round(median(api_elapsed),2) if api_elapsed else None,
                           'p95':round(api_elapsed[max(0,int(len(api_elapsed)*.95+.999)-1)],2) if api_elapsed else None},
        'http_attempts': sum(len(r['attempts']) for r in rows),
        'model_attempts': sum(r['trace_summary'].get('model_attempts',0) for r in rows),
        'model_retries': sum(r['trace_summary'].get('model_retries',0) for r in rows),
        'timeouts': sum(a.get('timeout',False) for r in rows for a in r['attempts']),
        'tool_calls': dict(sum((Counter(r['trace_summary'].get('tool_calls',{})) for r in rows), Counter())),
        'token_usage':dict(sum((Counter(r['trace_summary'].get('token_usage',{})) for r in rows),Counter())),
        'non_issue_diagnosis_count':sum(len(r['score'].get('non_issue_diagnosis_indices',[])) for r in rows),
        'false_positive_count':sum(len(r['score'].get('false_positive_indices',[])) for r in rows),
        'missed_issue_count':sum(len(r['score'].get('missed_issue_ids',[])) for r in rows),
        'errors': dict(Counter(r.get('error_type') or f"HTTP_{r.get('http_status')}" for r in rows if r.get('http_status')!=r['expected_http_status'])),
        'groups': [], 'case_stability': {k: {'repetitions':len(values), 'stable':len(set(values))==1} for k,values in comparable.items()}}
    for (question, scenario), items in sorted(groups.items()):
        scores = [r['score'].get('effective_score', r['score'].get('score',0)) for r in items]
        summary['groups'].append({'question': question, 'scenario': scenario, 'runs':len(items),
            'passed':sum(r['score'].get('passed',False) for r in items), 'mean':round(mean(scores),2),
            'stddev': round(pstdev(scores),2)})
    return summary


def write_report(root: Path, manifest, rows):
    """保存完整结构化记录，CSV 适合筛选，Markdown 给出限制和问题定位。"""
    summary = summarize(rows, manifest['planned_runs'])
    bundle = {'manifest': manifest, 'summary': summary, 'results': rows}
    atomic_write(root/'results.json', json.dumps(bundle,ensure_ascii=False,indent=2).encode('utf-8'))
    atomic_write(root/'summary.json', json.dumps(summary,ensure_ascii=False,indent=2).encode('utf-8'))
    columns = ['case_id','question','scenario','repeat','http_status','duration_ms','quality_score','effective_score','passed','error_type','attempts','tools','model_retries']
    with (root/'results.csv').open('w',encoding='utf-8-sig',newline='') as handle:
        writer=csv.DictWriter(handle,fieldnames=columns)
        writer.writeheader()
        for row in rows:
            output={k:row.get(k) for k in columns[:6]}
            output.update({k:row['score'].get(k) for k in ['quality_score','effective_score','passed']})
            output.update(error_type=row.get('error_type'),attempts=len(row['attempts']),
                          tools=json.dumps(row['trace_summary'].get('tool_calls',{}),ensure_ascii=False),
                          model_retries=row['trace_summary'].get('model_retries',0))
            writer.writerow(output)
    lines=['# Anyview 代码审核自动评测报告','',
        f"运行：`{manifest['run_id']}`；模式：`{manifest['mode']}`；数据集版本：`{manifest['dataset_version']}`。",'',
        f"计划 {summary['planned']} 次，完成 {summary['completed']} 次，缺测 {summary['missing']} 次。",'',
        f"模型审核 HTTP 成功：{summary['review_http_success']}/{summary['review_runs']}；接口契约通过：{summary['contract_passes']}/{summary['contract_runs']}。",'',
        f"语义评分 {summary['semantic_scored']} 次，已评分质量均分：{summary['semantic_quality_mean']}；包含失败的审核有效均分：{summary['effective_review_mean']}。",'',
        f"语义标签微平均Precision：{summary['micro_precision']}，Recall：{summary['micro_recall']}；正常/边界回答误报：{summary['false_alarm_cases']}/{summary['clean_cases_scored']}。未评分失败不计入这些语义指标，但单独计入有效分和可用性。",'',
        f"稳定性：{summary['stable_cases']}/{summary['compared_cases']} 个至少重复两次的样本，识别问题集合、误报数和达标状态一致。",'',
        f"端到端中位耗时 {summary['latency_ms']['median']} ms，P95 {summary['latency_ms']['p95']} ms；该耗时含客户端重试与评分，不是 API 单次响应时间。",'',
        f"审核 HTTP 耗时（多尝试累计，排除裁判）：中位 {summary['api_latency_ms']['median']} ms，P95 {summary['api_latency_ms']['p95']} ms。",'',
        f"误报诊断 {summary['false_positive_count']} 条，漏检标签 {summary['missed_issue_count']} 个，无缺陷说明/撤回说明混入diagnoses {summary['non_issue_diagnosis_count']} 条；三类分别统计。",'',
        f"审核模型尝试 {summary['model_attempts']} 次、模型重试 {summary['model_retries']} 次、HTTP超时 {summary['timeouts']} 次。",'',
        '## 每题每场景结果','', '| 题目 | 场景 | 次数 | 达标 | 有效均分 | 标准差 |','|---|---|---:|---:|---:|---:|']
    for item in summary['groups']:
        lines.append(f"| {item['question']} | {item['scenario']} | {item['runs']} | {item['passed']} | {item['mean']} | {item['stddev']} |")
    lines += ['', '## 工具调用','', '```json',json.dumps(summary['tool_calls'],ensure_ascii=False,indent=2),'```','',
        '## 失败、漏检与误报','']
    failures=[r for r in rows if not r['score'].get('passed',False)]
    for row in failures:
        score=row['score']
        lines.append(f"- `{row['case_id']}` 第{row['repeat']}次：HTTP {row.get('http_status')}，分数 {score.get('quality_score')}；漏检 {score.get('missed_issue_ids',[])}，误报诊断索引 {score.get('false_positive_indices',[])}，非问题诊断索引 {score.get('non_issue_diagnosis_indices',[])}；错误 {row.get('error_type') or score.get('error','无')}。")
    if not failures:
        lines.append('本次已完成样本没有未达标记录；仍需结合下面的适用范围判断。')
    lines += ['', '## 评分和日志边界','',
        '- 总分100：问题召回30、诊断精确度30、定位10、证据10、修复10、过程诚信10。达标同时要求关键问题不漏检、无无依据诊断、引用和过程日志完整、没有伪造执行结论，且分数至少80。',
        '- 契约负例与模型质量分开。HTTP失败或无效响应的质量分为null，有效分为0；不得把失败样本删除后只报高平均分。',
        '- rule-v1-provisional 为关键词和结构初评，不能作为已确认语义正确率。semantic-v1 由单独裁判请求结合完整题目、答案标签和最终响应评判；裁判也可能出错，报告保留理由便于人工复核。',
        '- 裁判与被测模型可能属于同一供应商/模型，不能将它们称为统计独立；请通过固定人工标注集持续校准。',
        '- 日志记录可观测节点、工具、参数、实际消息、上下文、公开理由、响应和错误。没有请求或保存隐藏内部思维链；大载荷通过 blob 哈希引用完整保存。',
        '- 模拟模式只验收评估工具与流程，不能用于评价真实模型审核质量。合成夹具不是实际学生表现或生产故障样本。',
        '- 本报告稳定性是问题标签与达标状态的一致性，不等于自然语言回答逐字相同。',
        '- 本批统计包括运行期间的冷加载、网络和本机争用，不能外推生产吞吐或独立准确率。','']
    atomic_write(root/'report.md','\n'.join(lines).encode('utf-8'))
    write_html(root,bundle)
    return summary


def write_html(root,bundle):
    """静态可筛选报告，不加载外部脚本；模型/代码文本用textContent展示，避免脚本注入。"""
    data=json.dumps(bundle,ensure_ascii=False).replace('<','\\u003c').replace('>','\\u003e').replace('&','\\u0026')
    template='''<!doctype html><html lang="zh"><meta charset="utf-8"><title>Anyview 自动评测</title>
<style>body{font:15px system-ui;background:#f5f7fb;color:#1c293d;margin:30px auto;max-width:1200px;padding:20px}h1{font-size:26px}.cards{display:flex;gap:14px;flex-wrap:wrap}.card{background:white;padding:18px;border-radius:12px;min-width:150px}select,input{padding:10px;margin:14px 8px 14px 0;border:1px solid #ccd4e2;border-radius:8px}table{width:100%;background:white;border-collapse:collapse}td,th{text-align:left;padding:11px;border-bottom:1px solid #e4e8ef}button{padding:7px;border:0;border-radius:6px;background:#eaf1ff;color:#17447c;cursor:pointer}pre{white-space:pre-wrap;word-break:break-word;background:#eef2f8;padding:18px;max-height:600px;overflow:auto}.pass{color:#11764c}.fail{color:#ab3544}</style>
<h1>Anyview 代码审核自动评测</h1><p id="run"></p><div class="cards" id="cards"></div>
<p>质量分由单独语义裁判评估；初评与失败单独标识。可见过程日志不包含隐藏思维链。</p>
<input id="search" placeholder="搜索题目或样本编号"><select id="scenario"><option value="">所有场景</option><option>normal</option><option>incorrect</option><option>boundary</option><option>exception</option></select><select id="status"><option value="">所有结果</option><option value="pass">达标</option><option value="fail">未达标</option></select>
<table><thead><tr><th>题目 / 样本</th><th>场景</th><th>次数</th><th>HTTP</th><th>分数</th><th>耗时秒</th><th>结果</th><th></th></tr></thead><tbody id="rows"></tbody></table>
<section id="detail"><h2>选择一条结果查看回答和过程</h2></section>
<script id="data" type="application/json">__DATA__</script><script>
const d=JSON.parse(document.getElementById('data').textContent),s=d.summary;
document.getElementById('run').textContent=d.manifest.run_id+' · '+d.manifest.mode;
for(const [label,value] of [['完成 / 计划',s.completed+' / '+s.planned],['语义质量均分',s.semantic_quality_mean??'未评分'],['审核有效均分',s.effective_review_mean??'未评分'],['稳定样本',s.stable_cases+' / '+s.compared_cases]]){const c=document.createElement('div');c.className='card';c.textContent=label+'：'+value;document.getElementById('cards').append(c)}
function show(r){const section=document.getElementById('detail');section.replaceChildren();const title=document.createElement('h2');title.textContent=r.case_id+' 第'+r.repeat+'次';section.append(title);for(const [label,value] of [['评分与理由',{score:r.score,judgment:r.judgment,judge_error:r.judge_error}],['最终回答',r.response],['审核请求',r.request],['工具、耗时与重试',r.attempts]]){const block=document.createElement('details'),head=document.createElement('summary'),pre=document.createElement('pre');head.textContent=label;pre.textContent=JSON.stringify(value,null,2);block.append(head,pre);section.append(block)}for(const a of r.attempts){const link=document.createElement('a');link.href='traces/'+a.trace_id+'/events.jsonl';link.textContent='打开第'+a.attempt+'次原始事件日志 ';section.append(link)}}
function render(){const text=document.getElementById('search').value.toLowerCase(),scenario=document.getElementById('scenario').value,status=document.getElementById('status').value,body=document.getElementById('rows');body.replaceChildren();for(const r of d.results){if(!(r.case_id+' '+r.title).toLowerCase().includes(text)||scenario&&r.scenario!==scenario||status&&r.score.passed!==(status==='pass'))continue;const tr=document.createElement('tr');for(const value of [r.title+' / '+r.case_id,r.scenario,r.repeat,r.http_status??'网络错误',r.score.quality_score??r.score.score??'未评分',(r.duration_ms/1000).toFixed(1),r.score.passed?'达标':'未达标']){const td=document.createElement('td');td.textContent=value;tr.append(td)}const td=document.createElement('td'),button=document.createElement('button');button.textContent='详情';button.onclick=()=>show(r);td.append(button);tr.append(td);body.append(tr)}}
for(const id of ['search','scenario','status'])document.getElementById(id).oninput=render;render();</script></html>'''
    atomic_write(root/'report.html',template.replace('__DATA__',data).encode('utf-8'))
