import html
import logging
import os
from typing import Dict, Optional

import requests
from dotenv import load_dotenv
from telegram import InlineKeyboardButton, InlineKeyboardMarkup, InputFile, Update
from telegram.ext import (
    Application,
    CallbackQueryHandler,
    CommandHandler,
    ContextTypes,
    MessageHandler,
    filters,
)

from dictado_ia import traducir_dictado
from estado_tareo import GestorTareo, formatear_minutos_hm
from exportar_excel import generar_excel_tareo

load_dotenv()

logging.basicConfig(
    format="%(asctime)s - %(name)s - %(levelname)s - %(message)s",
    level=logging.INFO,
)
logger = logging.getLogger(__name__)

TELEGRAM_TOKEN = os.getenv("TELEGRAM_BOT_TOKEN")
DEFAULT_CHAT_ID = os.getenv("TELEGRAM_CHAT_ID")
BASE_URL = f"https://api.telegram.org/bot{TELEGRAM_TOKEN}"
DATA_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "data")

# Caché en memoria sincronizada con disco (data/chat_<id>.json) + marca de tiempo para recarga en vivo
GESTORES_POR_CHAT: Dict[int, GestorTareo] = {}
MTIME_POR_CHAT: Dict[int, float] = {}


def _ruta_estado_chat(chat_id: int) -> str:
    return os.path.join(DATA_DIR, f"chat_{chat_id}.json")


def guardar_gestor(chat_id: int, gestor: GestorTareo) -> None:
    ruta = _ruta_estado_chat(chat_id)
    try:
        gestor.guardar_en_archivo(ruta)
        MTIME_POR_CHAT[chat_id] = os.path.getmtime(ruta)
    except Exception:
        logger.exception("No se pudo guardar el estado del chat %s:", chat_id)


def obtener_gestor(chat_id: int) -> GestorTareo:
    ruta = _ruta_estado_chat(chat_id)
    existe = os.path.exists(ruta)
    mtime_actual = os.path.getmtime(ruta) if existe else 0.0

    # Si api_sync.py actualizó el archivo en disco, recargarlo al instante
    if chat_id in GESTORES_POR_CHAT and existe and mtime_actual != MTIME_POR_CHAT.get(chat_id, 0.0):
        recargado = GestorTareo.cargar_desde_archivo(ruta)
        if recargado is not None:
            GESTORES_POR_CHAT[chat_id] = recargado
            MTIME_POR_CHAT[chat_id] = mtime_actual
            return recargado

    if chat_id not in GESTORES_POR_CHAT:
        cargado = GestorTareo.cargar_desde_archivo(ruta) if existe else None
        if cargado is not None:
            GESTORES_POR_CHAT[chat_id] = cargado
            MTIME_POR_CHAT[chat_id] = mtime_actual
        else:
            gestor_nuevo = GestorTareo()
            GESTORES_POR_CHAT[chat_id] = gestor_nuevo
            guardar_gestor(chat_id, gestor_nuevo)
    return GESTORES_POR_CHAT[chat_id]


def esc(texto: object) -> str:
    return html.escape(str(texto if texto is not None else ""))


def nombre_responsable(update: Update) -> str:
    user = update.effective_user
    if user and user.full_name:
        return f"Residente de obra ({user.full_name})"
    return "Residente de obra"


# --- Funciones compatibles para envío directo de comprobantes ---
def enviar_comprobante(mensaje: str, chat_id: Optional[str] = None, ruta_foto: Optional[str] = None, markdown: bool = True):
    chat_id = chat_id or DEFAULT_CHAT_ID
    parse_mode = "Markdown" if markdown else None

    if ruta_foto and os.path.exists(ruta_foto):
        data = {"chat_id": chat_id, "caption": mensaje}
        if parse_mode:
            data["parse_mode"] = parse_mode
        with open(ruta_foto, "rb") as foto:
            r = requests.post(f"{BASE_URL}/sendPhoto", data=data, files={"photo": foto}, timeout=15)
    else:
        payload = {"chat_id": chat_id, "text": mensaje}
        if parse_mode:
            payload["parse_mode"] = parse_mode
        r = requests.post(f"{BASE_URL}/sendMessage", json=payload, timeout=15)

    r.raise_for_status()
    return r.json()


def formatear_comprobante_salida(nombre, fecha_salida, jornada_neta, descanso_min, acumulado, extra_estado=None):
    texto = (
        f"<b>Comprobante de Salida — Tareo en Obra</b>\n"
        f"{esc(nombre)}, salida {esc(fecha_salida)}.\n"
        f"• Jornada neta: {esc(jornada_neta)} (descanso {esc(descanso_min)} min)\n"
        f"• Acumulado semanal: {esc(acumulado)}"
    )
    if extra_estado:
        texto += f"\n• Horas extra: {esc(extra_estado)}"
    return texto


