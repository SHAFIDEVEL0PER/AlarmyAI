"""
Configuration settings for NoMercy Backend API.
All sensitive data should be stored in environment variables or .env file.
"""
import os
from typing import Optional, List
from pydantic_settings import BaseSettings
from functools import lru_cache


class Settings(BaseSettings):
    """Application settings loaded from environment variables."""

    # API Settings
    APP_NAME: str = "NoMercy Backend API"
    APP_VERSION: str = "1.1.0"
    DEBUG: bool = False

    # Server Settings
    HOST: str = "0.0.0.0"
    PORT: int = 8000

    # Gemini API Settings (основной ключ)
    GEMINI_API_KEY: str
    GEMINI_MODEL: str = "gemini-2.5-flash"
    GEMINI_TIMEOUT: int = 120  # seconds

    # Gemini Live API Settings (для голосового ассистента)
    GEMINI_LIVE_MODEL: str = "gemini-2.5-flash-native-audio-preview-12-2025"
    GEMINI_LIVE_VOICE: str = "Charon"  # Мужской твёрдый голос
    GEMINI_LIVE_LANGUAGE: str = "ru"
    GEMINI_LIVE_SAMPLE_RATE: int = 16000

    # Дополнительные API ключи (опционально)
    # Можно указать через запятую в .env: GEMINI_API_KEYS=key1,key2,key3
    GEMINI_API_KEYS: Optional[str] = None

    # Video Settings
    MAX_VIDEO_SIZE_MB: int = 20
    ALLOWED_VIDEO_TYPES: list = ["video/mp4", "video/3gpp", "video/webm", "video/quicktime"]

    # Security Settings
    API_KEY_HEADER: str = "X-API-Key"
    APP_API_KEY: Optional[str] = None

    # Rate Limiting
    RATE_LIMIT_PER_MINUTE: int = 15
    RATE_LIMIT_PER_DAY: int = 1500

    # Gemini Live Rate Limiting
    GEMINI_LIVE_RATE_LIMIT_PER_MINUTE: int = 10  # Free tier: 10 RPM

    # Logging
    LOG_LEVEL: str = "INFO"
    LOG_FILE: str = "logs/nomercy.log"

    class Config:
        env_file = ".env"
        env_file_encoding = "utf-8"
        case_sensitive = True

    def get_api_keys(self) -> List[str]:
        """
        Получить список всех API ключей.
        Использует GEMINI_API_KEYS если указан, иначе только GEMINI_API_KEY.
        """
        if self.GEMINI_API_KEYS:
            keys = [k.strip() for k in self.GEMINI_API_KEYS.split(",") if k.strip()]
            if keys:
                return keys
        return [self.GEMINI_API_KEY]

    def get_next_api_key(self, current_index: int = 0) -> tuple[str, int]:
        """
        Получить следующий API ключ по round-robin.
        Возвращает (ключ, новый_индекс).
        """
        keys = self.get_api_keys()
        next_index = (current_index + 1) % len(keys)
        return keys[next_index], next_index


@lru_cache()
def get_settings() -> Settings:
    """Get cached settings instance."""
    return Settings()


settings = get_settings()
