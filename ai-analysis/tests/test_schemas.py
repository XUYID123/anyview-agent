"""对外请求模型的数据契约测试。"""
# 请求契约测试：检查图片输入能够被正确解析为审核请求。

from app.interfaces.schemas import CodeReviewRequest


# 构造含截图 URL 的请求，验证图片 detail 字段能被 Pydantic 正确解析。
def test_code_review_request_accepts_multimodal_input() -> None:
    # 图片输入用于支持编译器截图等多模态审核场景。
    request = CodeReviewRequest(
        exercise_id=1,
        language="cpp",
        code="int main() { return 0; }",
        images=[{"url": "https://example.com/error.png", "detail": "low"}],
    )

    assert request.images[0].detail == "low"