# --- Teclados Inline ---
def teclado_menu_principal(gestor: GestorTareo) -> InlineKeyboardMarkup:
    pend = len(gestor.obtener_incidencias_pendientes())
    etiqueta_inc = f"⚠️ Incidencias ({pend})" if pend else "✅ Incidencias (0)"
    etiqueta_cierre = "🔒 Cerrar tareo" if gestor.estado_cierre == "Abierto" else f"🔓 Abrir R{gestor.revision + 1}"
    return InlineKeyboardMarkup(
        [
            [
                InlineKeyboardButton("📊 Exportar Excel", callback_data="accion_exportar"),
                InlineKeyboardButton("📋 Ver resumen", callback_data="accion_resumen"),
            ],
            [
                InlineKeyboardButton(etiqueta_inc, callback_data="accion_incidencias"),
                InlineKeyboardButton("🧾 Comprobantes", callback_data="accion_comprobantes"),
            ],
            [
                InlineKeyboardButton(etiqueta_cierre, callback_data="accion_cerrar"),
                InlineKeyboardButton("🔄 Cargar demo", callback_data="accion_reiniciar"),
            ],
        ]
    )


def teclado_confirmacion() -> InlineKeyboardMarkup:
    return InlineKeyboardMarkup(
        [
            [
                InlineKeyboardButton("✅ Confirmar y aplicar", callback_data="confirmar_tareo"),
                InlineKeyboardButton("❌ Descartar", callback_data="descartar_tareo"),
            ]
        ]
    )


def teclado_post_accion() -> InlineKeyboardMarkup:
    return InlineKeyboardMarkup(
        [
            [
                InlineKeyboardButton("📊 Exportar Excel", callback_data="accion_exportar"),
                InlineKeyboardButton("⚠️ Incidencias", callback_data="accion_incidencias"),
            ],
            [
                InlineKeyboardButton("📋 Resumen", callback_data="accion_resumen"),
                InlineKeyboardButton("🏠 Menú", callback_data="accion_menu"),
            ],
        ]
    )


def teclado_incidencias(gestor: GestorTareo) -> InlineKeyboardMarkup:
    filas = []
    for inc in gestor.obtener_incidencias_pendientes():
        filas.append(
            [
                InlineKeyboardButton(
                    f"✅ Aprobar {inc.id}", callback_data=f"inc_aprobar:{inc.id}"
                ),
                InlineKeyboardButton(
                    f"❌ Rechazar {inc.id}", callback_data=f"inc_rechazar:{inc.id}"
                ),
            ]
        )
    filas.append(
        [
            InlineKeyboardButton("📊 Exportar Excel", callback_data="accion_exportar"),
            InlineKeyboardButton("🏠 Menú", callback_data="accion_menu"),
        ]
    )
    return InlineKeyboardMarkup(filas)


def teclado_comprobantes(gestor: GestorTareo) -> InlineKeyboardMarkup:
    filas = []
    par = []
    for t in gestor.trabajadores:
        par.append(InlineKeyboardButton(f"🧾 {t.nombre}", callback_data=f"comp:{t.codigo}"))
        if len(par) == 2:
            filas.append(par)
            par = []
    if par:
        filas.append(par)
    filas.append([InlineKeyboardButton("🏠 Menú", callback_data="accion_menu")])
    return InlineKeyboardMarkup(filas)


# --- Formateadores de mensajes HTML ---
def texto_menu_principal(gestor: GestorTareo) -> str:
    kpis = gestor.resumen_kpis()
    nomina = gestor.nomina_nombres()
    nomina_txt = ", ".join(nomina) if nomina else "Sin personal cargado (envía el CSV de la app o dicta altas)"
    return (
        f"👷‍♂️ <b>Asistente IA — Tareo en Obra</b>\n"
        f"Obra: <b>{esc(gestor.obra)}</b> | Cuadrilla: <b>{esc(gestor.cuadrilla)}</b>\n"
        f"Turno: <code>{esc(gestor.turno_referencia_str)}</code>\n"
        f"Fecha: <code>{esc(gestor.fecha_servicio)}</code> | "
        f"Revisión: <b>R{gestor.revision}</b> ({esc(gestor.estado_cierre)}) | Origen: <i>{esc(gestor.origen_datos)}</i>\n\n"
        f"📌 <b>Estado actual:</b>\n"
        f"• Personal: {kpis['total_trabajadores']} trabajadores\n"
        f"• Incidencias pendientes: {kpis['incidencias_pendientes']}\n"
        f"• Eventos en auditoría: {kpis['eventos_auditoria']}\n\n"
        f"📲 <b>Vincular con la App Android:</b> comparte aquí directamente el archivo <code>cierre-YYYY-MM-DD.csv</code> "
        f"(o <code>.json</code>) exportado desde la app para reemplazar la demo con tu proyecto real.\n\n"
        f"🎙️ Luego envíame una <b>nota de voz</b> o <b>texto</b> dictando ajustes, salidas, descansos, "
        f"tardanzas, horas extra, faltas de EPP o altas provisionales.\n\n"
        f"📋 <b>Nómina activa:</b> {esc(nomina_txt)}\n\n"
        f"Comandos: /obra · /exportar · /resumen · /incidencias · /comprobante · /cerrar · /reiniciar"
    )


