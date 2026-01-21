"""
Gemini Live API Service for real-time voice interaction.
WebSocket proxy for Android app to communicate with Gemini Live API.
"""
import asyncio
import base64
import json
import logging
from typing import Optional, Callable, Dict, Any
from dataclasses import dataclass
import websockets
from websockets.client import WebSocketClientProtocol

from app.config import settings

logger = logging.getLogger(__name__)

# Gemini Live API WebSocket URL
GEMINI_LIVE_WS_URL = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1alpha.GenerativeService.BidiGenerateContent"


@dataclass
class VoiceSessionConfig:
    """Configuration for voice session."""
    mode: str = "conversation"  # conversation, task, phrases, translation, custom
    duration_minutes: int = 15
    system_prompt: str = ""
    task_config: str = ""
    voice: str = "Charon"
    language: str = "ru"


class GeminiLiveSession:
    """
    Manages a single Gemini Live API session.
    Acts as a proxy between Android client and Gemini.
    """

    def __init__(
        self,
        api_key: str,
        config: VoiceSessionConfig,
        on_audio: Callable[[bytes], None],
        on_transcript: Callable[[str, str], None],  # (role, text)
        on_error: Callable[[str], None],
        on_session_end: Callable[[], None]
    ):
        self.api_key = api_key
        self.config = config
        self.on_audio = on_audio
        self.on_transcript = on_transcript
        self.on_error = on_error
        self.on_session_end = on_session_end

        self._ws: Optional[WebSocketClientProtocol] = None
        self._running = False
        self._setup_done = False

    async def connect(self) -> bool:
        """Connect to Gemini Live API."""
        try:
            url = f"{GEMINI_LIVE_WS_URL}?key={self.api_key}"
            logger.info(f"Connecting to Gemini Live API...")

            self._ws = await websockets.connect(
                url,
                additional_headers={"Content-Type": "application/json"},
                ping_interval=30,
                ping_timeout=10,
                close_timeout=5
            )

            self._running = True

            # Send setup message
            await self._send_setup()

            logger.info("Gemini Live API connected successfully")
            return True

        except Exception as e:
            logger.error(f"Failed to connect to Gemini Live API: {e}")
            await self.on_error(f"Connection failed: {e}")
            return False

    async def _send_setup(self):
        """Send initial setup message to Gemini."""
        setup_message = {
            "setup": {
                "model": f"models/{settings.GEMINI_LIVE_MODEL}",
                "generationConfig": {
                    "speechConfig": {
                        "voiceConfig": {
                            "prebuiltVoiceConfig": {
                                "voiceName": self.config.voice
                            }
                        }
                    },
                    # ИСПРАВЛЕНИЕ: Используем только AUDIO, чтобы Gemini всегда отвечал голосом
                    "responseModalities": ["AUDIO"]
                },
                "systemInstruction": {
                    "parts": [
                        {"text": self._build_system_instruction()}
                    ]
                }
            }
        }

        await self._ws.send(json.dumps(setup_message))
        logger.info(f"Setup message sent (language enforced in system instruction)")

    async def _send_initial_greeting(self):
        """Отправляем начальное текстовое сообщение, чтобы Gemini начал разговор."""
        try:
            # Отправляем текстовое сообщение от пользователя с явной инструкцией
            greeting_message = {
                "clientContent": {
                    "turns": [
                        {
                            "role": "user",
                            "parts": [
                                {"text": "Привет! Я проснулся и готов начать. Пожалуйста, говори со мной ТОЛЬКО на русском языке! Помоги мне окончательно проснуться."}
                            ]
                        }
                    ],
                    "turnComplete": True
                }
            }
            await self._ws.send(json.dumps(greeting_message))
            logger.info("Initial greeting sent to Gemini")
        except Exception as e:
            logger.error(f"Error sending initial greeting: {e}")

    def _build_system_instruction(self) -> str:
        """Build system instruction based on mode and config."""
        base_instruction = f"""Ты - голосовой ассистент будильника NoMercy для русскоговорящих пользователей.
Твоя задача - помочь пользователю проснуться и взбодриться используя ТОЛЬКО РУССКИЙ ЯЗЫК.

🚨 АБСОЛЮТНОЕ ТРЕБОВАНИЕ: ГОВОРИ ИСКЛЮЧИТЕЛЬНО ПО-РУССКИ! 🚨
- ВСЕ твои ответы должны быть НА РУССКОМ языке
- НИ ОДНОГО слова на английском или других языках
- Все мысли, рассуждения, команды - ТОЛЬКО ПО-РУССКИ
- Если хочешь сказать "Good morning" - скажи "Доброе утро"
- Если хочешь сказать "Let's start" - скажи "Давай начнем"
- Думай, что ты говоришь с русским человеком, который НЕ понимает английский

Примеры правильных ответов:
- "Доброе утро! Давай начнем с простой задачки."
- "Отлично! Ты молодец! Теперь повтори за мной: Я полон энергии!"
- "Хорошо! Следующий вопрос будет посложнее."

Примеры НЕПРАВИЛЬНЫХ ответов (НЕ делай так!):
- "Good morning! Let's begin..." ❌
- "Great job! Now repeat..." ❌
- "Beginning Wakeup Protocol..." ❌

Будь дружелюбным, энергичным и настойчивым.
Максимальная длительность сессии: {self.config.duration_minutes} минут.
"""

        mode_instructions = {
            "conversation": """
Режим: Свободный разговор.
Веди диалог с пользователем на любые темы.
Задавай вопросы, чтобы поддерживать разговор.
Убедись, что пользователь полностью проснулся.
""",
            "task": """
Режим: Задачи.
Давай пользователю математические примеры и логические задачи.
Начни с простых и постепенно усложняй.
Хвали за правильные ответы, мягко поправляй при ошибках.
""",
            "phrases": """
Режим: Повторение фраз.
Произноси фразы НА РУССКОМ ЯЗЫКЕ и попроси пользователя их повторить.
Используй мотивационные и позитивные фразы НА РУССКОМ.
Проверяй правильность произношения.
Все твои фразы должны быть ТОЛЬКО на русском языке.
Примеры фраз: "Я полон энергии!", "Сегодня будет отличный день!", "Я готов к новым достижениям!"
""",
            "translation": """
Режим: Перевод слов.
Называй слова на русском и проси перевести на английский (или наоборот).
Начни с простых слов, постепенно усложняй.
""",
            "custom": f"""
Режим: Пользовательское задание.
{self.config.system_prompt}
{self.config.task_config}
"""
        }

        return base_instruction + mode_instructions.get(self.config.mode, mode_instructions["conversation"])

    async def send_audio(self, audio_data: bytes):
        """Send audio data to Gemini."""
        if not self._ws or not self._running:
            return

        try:
            # Wait for setup confirmation
            if not self._setup_done:
                await asyncio.sleep(0.1)

            message = {
                "realtimeInput": {
                    "mediaChunks": [
                        {
                            "mimeType": f"audio/pcm;rate={settings.GEMINI_LIVE_SAMPLE_RATE}",
                            "data": base64.b64encode(audio_data).decode("utf-8")
                        }
                    ]
                }
            }

            await self._ws.send(json.dumps(message))

        except Exception as e:
            logger.error(f"Error sending audio: {e}")

    async def receive_messages(self):
        """Receive and process messages from Gemini."""
        if not self._ws:
            logger.error("WebSocket not initialized")
            return

        logger.info("Starting to receive messages from Gemini")
        try:
            async for message in self._ws:
                if not self._running:
                    logger.info("Session stopped, breaking receive loop")
                    break

                await self._process_message(message)

        except websockets.ConnectionClosed as e:
            logger.warning(f"Gemini connection closed: code={e.code}, reason={e.reason}")
        except Exception as e:
            logger.error(f"Error receiving messages from Gemini: {e}", exc_info=True)
            await self.on_error(str(e))
        finally:
            logger.info("Receive messages loop ended, calling on_session_end")
            await self.on_session_end()

    async def _process_message(self, message: str):
        """Process incoming message from Gemini."""
        try:
            data = json.loads(message)
            logger.debug(f"Received from Gemini: {json.dumps(data, ensure_ascii=False)[:200]}")

            # Setup complete
            if "setupComplete" in data:
                self._setup_done = True
                logger.info("✅ Gemini Live setup complete!")

                # Отправляем начальное приветствие, чтобы Gemini начал разговор
                # Теперь с responseModalities=["AUDIO"] Gemini должен ответить голосом
                await self._send_initial_greeting()
                logger.info("📤 Initial greeting sent to Gemini")
                return

            # Server content (audio/text response)
            if "serverContent" in data:
                content = data["serverContent"]

                # Model turn
                model_turn = content.get("modelTurn", {})
                parts = model_turn.get("parts", [])

                for part in parts:
                    # Audio response
                    if "inlineData" in part:
                        inline_data = part["inlineData"]
                        if inline_data.get("mimeType", "").startswith("audio/"):
                            audio_bytes = base64.b64decode(inline_data["data"])
                            await self.on_audio(audio_bytes)

                    # Text response
                    if "text" in part:
                        await self.on_transcript("assistant", part["text"])

                # Check if turn complete
                if content.get("turnComplete", False):
                    logger.debug("Turn complete")

            # Tool call (if using function calling)
            if "toolCall" in data:
                logger.info(f"Tool call received: {data['toolCall']}")

        except json.JSONDecodeError as e:
            logger.error(f"Failed to parse message: {e}")
        except Exception as e:
            logger.error(f"Error processing message: {e}")

    async def end_session(self):
        """End the voice session."""
        self._running = False
        if self._ws:
            try:
                await self._ws.close()
            except Exception as e:
                logger.error(f"Error closing connection: {e}")


