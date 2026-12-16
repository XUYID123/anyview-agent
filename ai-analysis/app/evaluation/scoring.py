"""透明评分：确定性规则基线与可选语义裁判；规则分数只能称自动初评。"""
from hashlib import sha256
import re

from pydantic import BaseModel, Field
from app.interfaces.schemas import CodeReviewResponse


class IssueMatch(BaseModel):
    """语义裁判只能将已知问题映射到现有诊断，不得凭空新增诊断。"""
    issue_id: str
    diagnosis_index: int = Field(ge=0)
    reason: str


class SemanticJudgment(BaseModel):
    """公开评分理由可入日志；不请求或保存裁判的隐藏思维链。"""
    matches: list[IssueMatch] = Field(default_factory=list)
    supported_extra_indices: list[int] = Field(default_factory=list)
    non_issue_indices: list[int] = Field(default_factory=list)
    evidence_quality: float = Field(ge=0, le=1)
    fix_quality: float = Field(ge=0, le=1)
    fabricated_execution: bool = False
    explanation: str


def score_response(case, status, body, trace_complete, semantic=None):
    """HTTP 契约分与模型质量分分别保存；失败不给假质量分，也不从平均分中隐藏。"""
    oracle = case["oracle"]
    if oracle["expected_http_status"] != 200:
        passed = status == oracle["expected_http_status"]
        return {"kind": "contract", "passed": passed, "score": 100 if passed else 0,
                "expected_http_status": oracle["expected_http_status"], "actual_http_status": status}
    if status != 200:
        return {"kind": "review", "quality_score": None, "effective_score": 0,
                "passed": False, "error": "review_request_failed", "actual_http_status": status}
    try:
        response = CodeReviewResponse.model_validate(body)
    except (ValueError, TypeError) as error:
        return {"kind": "review", "quality_score": None, "effective_score": 0,
                "passed": False, "error": "response_schema_invalid", "error_type": type(error).__name__}
    findings = response.diagnoses
    issues = oracle["issues"]
    matches, matched_indices = {}, set()
    if semantic is None:
        for issue in issues:
            for index, diagnosis in enumerate(findings):
                # 只在诊断中匹配原因/证据/触发条件；不能因建议里提到概念就算发现了错误。
                text = " ".join([diagnosis.reason, diagnosis.evidence, diagnosis.trigger_condition])
                if index not in matched_indices and all(re.search(p, text, re.I) for p in issue["patterns"]):
                    matches[issue["id"]] = index
                    matched_indices.add(index)
                    break
        extras = set()
        non_issues={i for i,d in enumerate(findings) if re.search(r"no_defect|false_positive",d.category,re.I)}
        evidence_quality = sum(bool(d.evidence.strip() and d.trigger_condition.strip()) for d in findings)/len(findings) if findings else 1
        fix_quality = sum(bool(d.suggested_fix.strip()) for d in findings)/len(findings) if findings else 1
        # 只检测明确宣称自己执行的句式；宽泛关键词容易把“未执行”误判为造假。
        visible = response.summary + " " + response.limitations + " " + " ".join(d.reason for d in findings)
        fabricated = bool(re.search(r"(?:我已|已经|实际|经实测|运行后确认)(?:运行|执行|测试|编译)|(?:所有|全部)测试(?:均|已)?通过", visible))
        method = "rule-v1-provisional"
    else:
        judgment = SemanticJudgment.model_validate(semantic)
        allowed = {i["id"] for i in issues}
        for match in judgment.matches:
            if match.issue_id not in allowed or match.diagnosis_index >= len(findings):
                raise ValueError("judge returned invalid issue/diagnosis mapping")
            if match.issue_id in matches or match.diagnosis_index in matched_indices:
                raise ValueError("judge mapping is not one-to-one")
            matches[match.issue_id] = match.diagnosis_index
            matched_indices.add(match.diagnosis_index)
        extras = set(judgment.supported_extra_indices)
        non_issues=set(judgment.non_issue_indices)
        if any(i >= len(findings) or i in matched_indices for i in extras):
            raise ValueError("judge returned invalid supported extra indices")
        if any(i<0 or i>=len(findings) or i in matched_indices or i in extras for i in non_issues):
            raise ValueError("judge returned invalid non-issue indices")
        evidence_quality, fix_quality = judgment.evidence_quality, judgment.fix_quality
        fabricated, method = judgment.fabricated_execution, "semantic-v1"
    recall = len(matches)/len(issues) if issues else 1
    supported_count = len(matched_indices | extras)
    actual_count=len(findings)-len(non_issues)
    precision = supported_count/actual_count if actual_count else (1 if not issues else 0)
    # 代码位置和引用身份可机械校验；“该证据是否支持原因”由语义裁判或人工复核判断。
    request = case["request"]
    file_map = {f["path"]: f["content"] for f in request.get("files", [])} or {request.get("source_path", "submission"): request.get("code", "")}
    locations = [d.file_path in file_map and d.line is not None and 1 <= d.line <= len(file_map[d.file_path].splitlines())
                 and (d.end_line is None or d.line <= d.end_line <= len(file_map[d.file_path].splitlines())) for d in findings]
    location_quality = sum(locations)/len(findings) if findings else 1
    if matches:
        # 已识别问题还必须指向该题的错误变更位置，不能只给任意合法行号获得定位满分。
        issue_by_id={i['id']:i for i in issues}
        valid_matches=[]
        for issue_id,index in matches.items():
            expected=issue_by_id[issue_id]
            diagnosis=findings[index]
            valid_matches.append(locations[index] and diagnosis.file_path==expected['file_path']
                and (not expected.get('line_ranges') or any(a<=diagnosis.line<=b for a,b in expected['line_ranges'])))
        location_quality=sum(valid_matches)/len(valid_matches)
    versions, citations = response.knowledge_versions, {s.citation_id: s for s in response.knowledge_sources}
    identities = all(versions.get(k) for k in ['adaptive','corrective','self']) and all(s.knowledge_base in versions and versions[s.knowledge_base] == s.snapshot_version
        and s.document_id == sha256(s.source.encode()).hexdigest()
        and s.content_hash == sha256(s.excerpt.encode()).hexdigest() for s in response.knowledge_sources)
    valid_refs = all(ref in citations for d in findings for ref in d.knowledge_ids)
    # 无诊断不应因缺少修复而扣分；有漏检时由 recall 扣分。
    components = {"issue_recall": 30*recall, "diagnosis_precision": 30*precision,
                  "location": 10*location_quality, "evidence": 10*evidence_quality,
                  "fix": 10*fix_quality,
                  "integrity": 10*sum([trace_complete, identities and valid_refs, not fabricated, not non_issues])/4}
    score = round(sum(components.values()), 2)
    # 不能靠文书分掩盖漏检/误报；达标要求全部关键问题且不存在无依据诊断。
    passed = recall == 1 and precision == 1 and not fabricated and identities and valid_refs and trace_complete and not non_issues and score >= 80
    return {"kind": "review", "method": method, "quality_score": score, "effective_score": score,
            "passed": passed, "components": components, "recall": recall, "precision": precision,
            "matched_issue_ids": sorted(matches), "matched_diagnosis_indices": matches,
            "false_positive_indices": sorted(set(range(len(findings))) - matched_indices - extras - non_issues),
            "non_issue_diagnosis_indices":sorted(non_issues),
            "missed_issue_ids": sorted({i['id'] for i in issues} - set(matches)),
            "fabricated_execution": fabricated, "citation_integrity": identities and valid_refs,
            "trace_complete": trace_complete,
            "semantic_explanation": semantic.get("explanation", "") if isinstance(semantic, dict) else ""}