def formatear_respuesta_tareo(resultado: dict) -> str:
    transcripcion = resultado.get("transcripcion", "").strip()
    registros = resultado.get("registros", [])
    incidencias = resultado.get("incidencias", [])
    altas = resultado.get("altas_provisionales", [])
    alertas = resultado.get("alertas_ambiguedad", [])

    lineas = []
    for r in registros:
        nombre = r.get("trabajador", "Sin nombre")
        partes = []
        if r.get("hora_ingreso"):
            partes.append(f"ingreso {r['hora_ingreso']}")
        if r.get("hora_salida"):
            partes.append(f"salida {r['hora_salida']}")
        if r.get("horas_turno") is not None:
            partes.append(f"turno {float(r['horas_turno']):g}h")
        if r.get("descanso_min") is not None:
            partes.append(f"descanso {int(r['descanso_min'])} min")
        if r.get("tardanza_min") is not None:
            partes.append(f"tardanza {int(r['tardanza_min'])} min")
        if r.get("horas_extra") is not None and float(r["horas_extra"]) > 0:
            partes.append(f"+{float(r['horas_extra']):g}h extra")
        detalle = " | ".join(partes) if partes else "sin cambios horarios"
        lineas.append(f"• <b>{esc(nombre)}</b>: {esc(detalle)}")

    mensaje = (
        f"📝 <b>Dictado interpretado (Pendiente de confirmación)</b>\n"
        f"<i>\"{esc(transcripcion)}\"</i>\n\n"
    )

    if lineas:
        mensaje += "<b>Cambios de asistencia:</b>\n" + "\n".join(lineas) + "\n\n"
    elif not incidencias and not altas:
        mensaje += "• No se detectaron cambios para trabajadores de la nómina.\n\n"

    if incidencias:
        bloque_inc = "\n".join(
            f"• <b>{esc(i.get('trabajador'))}</b> — {esc(i.get('incidencia'))} "
            f"({int(i.get('minutos_propuestos') or 0)} min): {esc(i.get('motivo'))}"
            for i in incidencias
        )
        mensaje += f"⚠️ <b>Incidencias detectadas:</b>\n{bloque_inc}\n\n"

    if altas:
        bloque_altas = "\n".join(
            f"• <b>{esc(a.get('trabajador'))}</b> (Alta provisional"
            f"{' | ingreso ' + esc(a['hora_ingreso']) if a.get('hora_ingreso') else ''}"
            f"{' | salida ' + esc(a['hora_salida']) if a.get('hora_salida') else ''})"
            for a in altas
        )
        mensaje += f"🆕 <b>Altas provisionales:</b>\n{bloque_altas}\n\n"

    if alertas:
        bloque_alertas = "\n".join(f"• {esc(a)}" for a in alertas)
        mensaje += f"🔎 <b>Alertas por revisar:</b>\n{bloque_alertas}\n\n"

    mensaje += "Confirma estos cambios para actualizar el tareo y el Excel."
    return mensaje


