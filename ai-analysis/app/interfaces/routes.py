from fastapi import APIRouter, Header, HTTPException, Request, status

from app.interfaces.schemas import CodeReviewRequest, CodeReviewResponse
from app.model.deepseek import ModelNotConfiguredError
from app.settings import Settings

router = APIRouter(prefix="/api/v1", tags=["code-review"])


def _check_internal_token(
    configured_token: str,
    supplied_token: str | None,
) -> None:
    if configured_token and supplied_token != configured_token:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="invalid internal token",
        )


@router.post(
    "/code-reviews",
    response_model=CodeReviewResponse,
    summary="Analyze a student's code and runtime failure",
)
async def create_code_review(
    payload: CodeReviewRequest,
    request: Request,
    x_internal_token: str | None = Header(default=None),
) -> CodeReviewResponse:
    settings: Settings = request.app.state.settings
    _check_internal_token(settings.internal_token, x_internal_token)
    agent = getattr(request.app.state, "review_agent", None)
    if agent is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="DEEPSEEK_API_KEY is not configured",
        )
    try:
        return await agent.review(payload)
    except ModelNotConfiguredError as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=str(exc),
        ) from exc
    except TimeoutError as exc:
        raise HTTPException(
            status_code=status.HTTP_504_GATEWAY_TIMEOUT,
            detail="AI model request timed out",
        ) from exc


@router.get("/health", include_in_schema=False)
async def health(request: Request) -> dict[str, bool]:
    settings: Settings = request.app.state.settings
    return {
        "ok": True,
        "model_configured": bool(settings.deepseek_api_key),
    }

