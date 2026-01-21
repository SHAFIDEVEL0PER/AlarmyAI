"""
Pydantic models for request/response schemas.
"""
from pydantic import BaseModel, Field
from typing import Optional
from datetime import datetime
from enum import Enum


class VerificationStatus(str, Enum):
    """Status of video verification."""
    SUCCESS = "success"
    FAILED = "failed"
    ERROR = "error"


class VideoVerificationRequest(BaseModel):
    """Request model for video verification (for documentation)."""
    video: bytes = Field(..., description="Video file as bytes")


class VideoVerificationResponse(BaseModel):
    """Response model for successful video verification."""
    verified: bool = Field(..., description="Whether the person is verified as awake")
    status: VerificationStatus = Field(..., description="Status of verification")
    response_text: str = Field(..., description="Raw response text from AI")
    reason: Optional[str] = Field(None, description="Reason for failure if not verified")
    confidence: Optional[float] = Field(None, description="Confidence score if available")
    processing_time_ms: int = Field(..., description="Processing time in milliseconds")
    video_size_kb: int = Field(..., description="Size of uploaded video in KB")
    timestamp: datetime = Field(default_factory=datetime.utcnow, description="Timestamp of verification")


class ErrorResponse(BaseModel):
    """Response model for errors."""
    error: str = Field(..., description="Error message")
    code: str = Field(..., description="Error code")
    detail: Optional[str] = Field(None, description="Detailed error information")
    timestamp: datetime = Field(default_factory=datetime.utcnow)


class HealthResponse(BaseModel):
    """Response model for health check."""
    status: str = Field(..., description="Health status")
    version: str = Field(..., description="API version")
    gemini_status: str = Field(..., description="Gemini API connection status")
    timestamp: datetime = Field(default_factory=datetime.utcnow)


class VerificationResult(BaseModel):
    """Internal model for verification result from Gemini."""
    verified: bool
    text: str
    error_message: Optional[str] = None

class GeminiVoiceMode(str, Enum):
    """Voice mission modes."""
    CONVERSATION = "conversation"
    TASK = "task"
    PHRASES = "phrases"
    TRANSLATION = "translation"
    CUSTOM = "custom"


class GeminiVoiceSessionConfig(BaseModel):
    """Configuration for Gemini Voice session."""
    mode: GeminiVoiceMode = Field(default=GeminiVoiceMode.CONVERSATION)
    duration_minutes: int = Field(default=15, ge=5, le=30)
    system_prompt: Optional[str] = Field(default="")
    task_config: Optional[str] = Field(default="")
    voice: str = Field(default="Charon")
    language: str = Field(default="ru")


class GeminiVoiceMessage(BaseModel):
    """WebSocket message for Gemini Voice."""
    type: str = Field(..., description="Message type: audio, config, end")
    data: Optional[str] = Field(None, description="Base64 encoded audio data")
    config: Optional[GeminiVoiceSessionConfig] = Field(None)


class GeminiVoiceResponse(BaseModel):
    """Response from Gemini Voice session."""
    type: str = Field(..., description="Response type: audio, transcript, error, end")
    data: Optional[str] = Field(None, description="Base64 encoded audio response")
    role: Optional[str] = Field(None, description="Speaker role: user, assistant")
    text: Optional[str] = Field(None, description="Transcript text")
    error: Optional[str] = Field(None, description="Error message")


# === Gemini Text Chat Models ===

class ChatMessage(BaseModel):
    """Single chat message."""
    role: str = Field(..., description="Message role: user or model")
    text: str = Field(..., description="Message text")


class GeminiChatRequest(BaseModel):
    """Request for Gemini text chat."""
    history: list[ChatMessage] = Field(..., description="Chat history including new message")


class GeminiChatResponse(BaseModel):
    """Response from Gemini text chat."""
    response: str = Field(..., description="Gemini's response text")
    timestamp: datetime = Field(default_factory=datetime.utcnow)