def texto_resumen(gestor: GestorTareo) -> str:
    filas = gestor.filas_tareo()
    kpis = gestor.resumen_kpis()

    lineas = [
        f"📋 <b>Resumen de Tareo — {esc(gestor.obra)} (Cuadrilla {esc(gestor.cuadrilla)})</b>",
        f"Fecha: <code>{esc(gestor.fecha_servicio)}</code> | Turno: <code>{esc(gestor.jornada_nombre)}</code> | "
        f"Revisión: <b>R{gestor.revision}</b> | Estado: <b>{esc(gestor.estado_cierre)}</b>\n",
    ]

    if not filas:
        lineas.append("Aún no hay trabajadores cargados. Envía el CSV de la app Android o dicta altas provisionales.")
        return "\n".join(lineas)

    for f in filas:
        ing = str(f["Ingreso (hora de Lima)"])[-5:] if f["Ingreso (hora de Lima)"] else "--:--"
        sal = str(f["Salida (hora de Lima)"])[-5:] if f["Salida (hora de Lima)"] else "--:--"
        extra_txt = ""
        if int(f["Extra observadas (min)"]) > 0:
            extra_txt = (
                f" | Extra: {f['Extra observadas (min)']}m "
                f"(Aprob: {f['Extra aprobadas (min)']}m / Pend: {f['Extra pendientes (min)']}m)"
            )
        inc_txt = f" [{f['Incidencias pendientes']}]" if f["Incidencias pendientes"] else ""
        lineas.append(
            f"• <code>{esc(f['Código'])}</code> <b>{esc(f['Trabajador'])}</b>\n"
            f"  {ing}–{sal} | Desc: {f['Descanso (min)']}m | Tard: {f['Tardanza (min)']}m | "
            f"Neto: <b>{f['Neto observado (min)']}m</b>{extra_txt}\n"
            f"  Estado: <i>{esc(f['Estado'])}</i>{esc(inc_txt)}"
        )

    lineas.append(
        f"\n<b>Totales:</b> Neto {kpis['neto_total_min']} min ({formatear_minutos_hm(kpis['neto_total_min'])}) | "
        f"Extra obs: {kpis['extra_observadas_min']} min | "
        f"Pendientes: {kpis['incidencias_pendientes']}"
    )
    return "\n".join(lineas)


def texto_incidencias(gestor: GestorTareo) -> str:
    lineas = [
        f"⚠️ <b>Incidencias — {esc(gestor.obra)} (R{gestor.revision})</b>\n"
    ]
    if not gestor.incidencias:
        lineas.append("No hay incidencias registradas.")
        return "\n".join(lineas)

    for inc in gestor.incidencias:
        icono = "🟡" if inc.estado == "Pendiente" else ("🟢" if inc.estado == "Aprobada" else "🔴")
        dec_txt = f"\n  Decisión: {esc(inc.decision)}" if inc.decision else ""
        cap_txt = f" | Captura: <code>{esc(inc.captura)}</code>" if inc.captura else ""
        lineas.append(
            f"{icono} <b>{esc(inc.id)}</b> — {esc(inc.trabajador)} ({esc(inc.incidencia)})\n"
            f"  Estado: <b>{esc(inc.estado)}</b> | Propuesto: {inc.minutos_propuestos} min{cap_txt}\n"
            f"  Motivo: {esc(inc.motivo)}{dec_txt}"
        )

    pend = len(gestor.obtener_incidencias_pendientes())
    if pend:
        lineas.append("\nUsa los botones de abajo para aprobar o rechazar cada incidencia pendiente:")
    else:
        lineas.append("\n✅ No quedan incidencias pendientes.")
    return "\n".join(lineas)


# --- Envío del archivo Excel ---
async def enviar_excel_al_chat(chat_id: int, context: ContextTypes.DEFAULT_TYPE, gestor: GestorTareo, responsable: str):
    nombre_archivo, ruta_archivo, buffer = generar_excel_tareo(
        gestor=gestor,
        responsable=responsable,
        registrar_auditoria=True,
    )
    guardar_gestor(chat_id, gestor)
    kpis = gestor.resumen_kpis()
    caption = (
        f"📊 <b>Excel de Tareo generado</b>\n"
        f"Archivo: <code>{esc(nombre_archivo)}</code>\n"
        f"Obra: <b>{esc(gestor.obra)}</b> | Turno: {esc(gestor.jornada_nombre)} | R{gestor.revision} ({esc(gestor.estado_cierre)})\n\n"
        f"• Hoja <b>Tareo</b>: {kpis['total_trabajadores']} trabajadores ({kpis['neto_total_min']} min netos)\n"
        f"• Hoja <b>Incidencias</b>: {kpis['incidencias_totales']} totales ({kpis['incidencias_pendientes']} pendientes)\n"
        f"• Hoja <b>Auditoría</b>: {kpis['eventos_auditoria']} registros"
    )
    await context.bot.send_document(
        chat_id=chat_id,
        document=InputFile(buffer, filename=nombre_archivo),
        caption=caption,
        parse_mode="HTML",
        reply_markup=teclado_menu_principal(gestor),
    )
    logger.info("Excel exportado y enviado: %s", ruta_archivo)


# --- Handlers de comandos ---
async def cmd_start(update: Update, context: ContextTypes.DEFAULT_TYPE):
    gestor = obtener_gestor(update.effective_chat.id)
    await update.message.reply_text(
        texto_menu_principal(gestor),
        parse_mode="HTML",
        reply_markup=teclado_menu_principal(gestor),
    )


