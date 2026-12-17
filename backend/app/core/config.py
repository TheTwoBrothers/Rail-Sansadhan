from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    railcore_key: str
    railcore_base_url: str = "https://ir.railcore.tech/v1"
    railcore_timeout: int = 20

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore"
    )


settings = Settings()