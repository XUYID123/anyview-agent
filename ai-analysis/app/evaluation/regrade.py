"""复用保存的真实回答重新评分，不重新调用审核图；保留先前分数与所有裁判日志。"""
import argparse
import asyncio
from datetime import datetime, timezone
import json
from pathlib import Path
from uuid import uuid4

from app.documents.storage import atomic_write
from app.evaluation.report import write_report
from app.evaluation.run import judge_response, load_cases
from app.evaluation.scoring import score_response
from app.model.deepseek import DeepSeekModel
from app.observability.review_trace import safe_value
from app.settings import get_settings


async def execute(root):
    """逐个保存新的分数和旧分数，不用新裁判结果悄悄覆盖历史评估依据。"""
    settings=get_settings()
    manifest=json.loads((root/'manifest.json').read_text(encoding='utf-8'))
    cases={c['id']:c for c in load_cases(root/'dataset.jsonl')}
    model=DeepSeekModel(settings)
    rows=[]
    for path in sorted((root/'records').glob('*.json')):
        row=json.loads(path.read_text(encoding='utf-8'))
        case=cases[row['case_id']]
        if row['http_status']==200 and row['expected_http_status']==200:
            row.setdefault('score_history',[]).append({'score':row['score'],'judgment':row.get('judgment'),
                'judge_error':row.get('judge_error'),'regraded_at':datetime.now(timezone.utc).isoformat()})
            try:
                judgment=await judge_response(model,case,row['response'],row['trace_summary']['complete'],
                    root,'jg_'+uuid4().hex[:16],settings)
                row['score']=score_response(case,200,row['response'],row['trace_summary']['complete'],judgment)
                row['judgment'],row['judge_error']=judgment,None
            except Exception as error:
                row['score']={'kind':'review','method':'judge-failed','quality_score':None,'effective_score':0,
                              'passed':False,'error':'semantic_judge_failed'}
                row['judge_error']={'type':type(error).__name__,'message':str(error)}
            atomic_write(path,json.dumps(safe_value(row,(settings.deepseek_api_key,settings.internal_token)),ensure_ascii=False,indent=2).encode())
            print(row['case_id'],row['repeat'],row['score'].get('quality_score'),row['judge_error'],flush=True)
        rows.append(row)
        write_report(root,manifest,rows)
    manifest.setdefault('regrading_history',[]).append({'at':datetime.now(timezone.utc).isoformat(),'model':settings.deepseek_model})
    atomic_write(root/'manifest.json',json.dumps(manifest,ensure_ascii=False,indent=2).encode())
    write_report(root,manifest,rows)


def main():
    """传入既有批次目录，适合改评分规则后对同一回答做公平比较。"""
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--run-dir',type=Path,required=True)
    args=parser.parse_args()
    asyncio.run(execute(args.run_dir.resolve()))


if __name__=='__main__':
    main()