async def cmd_chatid(update: Update, context: ContextTypes.DEFAULT_TYPE):
    chat_id = update.effective_chat.id
    await update.message.reply_text(
        f"🆔 <b>ID de este chat:</b> <code>{chat_id}</code>\n"
        f"Copia este número en tu <code>.env</code> como <code>TELEGRAM_CHAT_ID={chat_id}</code> "
        f"para que la app Android sincronice directo con este chat.",
        parse_mode="HTML",
    )


async def cmd_obra(update: Update, context: ContextTypes.DEFAULT_TYPE):
    chat_id = update.effective_chat.id
    gestor = obtener_gestor(chat_id)
    args_txt = " ".join(context.args).strip()

    if not args_txt:
        await update.message.reply_text(
            "🏗️ <b>Configurar proyecto/obra</b>\n"
            "Usa este formato:\n"
            "<code>/obra Nombre de tu obra | diurna</code>\n"
            "<code>/obra Nombre de tu obra | nocturna</code>\n\n"
            "Si quieres empezar con nómina vacía (sin datos demo), agrega <code>| vacio</code>:\n"
            "<code>/obra Edificio Miraflores | diurna | vacio</code>\n\n"
            "💡 <i>O simplemente envíame el archivo CSV exportado desde la app Android y se configurará todo automáticamente.</i>",
            parse_mode="HTML",
        )
        return

    partes = [p.strip() for p in args_txt.split("|") if p.strip()]
    nombre_obra = partes[0]
    jornada = partes[1] if len(partes) >= 2 else "Diurna"
    limpiar = any(p.lower() in ("vacio", "vacío", "limpiar", "nuevo") for p in partes[1:])

    gestor.configurar_proyecto(
        obra=nombre_obra,
        jornada_nombre=jornada,
        responsable=nombre_responsable(update),
        limpiar_nomina=limpiar,
    )
    guardar_gestor(chat_id, gestor)

    await update.message.reply_text(
        f"✅ <b>Proyecto actualizado</b>\n"
        f"• Obra: <b>{esc(gestor.obra)}</b>\n"
        f"• Turno: <code>{esc(gestor.turno_referencia_str)}</code>\n"
        f"• Fecha: <code>{esc(gestor.fecha_servicio)}</code>\n"
        f"• Personal cargado: {len(gestor.trabajadores)} trabajadores",
        parse_mode="HTML",
        reply_markup=teclado_menu_principal(gestor),
    )


async def cmd_resumen(update: Update, context: ContextTypes.DEFAULT_TYPE):
    gestor = obtener_gestor(update.effective_chat.id)
    await update.message.reply_text(
        texto_resumen(gestor),
        parse_mode="HTML",
        reply_markup=teclado_post_accion(),
    )


async def cmd_incidencias(update: Update, context: ContextTypes.DEFAULT_TYPE):
    gestor = obtener_gestor(update.effective_chat.id)
    await update.message.reply_text(
        texto_incidencias(gestor),
        parse_mode="HTML",
        reply_markup=teclado_incidencias(gestor),
    )


async def cmd_exportar(update: Update, context: ContextTypes.DEFAULT_TYPE):
    gestor = obtener_gestor(update.effective_chat.id)
    espera = await update.message.reply_text("📊 Generando Excel de tareo con 3 hojas...")
    try:
        await enviar_excel_al_chat(
            chat_id=update.effective_chat.id,
            context=context,
            gestor=gestor,
            responsable=nombre_responsable(update),
        )
        await espera.delete()
    except Exception as e:
        logger.exception("Error exportando Excel:")
        await espera.edit_text(f"⚠️ No se pudo generar el Excel: {e}")


async def cmd_comprobante(update: Update, context: ContextTypes.DEFAULT_TYPE):
    gestor = obtener_gestor(update.effective_chat.id)
    await update.message.reply_text(
        "🧾 <b>Emitir comprobante de jornada</b>\nSelecciona el trabajador:",
        parse_mode="HTML",
        reply_markup=teclado_comprobantes(gestor),
    )


async def cmd_cerrar(update: Update, context: ContextTypes.DEFAULT_TYPE):
    chat_id = update.effective_chat.id
    gestor = obtener_gestor(chat_id)
    estado, rev = gestor.alternar_cierre(responsable=nombre_responsable(update))
    guardar_gestor(chat_id, gestor)
    await update.message.reply_text(
        f"✅ Estado del tareo actualizado: <b>{esc(estado)}</b> (Revisión <b>R{rev}</b>).",
        parse_mode="HTML",
        reply_markup=teclado_post_accion(),
    )


async def cmd_reiniciar(update: Update, context: ContextTypes.DEFAULT_TYPE):
    chat_id = update.effective_chat.id
    gestor = obtener_gestor(chat_id)
    gestor.cargar_demo()
    guardar_gestor(chat_id, gestor)
    context.user_data.pop("ultimo_tareo", None)
    await update.message.reply_text(
        "🔄 Datos de demostración cargados (revisión inicial <b>R1</b>).",
        parse_mode="HTML",
        reply_markup=teclado_menu_principal(gestor),
    )


