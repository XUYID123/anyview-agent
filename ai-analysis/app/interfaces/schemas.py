from typing import Literal

from pydantic import BaseModel, Field, HttpUrl


class ImageInput(BaseModel):
    url: HttpUrl | str = Field(description="HTTP(S) URL or a data URL")
    detail: Literal["low", "high", "original", "auto"] = "auto"


class FailedCase(BaseModel):
    input: str = Field(default="", max_length=10_000)
    expected: str = Field(default="", max_length=10_000)
    actual: str = Field(default="", max_length=10_000)


class CodeReviewRequest(BaseModel):
    request_id: str | None = None
    thread_id: str | None = None
    student_id: int | None = None
    exercise_id: int
    question_id: int | None = None
    language: str = Field(min_length=1, max_length=32)
    code: str = Field(min_length=1, max_length=120_000)
    compile_output: str = Field(default="", max_length=30_000)
    run_output: str = Field(default="", max_length=30_000)
    question_content: str = Field(default="", max_length=30_000)
    failed_cases: list[FailedCase] = Field(default_factory=list, max_length=20)
    images: list[ImageInput] = Field(default_factory=list, max_length=8)


class Diagnosis(BaseModel):
    line: int | None = None
    category: str
    reason: str
    evidence: str = ""


class Suggestion(BaseModel):
    priority: Literal["HIGH", "MEDIUM", "LOW"]
    action: str
    example: str = ""


class CodeReviewResponse(BaseModel):
    summary: str
    diagnoses: list[Diagnosis] = Field(default_factory=list)
    suggestions: list[Suggestion] = Field(default_factory=list)
    tests_to_try: list[str] = Field(default_factory=list)
    limitations: str = ""

