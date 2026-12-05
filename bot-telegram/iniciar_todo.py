"""
Lanzador unificado: inicia a la vez la API de sincronización (FastAPI) y el Bot de Telegram.
Uso local o en la nube (Render/Railway):
    python iniciar_todo.py
"""
import logging
import os
import threading

import uvicorn
from dotenv import load_dotenv

import api_sync
import telegram_bot

load_dotenv()

logging.basicConfig(
    format="%(asctime)s - %(name)s - %(levelname)s - %(message)s",
    level=logging.INFO,
)
logger = logging.getLogger("iniciar_todo")


def _correr_api() -> None:
    puerto = int(os.getenv("PORT") or os.getenv("SYNC_PORT") or "8000")
    logger.info("Iniciando API de sincronización en http://0.0.0.0:%s", puerto)
    config = uvicorn.Config(api_sync.app, host="0.0.0.0", port=puerto, log_level="info")
    server = uvicorn.Server(config)
    server.install_signal_handlers = lambda: None
    server.run()


def main() -> None:
    hilo_api = threading.Thread(target=_correr_api, daemon=True, name="api-sync")
    hilo_api.start()
    logger.info("Iniciando Bot de Telegram...")
    telegram_bot.main()


if __name__ == "__main__":
    main()