# --- Handler de documentos (CSV / JSON exportado desde la app Android) ---
async def manejar_documento(update: Update, context: ContextTypes.DEFAULT_TYPE):
    chat_id = update.effective_chat.id
    gestor = obtener_gestor(chat_id)
    doc = update.message.document
    nombre_archivo = (doc.file_name or "archivo.csv").strip()
    ext = os.path.splitext(nombre_archivo)[1].lower()

    if ext not in (".csv", ".json"):
        await update.message.reply_text(
            "⚠️ Para vincular con la app <b>Tareo en obra</b>, envíame el archivo <code>.csv</code> "
            "(por ejemplo <code>cierre-2026-12-05.csv</code>) o <code>.json</code> exportado desde la app.",
            parse_mode="HTML",
        )
        return

    espera = await update.message.reply_text(f"📥 Importando <code>{esc(nombre_archivo)}</code> desde la app...", parse_mode="HTML")
    try:
        archivo_tg = await doc.get_file()
        contenido_bytes = bytes(await archivo_tg.download_as_bytearray())
        try:
            contenido_str = contenido_bytes.decode("utf-8-sig")
        except UnicodeDecodeError:
            contenido_str = contenido_bytes.decode("latin-1")

        if ext == ".csv":
            info = gestor.cargar_desde_csv(
                contenido_csv=contenido_str,
                nombre_archivo=nombre_archivo,
                responsable=nombre_responsable(update),
            )
        else:
            info = gestor.cargar_desde_json(
                contenido_json=contenido_str,
                nombre_archivo=nombre_archivo,
                responsable=nombre_responsable(update),
            )

        guardar_gestor(chat_id, gestor)
        context.user_data.pop("ultimo_tareo", None)

        alertas_lineas = []
        if info["turnos_abiertos"]:
            alertas_lineas.append(f"• ⏳ Turnos abiertos sin salida: <b>{info['turnos_abiertos']}</b> (puedes dictar sus salidas por voz)")
        if info["provisionales"]:
            alertas_lineas.append(f"• 🟡 Trabajadores provisionales: <b>{info['provisionales']}</b> (creadas como incidencias pendientes)")
        if info["extras_detectadas"]:
            alertas_lineas.append(f"• ⏱️ Horas extra detectadas: <b>{info['extras_detectadas']}</b> (pendientes de aprobación)")

        bloque_alertas = ("\n" + "\n".join(alertas_lineas) + "\n") if alertas_lineas else "\n• ✅ Sin alertas pendientes en la importación.\n"

        await espera.edit_text(
            f"✅ <b>Tareo vinculado desde la App Android</b>\n"
            f"Archivo: <code>{esc(nombre_archivo)}</code>\n"
            f"• Obra: <b>{esc(info['obra'])}</b>\n"
            f"• Fecha: <code>{esc(info['fecha'])}</code>\n"
            f"• Turno detectado: <code>{esc(info['turno'])}</code>\n"
            f"• Personal cargado: <b>{info['total_trabajadores']} trabajadores</b>"
            f"{bloque_alertas}\n"
            f"🎙️ Ya puedes dictar por <b>voz o texto</b> ajustes para esta nómina real, revisar incidencias o exportar el Excel de 3 hojas.",
            parse_mode="HTML",
            reply_markup=teclado_post_accion(),
        )
    except Exception as e:
        logger.exception("Error importando archivo desde la app:")
        await espera.edit_text(f"⚠️ No se pudo importar <code>{esc(nombre_archivo)}</code>: {esc(e)}", parse_mode="HTML")


# --- Handlers de voz y texto ---
async def manejar_voz(update: Update, context: ContextTypes.DEFAULT_TYPE):
    gestor = obtener_gestor(update.effective_chat.id)
    mensaje_espera = await update.message.reply_text("🎙️ Procesando dictado de voz con IA...")
    try:
        media = update.message.voice or update.message.audio
        mime = media.mime_type or "audio/ogg"
        archivo_voz = await media.get_file()
        audio_bytes = bytes(await archivo_voz.download_as_bytearray())

        resultado = traducir_dictado(
            audio_bytes=audio_bytes,
            mime_type=mime,
            nomina=gestor.nomina_nombres(),
            turno_referencia=gestor.turno_referencia_str,
        )
        context.user_data["ultimo_tareo"] = {
            "resultado": resultado,
            "canal": "Dictado voz",
        }

        await mensaje_espera.edit_text(
            formatear_respuesta_tareo(resultado),
            parse_mode="HTML",
            reply_markup=teclado_confirmacion(),
        )
    except Exception as e:
        logger.exception("Error procesando audio:")
        await mensaje_espera.edit_text(f"⚠️ Ocurrió un error al interpretar el audio: {e}")


