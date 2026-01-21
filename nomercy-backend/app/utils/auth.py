"""
Authentication utilities for NoMercy Backend.
Simple API key authentication for mobile app.
"""
import logging
from typing import Optional
from fastapi import HTTPException, Header, status
from app.config import settings

logger = logging.getLogger(__name__)


async def verify_api_key(
        x_api_key: Optional[str] = Header(None, alias="X-API-Key")
) -> bool:
    """
    Verify API key from request header.
    If APP_API_KEY is not set in config, authentication is disabled.

    Args:
        x_api_key: API key from X-API-Key header

    Returns:
        True if authenticated

    Raises:
        HTTPException: If authentication fails
    """
    # If no API key configured, skip authentication
    if not settings.APP_API_KEY:
        return True

    if not x_api_key:
        logger.warning("Missing API key in request")
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Missing API key"
        )

    if x_api_key != settings.APP_API_KEY:
        logger.warning(f"Invalid API key attempt")
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid API key"
        )

    return True
