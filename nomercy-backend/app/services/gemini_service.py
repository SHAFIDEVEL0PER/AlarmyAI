"""
Gemini API Service for video verification.
Handles all communication with Google's Gemini AI API.
"""
import base64
import logging
import asyncio
import httpx
from typing import Optional
from app.config import settings
from app.models.schemas import VerificationResult

logger = logging.getLogger(__name__)


class GeminiService:
    """
    Service for interacting with Google Gemini API.
    Replicates functionality from Android GeminiDirectService.java
    """

    def __init__(self):
        self.api_key = settings.GEMINI_API_KEY
        self.model = settings.GEMINI_MODEL
        self.base_url = "https://generativelanguage.googleapis.com/v1beta"
        self.timeout = settings.GEMINI_TIMEOUT

    async def verify_video_pose_eyes_open(
            self,
            video_bytes: bytes,
            mime_type: str = "video/mp4"
    ) -> VerificationResult:
        """
        Verify if person in video is awake (eyes open, sitting/standing).
        This replicates the logic from GeminiDirectService.java

        Args:
            video_bytes: Raw video data
            mime_type: MIME type of the video

        Returns:
            VerificationResult with verified status and response text
        """
        try:
            # Encode video to base64
            base64_video = base64.b64encode(video_bytes).decode('utf-8')

            logger.info(f"Video size: {len(video_bytes) / 1024:.2f} KB")
            logger.info(f"Base64 size: {len(base64_video)} chars")
            logger.info(f"MIME type: {mime_type}")

            # Build request body (same structure as Java code)
            request_body = self._build_request_body(base64_video, mime_type)

            # Send request to Gemini API
            endpoint = f"{self.base_url}/models/{self.model}:generateContent?key={self.api_key}"

            async with httpx.AsyncClient(timeout=self.timeout) as client:
                response = await client.post(
                    endpoint,
                    json=request_body,
                    headers={"Content-Type": "application/json"}
                )

                logger.info(f"HTTP Response code: {response.status_code}")

                if response.status_code != 200:
                    error_text = response.text
                    logger.error(f"HTTP error response: {error_text}")
                    return VerificationResult(
                        verified=False,
                        text="",
                        error_message=f"HTTP {response.status_code}: {error_text}"
                    )

                response_json = response.json()
                return self._parse_response(response_json)

        except asyncio.TimeoutError:
            logger.error("Gemini API timeout")
            return VerificationResult(
                verified=False,
                text="",
                error_message="API timeout - video processing took too long"
            )
        except Exception as e:
            logger.error(f"Verification error: {e}", exc_info=True)
            return VerificationResult(
                verified=False,
                text="",
                error_message=str(e)
            )

    def _build_request_body(self, base64_video: str, mime_type: str) -> dict:
        """
        Build the JSON request body for Gemini API.
        Mirrors the structure from Java code.
        """
        return {
            "contents": [
                {
                    "parts": [
                        # Video part FIRST (same as Java)
                        {
                            "inline_data": {
                                "mime_type": mime_type,
                                "data": base64_video
                            }
                        },
                        # Text prompt
                        {
                            "text": "Is this person awake? (eyes open, sitting/standing, face visible). Reply with only YES or NO."
                        }
                    ]
                }
            ],
            "generationConfig": {
                "temperature": 0,
                "maxOutputTokens": 1000,
                "candidateCount": 1
            },
            "safetySettings": [
                {"category": "HARM_CATEGORY_HARASSMENT", "threshold": "BLOCK_NONE"},
                {"category": "HARM_CATEGORY_HATE_SPEECH", "threshold": "BLOCK_NONE"},
                {"category": "HARM_CATEGORY_SEXUALLY_EXPLICIT", "threshold": "BLOCK_NONE"},
                {"category": "HARM_CATEGORY_DANGEROUS_CONTENT", "threshold": "BLOCK_NONE"}
            ]
        }

    def _parse_response(self, response_json: dict) -> VerificationResult:
        """
        Parse Gemini API response.
        Mirrors parseResponse() method from Java code.
        """
        logger.debug(f"Full API response: {response_json}")

        candidates = response_json.get("candidates", [])
        if not candidates:
            logger.error("No candidates in response")
            return VerificationResult(
                verified=False,
                text="",
                error_message="No candidates in response"
            )

        candidate = candidates[0]
        finish_reason = candidate.get("finishReason", "")
        logger.info(f"Finish reason: {finish_reason}")

        # Check for safety block
        if finish_reason == "SAFETY":
            logger.error("Response blocked by SAFETY filters")
            safety_ratings = candidate.get("safetyRatings", [])
            logger.debug(f"Safety ratings: {safety_ratings}")
            return VerificationResult(
                verified=False,
                text="",
                error_message="Video blocked by safety filters"
            )

        # Check for max tokens
        if finish_reason == "MAX_TOKENS":
            logger.error("Response cut off due to MAX_TOKENS limit")
            usage_metadata = response_json.get("usageMetadata", {})
            thoughts_count = usage_metadata.get("thoughtsTokenCount", 0)
            logger.debug(f"Thoughts token count: {thoughts_count}")
            return VerificationResult(
                verified=False,
                text="",
                error_message="Response cut off (MAX_TOKENS). Model used too many tokens."
            )

        # Extract text content
        content = candidate.get("content", {})
        parts = content.get("parts", [])

        if not parts:
            logger.error("No 'parts' in response - MAX_TOKENS or empty response")
            return VerificationResult(
                verified=False,
                text="",
                error_message="Empty response from model (MAX_TOKENS)"
            )

        text = parts[0].get("text", "").strip()
        upper = text.upper()
        logger.info(f"Gemini response text: '{text}'")
        logger.info(f"Parsed as: {upper}")

        # Parse YES/NO response (same logic as Java)
        if upper.startswith("YES"):
            return VerificationResult(verified=True, text=text)

        if upper.startswith("NO"):
            return VerificationResult(
                verified=False,
                text=text,
                error_message=f"Gemini: {text}"
            )

        # Additional checks for unclear response
        if "YES" in upper:
            return VerificationResult(verified=True, text=text)

        if "NO" in upper:
            return VerificationResult(
                verified=False,
                text=text,
                error_message=f"Gemini: {text}"
            )

        return VerificationResult(
            verified=False,
            text=text,
            error_message=f"Could not parse YES/NO in response: {text}"
        )

    async def health_check(self) -> bool:
        """
        Check if Gemini API is accessible.
        """
        try:
            endpoint = f"{self.base_url}/models/{self.model}?key={self.api_key}"
            async with httpx.AsyncClient(timeout=10) as client:
                response = await client.get(endpoint)
                return response.status_code == 200
        except Exception as e:
            logger.error(f"Health check failed: {e}")
            return False


# Singleton instance
gemini_service = GeminiService()
