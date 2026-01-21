"""
NoMercy Backend API - Main FastAPI Application.
Handles video verification for GeminiDirect mission type.
"""
import asyncio
import uuid
import base64
from fastapi import WebSocket, WebSocketDisconnect
from app.services.gemini_live_service import gemini_live_service, VoiceSessionConfig
import time
import logging
from datetime import datetime
from contextlib import asynccontextmanager

from fastapi import FastAPI, File, UploadFile, HTTPException, Depends, status
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from app.config import settings
from app.utils.logger import setup_logging
from app.utils.auth import verify_api_key
from app.services.gemini_service import gemini_service
from app.models.schemas import (
    VideoVerificationResponse,
    ErrorResponse,
    HealthResponse,
    VerificationStatus,
    GeminiChatRequest,
    GeminiChatResponse
)

# Setup logging
logger = setup_logging()


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Application lifespan events."""
    logger.info(f"Starting {settings.APP_NAME} v{settings.APP_VERSION}")
    logger.info(f"Gemini model: {settings.GEMINI_MODEL}")
    logger.info(f"Max video size: {settings.MAX_VIDEO_SIZE_MB}MB")

    # Check Gemini API on startup
    if await gemini_service.health_check():
        logger.info("Gemini API connection: OK")
    else:
        logger.warning("Gemini API connection: FAILED (check API key)")

    yield

    logger.info("Shutting down...")


# Create FastAPI application
app = FastAPI(
    title=settings.APP_NAME,
    version=settings.APP_VERSION,
    description="Backend API for NoMercy Android alarm app. Handles video verification via Google Gemini AI.",
    lifespan=lifespan
)

# CORS middleware
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/", tags=["Root"])
async def root():
    """Root endpoint with API info."""
    return {
        "name": settings.APP_NAME,
        "version": settings.APP_VERSION,
        "status": "running",
        "docs": "/docs"
    }


@app.get("/health", response_model=HealthResponse, tags=["Health"])
async def health_check():
    """
    Health check endpoint.
    Verifies API and Gemini connection status.
    """
    gemini_ok = await gemini_service.health_check()

    return HealthResponse(
        status="healthy" if gemini_ok else "degraded",
        version=settings.APP_VERSION,
        gemini_status="connected" if gemini_ok else "disconnected",
        timestamp=datetime.utcnow()
    )


@app.post(
    "/api/v1/verify-video",
    response_model=VideoVerificationResponse,
    responses={
        400: {"model": ErrorResponse, "description": "Invalid request"},
        401: {"model": ErrorResponse, "description": "Unauthorized"},
        413: {"model": ErrorResponse, "description": "Video too large"},
        500: {"model": ErrorResponse, "description": "Internal server error"},
    },
    tags=["Verification"]
)
async def verify_video(
        video: UploadFile = File(..., description="Video file to verify (MP4, WebM, 3GP)"),
        _: bool = Depends(verify_api_key)
):
    """
    Verify if person in video is awake.

    Analyzes video using Google Gemini AI to check if person has:
    - Eyes open
    - Face visible
    - Sitting or standing position

    **Request:**
    - Method: POST
    - Content-Type: multipart/form-data
    - Body: video file

    **Response:**
    - verified: true/false
    - response_text: AI response
    - processing_time_ms: time taken
    """
    start_time = time.time()

    # Validate content type
    content_type = video.content_type or "video/mp4"
    if not content_type.startswith("video/"):
        logger.warning(f"Invalid content type: {content_type}")
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=f"File must be a video. Got: {content_type}"
        )

    # Read video bytes
    try:
        video_bytes = await video.read()
    except Exception as e:
        logger.error(f"Error reading video: {e}")
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Failed to read video file"
        )

    video_size_kb = len(video_bytes) // 1024
    video_size_mb = len(video_bytes) / (1024 * 1024)

    logger.info(f"Received video: {video.filename}, size: {video_size_mb:.2f}MB, type: {content_type}")

    # Check video size
    if video_size_mb > settings.MAX_VIDEO_SIZE_MB:
        logger.warning(f"Video too large: {video_size_mb:.2f}MB > {settings.MAX_VIDEO_SIZE_MB}MB")
        raise HTTPException(
            status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
            detail=f"Video too large (max {settings.MAX_VIDEO_SIZE_MB}MB). Please record shorter or lower quality video."
        )

    # Check if video is empty
    if len(video_bytes) == 0:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail="Video file is empty"
        )

    # Verify video with Gemini
    try:
        result = await gemini_service.verify_video_pose_eyes_open(
            video_bytes=video_bytes,
            mime_type=content_type
        )

        processing_time_ms = int((time.time() - start_time) * 1000)

        logger.info(
            f"Verification complete: verified={result.verified}, "
            f"time={processing_time_ms}ms, size={video_size_kb}KB"
        )

        # Build response
        if result.error_message and not result.verified:
            # Verification failed with reason
            return VideoVerificationResponse(
                verified=False,
                status=VerificationStatus.FAILED,
                response_text=result.text,
                reason=result.error_message,
                processing_time_ms=processing_time_ms,
                video_size_kb=video_size_kb,
                timestamp=datetime.utcnow()
            )

        return VideoVerificationResponse(
            verified=result.verified,
            status=VerificationStatus.SUCCESS if result.verified else VerificationStatus.FAILED,
            response_text=result.text,
            reason=None if result.verified else result.error_message,
            processing_time_ms=processing_time_ms,
            video_size_kb=video_size_kb,
            timestamp=datetime.utcnow()
        )

    except Exception as e:
        logger.error(f"Verification error: {e}", exc_info=True)
        processing_time_ms = int((time.time() - start_time) * 1000)

        return JSONResponse(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            content={
                "error": str(e),
                "code": "GEMINI_ERROR",
                "detail": "Failed to verify video with Gemini AI",
                "timestamp": datetime.utcnow().isoformat()
            }
        )


@app.post(
    "/api/v1/gemini-chat",
    response_model=GeminiChatResponse,
    responses={
        400: {"model": ErrorResponse, "description": "Invalid request"},
        401: {"model": ErrorResponse, "description": "Unauthorized"},
        500: {"model": ErrorResponse, "description": "Internal server error"},
    },
    tags=["Chat"]
)
async def gemini_chat(
        request: GeminiChatRequest,
        _: bool = Depends(verify_api_key)
):
    """
    Text chat with Gemini AI for mission configuration.

    Sends chat history to Gemini and returns the response.
    Used by GeminiVoiceMissionSetupActivity for configuring voice missions.

    **Request:**
    - Method: POST
    - Content-Type: application/json
    - Body: {"history": [{"role": "user", "text": "..."}, ...]}

    **Response:**
    - response: Gemini's text response
    - timestamp: Response timestamp
    """
    try:
        # Используем gemini_service для текстового чата
        import google.generativeai as genai

        # Настраиваем Gemini API
        genai.configure(api_key=settings.GEMINI_API_KEY)
        model = genai.GenerativeModel(
            model_name=settings.GEMINI_MODEL,
            generation_config={
                "temperature": 0.7,
                "max_output_tokens": 2000,
            }
        )

        # Конвертируем историю в формат Gemini
        gemini_history = []
        for msg in request.history[:-1]:  # Все кроме последнего
            gemini_history.append({
                "role": msg.role,
                "parts": [msg.text]
            })

        # Создаём чат с историей
        chat = model.start_chat(history=gemini_history)

        # Отправляем последнее сообщение пользователя
        last_message = request.history[-1].text
        response = chat.send_message(last_message)

        logger.info(f"Gemini chat: sent {len(request.history)} messages, received response")

        return GeminiChatResponse(
            response=response.text,
            timestamp=datetime.utcnow()
        )

    except Exception as e:
        logger.error(f"Gemini chat error: {e}", exc_info=True)
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Failed to get response from Gemini: {str(e)}"
        )


@app.exception_handler(HTTPException)
async def http_exception_handler(request, exc):
    """Custom HTTP exception handler."""
    return JSONResponse(
        status_code=exc.status_code,
        content={
            "error": exc.detail,
            "code": f"HTTP_{exc.status_code}",
            "timestamp": datetime.utcnow().isoformat()
        }
    )


@app.exception_handler(Exception)
async def general_exception_handler(request, exc):
    """General exception handler."""
    logger.error(f"Unhandled exception: {exc}", exc_info=True)
    return JSONResponse(
        status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
        content={
            "error": "Internal server error",
            "code": "INTERNAL_ERROR",
            "timestamp": datetime.utcnow().isoformat()
        }
    )


@app.websocket("/ws/gemini-voice")
async def gemini_voice_websocket(websocket: WebSocket):
     """
     WebSocket endpoint for Gemini Voice real-time communication.
     
     Protocol:
     1. Client connects
     2. Client sends config message: {"type": "config", "config": {...}}
     3. Client sends audio: {"type": "audio", "data": "base64..."}
     4. Server sends audio: {"type": "audio", "data": "base64..."}
     5. Server sends transcript: {"type": "transcript", "role": "...", "text": "..."}
     6. Client or server sends: {"type": "end"}
     """
     await websocket.accept()
     session_id = str(uuid.uuid4())
     session = None

     logger.info(f"Gemini Voice WebSocket connected: {session_id}")

     async def on_audio(audio_data: bytes):
         """Send audio to client."""
         try:
             await websocket.send_json({
                 "type": "audio",
                 "data": base64.b64encode(audio_data).decode("utf-8")
             })
         except Exception as e:
             logger.error(f"Error sending audio to client: {e}")

     async def on_transcript(role: str, text: str):
         """Send transcript to client."""
         try:
             await websocket.send_json({
                 "type": "transcript",
                 "role": role,
                 "text": text
             })
         except Exception as e:
             logger.error(f"Error sending transcript to client: {e}")

     async def on_error(error: str):
         """Send error to client."""
         try:
             await websocket.send_json({
                 "type": "error",
                 "error": error
             })
         except Exception as e:
             logger.error(f"Error sending error to client: {e}")

     async def on_session_end():
         """Handle session end."""
         try:
             await websocket.send_json({"type": "end"})
         except Exception:
             pass

     try:
         while True:
            # Receive message from client
             data = await websocket.receive_json()
             msg_type = data.get("type", "")

             if msg_type == "config":
                 # Start session with config
                 config_data = data.get("config", {})
                 config = VoiceSessionConfig(
                     mode=config_data.get("mode", "conversation"),
                     duration_minutes=config_data.get("duration_minutes", 15),
                     system_prompt=config_data.get("system_prompt", ""),
                     task_config=config_data.get("task_config", ""),
                     voice=config_data.get("voice", settings.GEMINI_LIVE_VOICE),
                     language=config_data.get("language", settings.GEMINI_LIVE_LANGUAGE)
                 )

                 session = await gemini_live_service.create_session(
                     session_id=session_id,
                     config=config,
                     on_audio=on_audio,
                     on_transcript=on_transcript,
                     on_error=on_error,
                     on_session_end=on_session_end
                 )

                 if session:
                     # Start receiving messages from Gemini in background
                     asyncio.create_task(session.receive_messages())
                     await websocket.send_json({"type": "ready"})
                 else:
                     await websocket.send_json({
                         "type": "error",
                         "error": "Failed to create Gemini session"
                     })

             elif msg_type == "audio":
                 # Forward audio to Gemini
                 if session:
                     audio_data = base64.b64decode(data.get("data", ""))
                     await session.send_audio(audio_data)

             elif msg_type == "end":
                 # End session
                 break

     except WebSocketDisconnect:
         logger.info(f"Client disconnected: {session_id}")
     except Exception as e:
         logger.error(f"WebSocket error: {e}")
     finally:
         # Cleanup session
         await gemini_live_service.end_session(session_id)
         logger.info(f"Session ended: {session_id}")


if __name__ == "__main__":
    import uvicorn

    uvicorn.run(
        "app.main:app",
        host=settings.HOST,
        port=settings.PORT,
        reload=settings.DEBUG
    )

