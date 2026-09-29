from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI
from langgraph.checkpoint.sqlite.aio import AsyncSqliteSaver

from app.agent.graph import CodeReviewAgent
from app.agent.memory import HybridMemoryManager
from app.interfaces.routes import router
from app.model.deepseek import DeepSeekModel
from app.settings import get_settings


@asynccontextmanager
async def lifespan(app: FastAPI):
    settings = get_settings()
    checkpoint_path = Path(settings.checkpoint_path)
    checkpoint_path.parent.mkdir(parents=True, exist_ok=True)

    app.state.settings = settings
    if settings.deepseek_api_key:
        model = DeepSeekModel(settings)
        memory = HybridMemoryManager(model, settings)
        async with AsyncSqliteSaver.from_conn_string(
            settings.checkpoint_path
        ) as checkpointer:
            await checkpointer.setup()
            app.state.review_agent = CodeReviewAgent(
                model=model,
                memory=memory,
                checkpointer=checkpointer,
            )
            yield
    else:
        app.state.review_agent = None
        yield


app = FastAPI(
    title="Anyview AI Code Analysis Service",
    version="0.1.0",
    lifespan=lifespan,
)
app.include_router(router)