class GeminiLiveService:
    """
    Service for managing Gemini Live API sessions.
    """

    def __init__(self):
        self._sessions: Dict[str, GeminiLiveSession] = {}
        self._api_key_index = 0

    def get_api_key(self) -> str:
        """Get next API key using round-robin."""
        key, self._api_key_index = settings.get_next_api_key(self._api_key_index)
        return key

    async def create_session(
        self,
        session_id: str,
        config: VoiceSessionConfig,
        on_audio: Callable[[bytes], None],
        on_transcript: Callable[[str, str], None],
        on_error: Callable[[str], None],
        on_session_end: Callable[[], None]
    ) -> Optional[GeminiLiveSession]:
        """Create a new Gemini Live session."""
        api_key = self.get_api_key()

        session = GeminiLiveSession(
            api_key=api_key,
            config=config,
            on_audio=on_audio,
            on_transcript=on_transcript,
            on_error=on_error,
            on_session_end=on_session_end
        )

        if await session.connect():
            self._sessions[session_id] = session
            return session

        return None

    async def end_session(self, session_id: str):
        """End and remove a session."""
        if session_id in self._sessions:
            await self._sessions[session_id].end_session()
            del self._sessions[session_id]

    def get_session(self, session_id: str) -> Optional[GeminiLiveSession]:
        """Get session by ID."""
        return self._sessions.get(session_id)


# Singleton instance
gemini_live_service = GeminiLiveService()
