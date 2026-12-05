from __future__ import annotations

import html
import logging
import os
from typing import Dict, List, Optional

import requests
import uvicorn
from dotenv import load_dotenv
from fastapi import FastAPI, Header, HTTPException, Query
from pydantic import BaseModel, Field

from estado_tareo import GestorTareo

load_dotenv()

logging.basicConfig(
    format="%(asctime)s - %(name)s - %(levelname)s - %(message)s",
    level=logging.INFO,
)
logger = logging.getLogger("api_sync")

DATA_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "data")
TELEGRAM_TOKEN = os.getenv("TELEGRAM_BOT_TOKEN", "").strip()
DEFAULT_CHAT_ID = os.getenv("TELEGRAM_CHAT_ID", "").strip()
SYNC_API_KEY = os.getenv("SYNC_API_KEY", "").strip()
SYNC_PORT = int(os.getenv("SYNC_PORT", "8000"))

app = FastAPI(
    title="Tareo en Obra — API de Sincronización App ↔ Bot Telegram",
    version="1.0.0",
    description="Puente bidireccional entre la app Android Tareo en obra y el bot de Telegram con IA.",
)


class RegistroAppIn(BaseModel):
    codigo: str = ""
    apellidos: str = ""
    nombres: str = ""
    trabajador: str = ""
    obra: str = ""
    cuadrilla: str = ""
    jornada: str = ""
    ingreso_real: Optional[str] = None
    salida_real: Optional[str] = None
    descanso_min: Optional[int] = None
    estado: str = "completo"
    evidencia_ingreso: str = ""
    evidencia_salida: str = ""
    especialidad: str = ""
    rango: str = ""


class SyncTareoPayload(BaseModel):
    chat_id: Optional[int] = Field(default=None, description="ID del chat de Telegram (opcional si está en TELEGRAM_CHAT_ID)")
    obra: Optional[str] = None
    cuadrilla: Optional[str] = None
    fecha: Optional[str] = None
    jornada: Optional[str] = None
    responsable: Optional[str] = "App Android"
    notificar_telegram: bool = True
    registros: List[RegistroAppIn]


def _verificar_api_key(x_api_key: Optional[str]) -> None:
    if SYNC_API_KEY and x_api_key != SYNC_API_KEY:
        raise HTTPException(status_code=401, detail="X-API-Key inválida o faltante.")


def _resolver_chat_id(chat_id: Optional[int]) -> int:
    if chat_id is not None:
        return int(chat_id)
    if DEFAULT_CHAT_ID:
        try:
            return int(DEFAULT_CHAT_ID)
        except ValueError:
            pass
    raise HTTPException(
        status_code=400,
        detail="Falta chat_id. Configura TELEGRAM_CHAT_ID en .env (usa /chatid en el bot) o envíalo en la petición.",
    )


def _ruta_chat(chat_id: int) -> str:
    return os.path.join(DATA_DIR, f"chat_{chat_id}.json")


def _cargar_gestor(chat_id: int) -> GestorTareo:
    gestor = GestorTareo.cargar_desde_archivo(_ruta_chat(chat_id))
    return gestor if gestor is not None else GestorTareo()


def _notificar_telegram(chat_id: int, resumen: Dict[str, object]) -> bool:
    if not TELEGRAM_TOKEN:
        return False
    kpis = resumen["kpis"]
    texto = (
        f"📲 <b>Sincronizado desde App Android</b>\n"
        f"• Obra: <b>{html.escape(str(resumen['obra']))}</b>\n"
        f"• Fecha: <code>{html.escape(str(resumen['fecha']))}</code> | Turno: <code>{html.escape(str(resumen['jornada']))}</code>\n"
        f"• Personal: <b>{resumen['total_trabajadores']}</b> "
        f"({resumen['nuevos']} nuevos, {resumen['actualizados']} actualizados)\n"
        f"• Incidencias pendientes: <b>{kpis['incidencias_pendientes']}</b>\n\n"
        f"Usa /resumen para ver el detalle, dicta ajustes por voz o texto, o usa /exportar para generar el Excel."
    )
    try:
        r = requests.post(
            f"https://api.telegram.org/bot{TELEGRAM_TOKEN}/sendMessage",
            json={"chat_id": chat_id, "text": texto, "parse_mode": "HTML"},
            timeout=10,
        )
        r.raise_for_status()
        return True
    except Exception:
        logger.exception("No se pudo enviar la notificación a Telegram:")
        return False


@app.get("/health")
def health():
    return {
        "ok": True,
        "servicio": "tareo-sync-api",
        "chat_id_configurado": bool(DEFAULT_CHAT_ID),
        "api_key_activa": bool(SYNC_API_KEY),
    }


@app.post("/api/tareo/sync")
def sincronizar_desde_android(
    payload: SyncTareoPayload,
    x_api_key: Optional[str] = Header(default=None),
):
    _verificar_api_key(x_api_key)
    chat_id = _resolver_chat_id(payload.chat_id)

    gestor = _cargar_gestor(chat_id)
    try:
        resultado = gestor.sincronizar_desde_app(
            registros=[r.model_dump() for r in payload.registros],
            obra=payload.obra,
            cuadrilla=payload.cuadrilla,
            fecha_servicio=payload.fecha,
            jornada_nombre=payload.jornada,
            responsable=payload.responsable,
        )
    except ValueError as e:
        raise HTTPException(status_code=400, detail=str(e))

    gestor.guardar_en_archivo(_ruta_chat(chat_id))

    notificado = False
    if payload.notificar_telegram:
        notificado = _notificar_telegram(chat_id, resultado)

    return {
        "ok": True,
        "chat_id": chat_id,
        "notificado_telegram": notificado,
        "resumen": resultado,
        "revision": gestor.revision,
        "estado_cierre": gestor.estado_cierre,
        "trabajadores": gestor.filas_tareo(),
        "incidencias": gestor.filas_incidencias(),
    }


@app.get("/api/tareo/estado")
def obtener_estado_para_android(
    chat_id: Optional[int] = Query(default=None),
    x_api_key: Optional[str] = Header(default=None),
):
    _verificar_api_key(x_api_key)
    cid = _resolver_chat_id(chat_id)
    gestor = _cargar_gestor(cid)

    return {
        "ok": True,
        "chat_id": cid,
        "obra": gestor.obra,
        "cuadrilla": gestor.cuadrilla,
        "fecha": gestor.fecha_servicio,
        "jornada": gestor.jornada_nombre,
        "turno": gestor.turno_referencia_str,
        "origen_datos": gestor.origen_datos,
        "revision": gestor.revision,
        "estado_cierre": gestor.estado_cierre,
        "kpis": gestor.resumen_kpis(),
        "trabajadores": [
            {
                "codigo": t.codigo,
                "nombre": t.nombre,
                "ingreso": t.ingreso,
                "salida": t.salida,
                "descanso_min": t.descanso_min,
                "origen_ingreso": t.origen_ingreso,
                "origen_salida": t.origen_salida,
                "captura_ingreso": t.captura_ingreso,
                "captura_salida": t.captura_salida,
                "es_alta_provisional": t.es_alta_provisional,
                "especialidad": t.especialidad,
                "rango": t.rango,
            }
            for t in gestor.trabajadores
        ],
        "incidencias": gestor.filas_incidencias(),
        "auditoria": gestor.filas_auditoria()[-15:],
    }


if __name__ == "__main__":
    logger.info("Iniciando API de sincronización en http://0.0.0.0:%s", SYNC_PORT)
    uvicorn.run(app, host="0.0.0.0", port=SYNC_PORT)
