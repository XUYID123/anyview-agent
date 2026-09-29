from functools import lru_cache

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    deepseek_api_key: str = ""
    deepseek_base_url: str = "https://api.deepseek.com"
    deepseek_model: str = "deepseek-flash"
    deepseek_summary_model: str = "deepseek-flash"

    checkpoint_path: str = "./data/checkpoints.sqlite3"
    internal_token: str = ""
    model_timeout_seconds: float = 45.0
    summary_trigger_turns: int = 8
    recent_turns_to_keep: int = 4

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
    )


@lru_cache
def get_settings() -> Settings:
    return Settings()