async def manejar_texto(update: Update, context: ContextTypes.DEFAULT_TYPE):
    gestor = obtener_gestor(update.effective_chat.id)
    texto_usuario = update.message.text
    mensaje_espera = await update.message.reply_text("📝 Interpretando dictado con IA...")
    try:
        resultado = traducir_dictado(
            texto=texto_usuario,
            nomina=gestor.nomina_nombres(),
            turno_referencia=gestor.turno_referencia_str,
        )
        context.user_data["ultimo_tareo"] = {
            "resultado": resultado,
            "canal": "Dictado texto",
        }

        await mensaje_espera.edit_text(
            formatear_respuesta_tareo(resultado),
            parse_mode="HTML",
            reply_markup=teclado_confirmacion(),
        )
    except Exception as e:
        logger.exception("Error procesando texto:")
        await mensaje_espera.edit_text(f"⚠️ Ocurrió un error al interpretar el dictado: {e}")


# --- Handler unificado de botones inline ---
async def manejar_botones(update: Update, context: ContextTypes.DEFAULT_TYPE):
    query = update.callback_query
    await query.answer()

    chat_id = update.effective_chat.id
    gestor = obtener_gestor(chat_id)
    responsable = nombre_responsable(update)
    data = query.data

    if data == "confirmar_tareo":
        pendiente = context.user_data.get("ultimo_tareo")
        if not pendiente:
            await query.edit_message_text(
                "⚠️ No hay un dictado pendiente en memoria.",
                reply_markup=teclado_menu_principal(gestor),
            )
            return

        resumen_aplicado = gestor.aplicar_dictado(
            resultado_ia=pendiente["resultado"],
            canal=pendiente["canal"],
            responsable=responsable,
        )
        guardar_gestor(chat_id, gestor)
        context.user_data.pop("ultimo_tareo", None)

        afectados = resumen_aplicado["afectados"]
        inc_creadas = resumen_aplicado["incidencias_creadas"]
        altas = resumen_aplicado["altas_creadas"]

        lineas = [
            f"✅ <b>Dictado confirmado y aplicado</b> (<code>{esc(resumen_aplicado['id_dictado'])}</code>)",
            f"Obra: {esc(gestor.obra)} | Revisión: <b>R{gestor.revision}</b>\n",
        ]
        if afectados:
            lineas.append(f"• Personal actualizado ({len(afectados)}): {esc(', '.join(afectados))}")
        if altas:
            lineas.append(f"• Altas provisionales: {esc(', '.join(altas))}")
        if inc_creadas:
            lineas.append("• Incidencias generadas/actualizadas:\n  - " + "\n  - ".join(esc(x) for x in inc_creadas))
        if not afectados and not altas and not inc_creadas:
            lineas.append("• Se registró el evento en la hoja de Auditoría.")

        await query.edit_message_text(
            "\n".join(lineas),
            parse_mode="HTML",
            reply_markup=teclado_post_accion(),
        )
        return

    if data == "descartar_tareo":
        context.user_data.pop("ultimo_tareo", None)
        await query.edit_message_text(
            "🗑️ Dictado descartado. Envía un nuevo audio o texto cuando estés listo.",
            reply_markup=teclado_menu_principal(gestor),
        )
        return

    if data == "accion_menu":
        await query.edit_message_text(
            texto_menu_principal(gestor),
            parse_mode="HTML",
            reply_markup=teclado_menu_principal(gestor),
        )
        return

    if data == "accion_resumen":
        await query.edit_message_text(
            texto_resumen(gestor),
            parse_mode="HTML",
            reply_markup=teclado_post_accion(),
        )
        return

    if data == "accion_incidencias":
        await query.edit_message_text(
            texto_incidencias(gestor),
            parse_mode="HTML",
            reply_markup=teclado_incidencias(gestor),
        )
        return

    if data == "accion_comprobantes":
        await query.edit_message_text(
            "🧾 <b>Emitir comprobante de jornada</b>\nSelecciona el trabajador:",
            parse_mode="HTML",
            reply_markup=teclado_comprobantes(gestor),
        )
        return

    if data == "accion_exportar":
        try:
            await enviar_excel_al_chat(chat_id, context, gestor, responsable)
        except Exception as e:
            logger.exception("Error exportando Excel desde botón:")
            await context.bot.send_message(chat_id=chat_id, text=f"⚠️ Error al exportar Excel: {e}")
        return

    if data == "accion_cerrar":
        estado, rev = gestor.alternar_cierre(responsable=responsable)
        guardar_gestor(chat_id, gestor)
        await query.edit_message_text(
            f"✅ Estado del tareo actualizado: <b>{esc(estado)}</b> (Revisión <b>R{rev}</b>).",
            parse_mode="HTML",
            reply_markup=teclado_menu_principal(gestor),
        )
        return

    if data == "accion_reiniciar":
        gestor.cargar_demo()
        guardar_gestor(chat_id, gestor)
        context.user_data.pop("ultimo_tareo", None)
        await query.edit_message_text(
            "🔄 Datos de demostración cargados (revisión inicial <b>R1</b>).\n\n"
            + texto_menu_principal(gestor),
            parse_mode="HTML",
            reply_markup=teclado_menu_principal(gestor),
        )
        return

    if data.startswith("inc_aprobar:") or data.startswith("inc_rechazar:"):
        aprobar = data.startswith("inc_aprobar:")
        inc_id = data.split(":", 1)[1]
        inc = gestor.resolver_incidencia(inc_id, aprobar=aprobar, responsable=responsable)
        guardar_gestor(chat_id, gestor)
        encabezado = (
            f"✅ <b>{esc(inc.id)}</b> ({esc(inc.trabajador)}) marcada como <b>{esc(inc.estado)}</b>.\n\n"
            if inc
            else "⚠️ No se encontró la incidencia.\n\n"
        )
        await query.edit_message_text(
            encabezado + texto_incidencias(gestor),
            parse_mode="HTML",
            reply_markup=teclado_incidencias(gestor),
        )
        return

    if data.startswith("comp:"):
        codigo = data.split(":", 1)[1]
        trabajador = next((t for t in gestor.trabajadores if t.codigo == codigo), None)
        if not trabajador:
            await query.edit_message_text("⚠️ Trabajador no encontrado.", reply_markup=teclado_menu_principal(gestor))
            return

        fila = gestor.calcular_fila_trabajador(trabajador)
        extra_estado = None
        if int(fila["Extra observadas (min)"]) > 0:
            extra_estado = (
                f"{fila['Extra observadas (min)']} min observadas "
                f"(aprobadas: {fila['Extra aprobadas (min)']} min, pendientes: {fila['Extra pendientes (min)']} min)"
            )

        texto_comp = formatear_comprobante_salida(
            nombre=trabajador.nombre,
            fecha_salida=fila["Salida (hora de Lima)"] or "Sin registro",
            jornada_neta=f"{fila['Neto observado (min)']} min ({formatear_minutos_hm(int(fila['Neto observado (min)']))})",
            descanso_min=fila["Descanso (min)"],
            acumulado=f"{fila['Acumulado semanal observado (min)']} min ({formatear_minutos_hm(int(fila['Acumulado semanal observado (min)']))})",
            extra_estado=extra_estado,
        )
        gestor.registrar_auditoria(
            accion="Comprobante emitido",
            personal=trabajador.nombre,
            detalle="salida",
            responsable=responsable,
        )
        guardar_gestor(chat_id, gestor)
        await query.edit_message_text(
            texto_comp,
            parse_mode="HTML",
            reply_markup=teclado_post_accion(),
        )
        return


