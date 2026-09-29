from app.interfaces.schemas import CodeReviewRequest


def test_code_review_request_accepts_multimodal_input() -> None:
    request = CodeReviewRequest(
        exercise_id=1,
        language="cpp",
        code="int main() { return 0; }",
        images=[{"url": "https://example.com/error.png", "detail": "low"}],
    )

    assert request.images[0].detail == "low"