def main():
    if not TELEGRAM_TOKEN:
        raise ValueError("Falta TELEGRAM_BOT_TOKEN en el archivo .env")

    app = Application.builder().token(TELEGRAM_TOKEN).build()

    app.add_handler(CommandHandler("start", cmd_start))
    app.add_handler(CommandHandler("menu", cmd_start))
    app.add_handler(CommandHandler("chatid", cmd_chatid))
    app.add_handler(CommandHandler("obra", cmd_obra))
    app.add_handler(CommandHandler("resumen", cmd_resumen))
    app.add_handler(CommandHandler("incidencias", cmd_incidencias))
    app.add_handler(CommandHandler("exportar", cmd_exportar))
    app.add_handler(CommandHandler("comprobante", cmd_comprobante))
    app.add_handler(CommandHandler("cerrar", cmd_cerrar))
    app.add_handler(CommandHandler("reiniciar", cmd_reiniciar))

    app.add_handler(MessageHandler(filters.Document.ALL, manejar_documento))
    app.add_handler(MessageHandler(filters.VOICE | filters.AUDIO, manejar_voz))
    app.add_handler(MessageHandler(filters.TEXT & ~filters.COMMAND, manejar_texto))
    app.add_handler(CallbackQueryHandler(manejar_botones))

    logger.info("Bot de tareo vinculado a la app Android iniciado y escuchando...")
    app.run_polling(drop_pending_updates=True)


if __name__ == "__main__":
    main()
