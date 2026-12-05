from __future__ import annotations

import csv
import io
import json
import os
import unicodedata
from dataclasses import asdict, dataclass
from datetime import datetime, timedelta, timezone
from typing import Dict, List, Optional, Tuple

LIMA_TZ = timezone(timedelta(hours=-5))
FORMATO_DT = "%Y-%m-%d %H:%M"
FORMATO_FECHA = "%Y-%m-%d"

# Jornadas alineadas con :core-domain (Calculo.kt) de la app Android "Tareo en obra"
JORNADAS_PREDEFINIDAS: Dict[str, Dict[str, object]] = {
    "Diurna": {
        "hora_inicio": "07:30",
        "duracion_bruto_min": 570,  # 07:30 a 17:00
        "descanso_estandar_min": 60,  # refrigerio 12:00 a 13:00
        "tolerancia_min": 5,
        "etiqueta_turno": "07:30 a 17:00 (Diurna, hora de Lima)",
    },
    "Nocturna B": {
        "hora_inicio": "23:00",
        "duracion_bruto_min": 480,  # 23:00 a 07:00
        "descanso_estandar_min": 45,
        "tolerancia_min": 5,
        "etiqueta_turno": "23:00 a 07:00 (Nocturna B, hora de Lima)",
    },
}


def ahora_lima() -> datetime:
    return datetime.now(LIMA_TZ)


def ahora_lima_str() -> str:
    return ahora_lima().strftime(FORMATO_DT)


def hoy_lima_str() -> str:
    return ahora_lima().strftime(FORMATO_FECHA)


def normalizar_texto(texto: str) -> str:
    texto = (texto or "").strip().lower()
    texto = unicodedata.normalize("NFD", texto)
    return "".join(c for c in texto if unicodedata.category(c) != "Mn")


def resolver_nombre_jornada(valor: Optional[str]) -> str:
    norm = normalizar_texto(valor or "")
    if "noct" in norm or norm in ("n", "b", "nocturna_b"):
        return "Nocturna B"
    return "Diurna"


def parsear_dt(valor: Optional[str]) -> Optional[datetime]:
    """Acepta 'YYYY-MM-DD HH:MM' o ISO-8601 de Android ('YYYY-MM-DDTHH:MM:SS[.sss]')."""
    if not valor:
        return None
    texto = str(valor).strip()
    if not texto:
        return None
    texto = texto.replace("T", " ")
    if texto.endswith("Z"):
        texto = texto[:-1]
    if len(texto) >= 16:
        try:
            return datetime.strptime(texto[:16], FORMATO_DT)
        except ValueError:
            pass
    for fmt in ("%Y-%m-%d %H:%M:%S", "%Y-%m-%d %H:%M", "%d/%m/%Y %H:%M"):
        try:
            return datetime.strptime(texto[:19], fmt)
        except ValueError:
            continue
    return None


def formatear_minutos_hm(minutos: int) -> str:
    minutos = max(0, int(minutos))
    horas, mins = divmod(minutos, 60)
    if horas and mins:
        return f"{horas}h {mins:02d}m"
    if horas:
        return f"{horas}h"
    return f"{mins}m"


@dataclass
class TrabajadorTareo:
    codigo: str
    nombre: str
    ingreso: Optional[str] = None  # YYYY-MM-DD HH:MM (Lima)
    salida: Optional[str] = None   # YYYY-MM-DD HH:MM (Lima)
    descanso_min: int = 60
    acumulado_previo_min: int = 0
    origen_ingreso: str = "App Android"
    origen_salida: str = "App Android"
    captura_ingreso: str = ""
    captura_salida: str = ""
    es_alta_provisional: bool = False
    especialidad: str = ""
    rango: str = ""


@dataclass
class Incidencia:
    id: str
    trabajador: str
    incidencia: str
    estado: str = "Pendiente"  # Pendiente | Aprobada | Rechazada
    minutos_propuestos: int = 0
    motivo: str = ""
    decision: str = ""
    captura: str = ""


@dataclass
class EventoAuditoria:
    fecha_hora_lima: str
    revision: int
    accion: str
    personal: str
    detalle: str
    responsable: str = "Residente de obra"


class GestorTareo:
    """Gestiona el parte diario de tareo, incidencias, auditoría e importación desde la app Android."""

    def __init__(
        self,
        obra: str = "Tai Loy",
        cuadrilla: str = "A",
        fecha_servicio: str = "2026-12-05",
        jornada_nombre: str = "Nocturna B",
        hora_inicio_turno: Optional[str] = None,
        duracion_turno_bruto_min: Optional[int] = None,
        descanso_estandar_min: Optional[int] = None,
        tolerancia_min: int = 5,
        responsable_defecto: str = "Residente de obra",
        cargar_demo_inicial: bool = True,
    ) -> None:
        cfg = JORNADAS_PREDEFINIDAS.get(jornada_nombre, JORNADAS_PREDEFINIDAS["Diurna"])
        self.obra = obra
        self.cuadrilla = cuadrilla
        self.fecha_servicio = fecha_servicio
        self.jornada_nombre = jornada_nombre if jornada_nombre in JORNADAS_PREDEFINIDAS else "Diurna"
        self.hora_inicio_turno = hora_inicio_turno or str(cfg["hora_inicio"])
        self.duracion_turno_bruto_min = int(
            duracion_turno_bruto_min if duracion_turno_bruto_min is not None else cfg["duracion_bruto_min"]
        )
        self.descanso_estandar_min = int(
            descanso_estandar_min if descanso_estandar_min is not None else cfg["descanso_estandar_min"]
        )
        self.tolerancia_min = int(tolerancia_min)
        self.responsable_defecto = responsable_defecto
        self.origen_datos: str = "Demo"

        self.revision: int = 1
        self.estado_cierre: str = "Abierto"
        self.trabajadores: List[TrabajadorTareo] = []
        self.incidencias: List[Incidencia] = []
        self.auditoria: List[EventoAuditoria] = []
        self._contador_dictados: int = 0

        if cargar_demo_inicial:
            self.cargar_demo()

    @property
    def inicio_turno_dt(self) -> datetime:
        return datetime.strptime(f"{self.fecha_servicio} {self.hora_inicio_turno}", FORMATO_DT)

    @property
    def fin_turno_dt(self) -> datetime:
        return self.inicio_turno_dt + timedelta(minutes=self.duracion_turno_bruto_min)

    @property
    def turno_referencia_str(self) -> str:
        ini = self.inicio_turno_dt.strftime("%H:%M")
        fin = self.fin_turno_dt.strftime("%H:%M")
        return f"{ini} a {fin} ({self.jornada_nombre}, hora de Lima)"

    def _aplicar_jornada(self, jornada_nombre: str) -> None:
        nombre = resolver_nombre_jornada(jornada_nombre)
        cfg = JORNADAS_PREDEFINIDAS[nombre]
        self.jornada_nombre = nombre
        self.hora_inicio_turno = str(cfg["hora_inicio"])
        self.duracion_turno_bruto_min = int(cfg["duracion_bruto_min"])
        self.descanso_estandar_min = int(cfg["descanso_estandar_min"])
        self.tolerancia_min = int(cfg["tolerancia_min"])

    def configurar_proyecto(
        self,
        obra: str,
        jornada_nombre: str = "Diurna",
        cuadrilla: str = "General",
        fecha_servicio: Optional[str] = None,
        responsable: Optional[str] = None,
        limpiar_nomina: bool = False,
    ) -> None:
        """Cambia la obra y jornada activas sin depender de la demo."""
        self.obra = (obra or "").strip() or "Obra sin nombre"
        self.cuadrilla = (cuadrilla or "").strip() or "General"
        self.fecha_servicio = (fecha_servicio or "").strip() or hoy_lima_str()
        self._aplicar_jornada(jornada_nombre)
        self.origen_datos = "Manual"
        self.revision = 1
        self.estado_cierre = "Abierto"
        if limpiar_nomina:
            self.trabajadores = []
            self.incidencias = []
            self.auditoria = []
            self._contador_dictados = 0
        self.registrar_auditoria(
            accion="Proyecto configurado",
            personal=f"Obra {self.obra}",
            detalle=f"Jornada {self.jornada_nombre} ({self.turno_referencia_str})",
            responsable=responsable,
        )

    def cargar_demo(self) -> None:
        """Precarga los datos de demostración de Tai Loy - Cuadrilla A."""
        self.obra = "Tai Loy"
        self.cuadrilla = "A"
        self.fecha_servicio = "2026-12-05"
        self._aplicar_jornada("Nocturna B")
        self.origen_datos = "Demo"
        self.revision = 1
        self.estado_cierre = "Abierto"
        self._contador_dictados = 0

        self.trabajadores = [
            TrabajadorTareo(
                codigo="T-001",
                nombre="Ana Torres",
                ingreso="2026-12-05 23:00",
                salida="2026-12-06 07:00",
                descanso_min=45,
                acumulado_previo_min=0,
                origen_ingreso="Foto",
                origen_salida="Foto",
                captura_ingreso="CAP-001",
                captura_salida="CAP-004",
            ),
            TrabajadorTareo(
                codigo="T-002",
                nombre="Luis Medina",
                ingreso="2026-12-05 23:12",
                salida="2026-12-06 07:00",
                descanso_min=20,
                acumulado_previo_min=2300,
                origen_ingreso="Foto",
                origen_salida="Foto",
                captura_ingreso="CAP-002",
                captura_salida="CAP-004",
            ),
            TrabajadorTareo(
                codigo="T-003",
                nombre="Carla Vega",
                ingreso="2026-12-05 23:00",
                salida="2026-12-06 09:00",
                descanso_min=45,
                acumulado_previo_min=0,
                origen_ingreso="Foto",
                origen_salida="Foto",
                captura_ingreso="CAP-001",
                captura_salida="CAP-005",
            ),
            TrabajadorTareo(
                codigo="T-004",
                nombre="César Flores",
                ingreso="2026-12-05 23:00",
                salida="2026-12-06 09:00",
                descanso_min=45,
                acumulado_previo_min=0,
                origen_ingreso="Foto",
                origen_salida="Foto",
                captura_ingreso="CAP-001",
                captura_salida="CAP-005",
            ),
            TrabajadorTareo(
                codigo="T-005",
                nombre="Marco Rojas",
                ingreso="2026-12-05 23:00",
                salida="2026-12-06 05:30",
                descanso_min=45,
                acumulado_previo_min=0,
                origen_ingreso="Foto",
                origen_salida="Foto",
                captura_ingreso="CAP-001",
                captura_salida="CAP-003",
            ),
            TrabajadorTareo(
                codigo="T-006",
                nombre="Rosa Quispe",
                ingreso="2026-12-05 23:00",
                salida="2026-12-06 07:00",
                descanso_min=45,
                acumulado_previo_min=0,
                origen_ingreso="Foto",
                origen_salida="Foto",
                captura_ingreso="CAP-001",
                captura_salida="CAP-004",
                es_alta_provisional=True,
            ),
        ]

        self.incidencias = [
            Incidencia(
                id="INC-001",
                trabajador="Ana Torres",
                incidencia="Chaleco faltante",
                estado="Pendiente",
                minutos_propuestos=15,
                motivo="Chaleco faltante en la revisión de ingreso. Ajuste propuesto de 15 min.",
                decision="",
                captura="CAP-001",
            ),
            Incidencia(
                id="INC-002",
                trabajador="Carla Vega",
                incidencia="Horas extra",
                estado="Pendiente",
                minutos_propuestos=120,
                motivo="Salida posterior al cierre del turno.",
                decision="",
                captura="CAP-005",
            ),
            Incidencia(
                id="INC-003",
                trabajador="César Flores",
                incidencia="Horas extra",
                estado="Pendiente",
                minutos_propuestos=120,
                motivo="Salida posterior al cierre del turno.",
                decision="",
                captura="CAP-005",
            ),
            Incidencia(
                id="INC-004",
                trabajador="Rosa Quispe",
                incidencia="Alta provisional",
                estado="Pendiente",
                minutos_propuestos=0,
                motivo="Identidad pendiente de acreditación por administración.",
                decision="",
                captura="CAP-001",
            ),
        ]

        self.auditoria = [
            EventoAuditoria(
                fecha_hora_lima="2026-12-05 23:00",
                revision=1,
                accion="Captura de ingreso",
                personal="Ana Torres, Carla Vega, César Flores, Marco Rojas, Rosa Quispe",
                detalle="CAP-001",
                responsable=self.responsable_defecto,
            ),
            EventoAuditoria(
                fecha_hora_lima="2026-12-05 23:12",
                revision=1,
                accion="Captura de ingreso",
                personal="Luis Medina",
                detalle="CAP-002",
                responsable=self.responsable_defecto,
            ),
            EventoAuditoria(
                fecha_hora_lima="2026-12-06 05:30",
                revision=1,
                accion="Captura de salida",
                personal="Marco Rojas",
                detalle="CAP-003",
                responsable=self.responsable_defecto,
            ),
            EventoAuditoria(
                fecha_hora_lima="2026-12-06 07:00",
                revision=1,
                accion="Captura de salida",
                personal="Ana Torres, Luis Medina, Rosa Quispe",
                detalle="CAP-004",
                responsable=self.responsable_defecto,
            ),
            EventoAuditoria(
                fecha_hora_lima="2026-12-06 09:00",
                revision=1,
                accion="Captura de salida",
                personal="Carla Vega, César Flores",
                detalle="CAP-005",
                responsable=self.responsable_defecto,
            ),
            EventoAuditoria(
                fecha_hora_lima="2026-12-05 10:53",
                revision=1,
                accion="Comprobante simulado",
                personal="Ana Torres",
                detalle="ingreso",
                responsable=self.responsable_defecto,
            ),
        ]

    # --- Importación desde la app Android "Tareo en obra" (CSV y JSON) ---
    @staticmethod
    def _extraer_fecha_desde_nombre(nombre_archivo: str) -> Optional[str]:
        import re
        m = re.search(r"(\d{4}-\d{2}-\d{2})", nombre_archivo or "")
        return m.group(1) if m else None

    def cargar_desde_csv(
        self,
        contenido_csv: str,
        nombre_archivo: str = "cierre.csv",
        responsable: Optional[str] = None,
    ) -> Dict[str, object]:
        """
        Carga un archivo CSV exportado desde CierreScreen.kt de la app Android.
        Columnas base esperadas:
            codigo,apellidos,nombres,obra,ingreso_real,salida_real,horas_ordinarias,tardanza_min,estado
        Columnas opcionales soportadas:
            jornada,cuadrilla,evidencia_ingreso,evidencia_salida,descanso_min,especialidad,rango
        """
        texto = (contenido_csv or "").lstrip("\ufeff").strip()
        if not texto:
            raise ValueError("El archivo CSV está vacío.")

        lector = csv.DictReader(io.StringIO(texto))
        if not lector.fieldnames:
            raise ValueError("El archivo CSV no tiene encabezados válidos.")

        filas_raw: List[Dict[str, str]] = []
        for row in lector:
            normalizada = {
                normalizar_texto(k): (v or "").strip()
                for k, v in row.items()
                if k is not None
            }
            if any(normalizada.values()):
                filas_raw.append(normalizada)

        if not filas_raw:
            raise ValueError("El archivo CSV no contiene registros de trabajadores.")

        primera = filas_raw[0]
        obra_detectada = primera.get("obra") or "Obra importada"
        cuadrilla_detectada = primera.get("cuadrilla") or "General"

        fecha_detectada = self._extraer_fecha_desde_nombre(nombre_archivo)
        primer_ingreso_dt = None
        for r in filas_raw:
            dt = parsear_dt(r.get("ingreso_real") or r.get("ingreso"))
            if dt:
                primer_ingreso_dt = dt
                if not fecha_detectada:
                    fecha_detectada = dt.strftime(FORMATO_FECHA)
                break
        if not fecha_detectada:
            fecha_detectada = hoy_lima_str()

        jornada_col = primera.get("jornada") or primera.get("turno")
        if jornada_col:
            jornada_detectada = resolver_nombre_jornada(jornada_col)
        elif primer_ingreso_dt and (primer_ingreso_dt.hour >= 18 or primer_ingreso_dt.hour < 4):
            jornada_detectada = "Nocturna B"
        else:
            jornada_detectada = "Diurna"

        self.obra = obra_detectada
        self.cuadrilla = cuadrilla_detectada
        self.fecha_servicio = fecha_detectada
        self._aplicar_jornada(jornada_detectada)
        self.origen_datos = "App Android"
        self.revision = 1
        self.estado_cierre = "Abierto"
        self._contador_dictados = 0
        self.trabajadores = []
        self.incidencias = []
        self.auditoria = []

        turnos_abiertos = 0
        provisionales = 0
        extras_detectadas = 0

        for idx, r in enumerate(filas_raw, start=1):
            codigo = r.get("codigo") or f"TR-{idx:04d}"
            nombres = r.get("nombres") or ""
            apellidos = r.get("apellidos") or ""
            trabajador_col = r.get("trabajador") or ""
            if nombres or apellidos:
                nombre_completo = f"{nombres} {apellidos}".strip()
            else:
                nombre_completo = trabajador_col or f"Trabajador {idx}"

            ingreso_dt = parsear_dt(r.get("ingreso_real") or r.get("ingreso"))
            salida_dt = parsear_dt(r.get("salida_real") or r.get("salida"))

            estado_raw = normalizar_texto(r.get("estado") or "")
            es_provisional = "provisional" in estado_raw

            descanso_raw = r.get("descanso_min") or r.get("descanso")
            if descanso_raw and descanso_raw.isdigit():
                descanso_min = int(descanso_raw)
            else:
                descanso_min = self.descanso_estandar_min if salida_dt else 0

            ev_ing = r.get("evidencia_ingreso") or r.get("captura_ingreso") or "APP-ING"
            ev_sal = (r.get("evidencia_salida") or r.get("captura_salida") or "APP-SAL") if salida_dt else ""

            t = TrabajadorTareo(
                codigo=codigo,
                nombre=nombre_completo,
                ingreso=ingreso_dt.strftime(FORMATO_DT) if ingreso_dt else None,
                salida=salida_dt.strftime(FORMATO_DT) if salida_dt else None,
                descanso_min=descanso_min,
                acumulado_previo_min=0,
                origen_ingreso="App Android (Foto)",
                origen_salida="App Android (Foto)" if salida_dt else "Pendiente",
                captura_ingreso=ev_ing,
                captura_salida=ev_sal,
                es_alta_provisional=es_provisional,
                especialidad=r.get("especialidad") or "",
                rango=r.get("rango") or "",
            )
            self.trabajadores.append(t)

            if not salida_dt:
                turnos_abiertos += 1

            if es_provisional:
                provisionales += 1
                self.incidencias.append(
                    Incidencia(
                        id=self.siguiente_id_incidencia(),
                        trabajador=t.nombre,
                        incidencia="Alta provisional",
                        estado="Pendiente",
                        minutos_propuestos=0,
                        motivo="Trabajador registrado como provisional en la app (falta completar información laboral).",
                        decision="",
                        captura=ev_ing,
                    )
                )

            if salida_dt and salida_dt > self.fin_turno_dt:
                extra_min = int((salida_dt - self.fin_turno_dt).total_seconds() // 60)
                if extra_min > self.tolerancia_min:
                    extras_detectadas += 1
                    self.incidencias.append(
                        Incidencia(
                            id=self.siguiente_id_incidencia(),
                            trabajador=t.nombre,
                            incidencia="Horas extra",
                            estado="Pendiente",
                            minutos_propuestos=extra_min,
                            motivo="Salida posterior al fin programado de jornada (importado desde app).",
                            decision="",
                            captura=ev_sal or "APP-SAL",
                        )
                    )

        self.registrar_auditoria(
            accion="Importación desde App Android",
            personal=f"{len(self.trabajadores)} trabajadores",
            detalle=f"{nombre_archivo} | {self.obra} | Jornada {self.jornada_nombre}",
            responsable=responsable,
        )

        return {
            "obra": self.obra,
            "fecha": self.fecha_servicio,
            "jornada": self.jornada_nombre,
            "turno": self.turno_referencia_str,
            "total_trabajadores": len(self.trabajadores),
            "turnos_abiertos": turnos_abiertos,
            "provisionales": provisionales,
            "extras_detectadas": extras_detectadas,
            "incidencias_creadas": len(self.incidencias),
        }

    def cargar_desde_json(
        self,
        contenido_json: str,
        nombre_archivo: str = "tareo.json",
        responsable: Optional[str] = None,
    ) -> Dict[str, object]:
        """Carga una exportación JSON desde la app Android o un endpoint futuro."""
        data = json.loads(contenido_json)
        registros = data.get("registros") or data.get("filas") or (data if isinstance(data, list) else [])
        if not registros:
            raise ValueError("El archivo JSON no contiene registros de tareo.")

        buffer = io.StringIO()
        campos = [
            "codigo", "apellidos", "nombres", "trabajador", "obra", "cuadrilla",
            "jornada", "ingreso_real", "salida_real", "descanso_min", "estado",
            "evidencia_ingreso", "evidencia_salida", "especialidad", "rango",
        ]
        writer = csv.DictWriter(buffer, fieldnames=campos)
        writer.writeheader()
        obra_global = data.get("obra", "") if isinstance(data, dict) else ""
        cuadrilla_global = data.get("cuadrilla", "") if isinstance(data, dict) else ""
        jornada_global = data.get("jornada", "") if isinstance(data, dict) else ""

        for r in registros:
            writer.writerow({
                "codigo": r.get("codigo", ""),
                "apellidos": r.get("apellidos", ""),
                "nombres": r.get("nombres", ""),
                "trabajador": r.get("trabajador", ""),
                "obra": r.get("obra", obra_global),
                "cuadrilla": r.get("cuadrilla", cuadrilla_global),
                "jornada": r.get("jornada", jornada_global),
                "ingreso_real": r.get("ingreso_real") or r.get("ingreso", ""),
                "salida_real": r.get("salida_real") or r.get("salida", ""),
                "descanso_min": r.get("descanso_min", ""),
                "estado": r.get("estado", "completo"),
                "evidencia_ingreso": r.get("evidencia_ingreso", ""),
                "evidencia_salida": r.get("evidencia_salida", ""),
                "especialidad": r.get("especialidad", ""),
                "rango": r.get("rango", ""),
            })

        return self.cargar_desde_csv(buffer.getvalue(), nombre_archivo=nombre_archivo, responsable=responsable)

    def sincronizar_desde_app(
        self,
        registros: List[Dict[str, object]],
        obra: Optional[str] = None,
        cuadrilla: Optional[str] = None,
        fecha_servicio: Optional[str] = None,
        jornada_nombre: Optional[str] = None,
        responsable: Optional[str] = None,
    ) -> Dict[str, object]:
        """
        Sincroniza (fusiona) los datos enviados por la app Android con el estado actual del bot.
        - Si el bot todavía estaba en modo Demo u otra obra/fecha distinta, reemplaza la demo.
        - Si ya estaba en la misma obra y fecha, conserva las ediciones e incidencias hechas en Telegram
          y actualiza/agrega los trabajadores y marcas de ingreso/salida nuevos desde la app.
        """
        if not registros:
            raise ValueError("No se recibieron registros para sincronizar.")

        primero = registros[0]
        obra_nueva = (obra or str(primero.get("obra") or "")).strip() or self.obra or "Obra sincronizada"
        cuadrilla_nueva = (cuadrilla or str(primero.get("cuadrilla") or "")).strip() or "General"

        fecha_nueva = (fecha_servicio or "").strip()
        primer_ingreso_dt = None
        for r in registros:
            dt = parsear_dt(str(r.get("ingreso_real") or r.get("ingreso") or ""))
            if dt:
                primer_ingreso_dt = dt
                if not fecha_nueva:
                    fecha_nueva = dt.strftime(FORMATO_FECHA)
                break
        if not fecha_nueva:
            fecha_nueva = hoy_lima_str()

        jornada_raw = jornada_nombre or str(primero.get("jornada") or primero.get("turno") or "")
        if jornada_raw:
            jornada_nueva = resolver_nombre_jornada(jornada_raw)
        elif primer_ingreso_dt and (primer_ingreso_dt.hour >= 18 or primer_ingreso_dt.hour < 4):
            jornada_nueva = "Nocturna B"
        else:
            jornada_nueva = "Diurna"

        misma_sesion = (
            self.origen_datos != "Demo"
            and normalizar_texto(self.obra) == normalizar_texto(obra_nueva)
            and self.fecha_servicio == fecha_nueva
        )

        if not misma_sesion:
            self.obra = obra_nueva
            self.cuadrilla = cuadrilla_nueva
            self.fecha_servicio = fecha_nueva
            self._aplicar_jornada(jornada_nueva)
            self.revision = 1
            self.estado_cierre = "Abierto"
            self._contador_dictados = 0
            self.trabajadores = []
            self.incidencias = []
            self.auditoria = []
        else:
            if jornada_raw:
                self._aplicar_jornada(jornada_nueva)

        self.origen_datos = "App Android (Sync)"
        nuevos = 0
        actualizados = 0

        for idx, r in enumerate(registros, start=1):
            codigo = str(r.get("codigo") or "").strip() or self.siguiente_codigo_trabajador()
            nombres = str(r.get("nombres") or "").strip()
            apellidos = str(r.get("apellidos") or "").strip()
            trabajador_txt = str(r.get("trabajador") or "").strip()
            nombre_completo = f"{nombres} {apellidos}".strip() if (nombres or apellidos) else (trabajador_txt or f"Trabajador {idx}")

            ingreso_dt = parsear_dt(str(r.get("ingreso_real") or r.get("ingreso") or ""))
            salida_dt = parsear_dt(str(r.get("salida_real") or r.get("salida") or ""))
            estado_raw = normalizar_texto(str(r.get("estado") or ""))
            es_provisional = "provisional" in estado_raw

            ev_ing = str(r.get("evidencia_ingreso") or r.get("captura_ingreso") or "APP-SYNC")
            ev_sal = str(r.get("evidencia_salida") or r.get("captura_salida") or ("APP-SYNC" if salida_dt else ""))
            especialidad = str(r.get("especialidad") or "").strip()
            rango = str(r.get("rango") or "").strip()

            existente = self.buscar_trabajador(codigo) or self.buscar_trabajador(nombre_completo)
            if existente:
                existente.nombre = nombre_completo
                if especialidad:
                    existente.especialidad = especialidad
                if rango:
                    existente.rango = rango
                if ingreso_dt and not existente.origen_ingreso.startswith("Dictado"):
                    existente.ingreso = ingreso_dt.strftime(FORMATO_DT)
                    existente.origen_ingreso = "App Android (Sync)"
                    existente.captura_ingreso = ev_ing
                if salida_dt and not existente.origen_salida.startswith("Dictado"):
                    existente.salida = salida_dt.strftime(FORMATO_DT)
                    existente.origen_salida = "App Android (Sync)"
                    existente.captura_salida = ev_sal or "APP-SYNC"
                    if existente.descanso_min == 0:
                        existente.descanso_min = self.descanso_estandar_min
                existente.es_alta_provisional = es_provisional
                actualizados += 1
                t_ref = existente
            else:
                descanso_val = r.get("descanso_min")
                descanso_min = int(descanso_val) if str(descanso_val or "").isdigit() else (self.descanso_estandar_min if salida_dt else 0)
                t_ref = TrabajadorTareo(
                    codigo=codigo,
                    nombre=nombre_completo,
                    ingreso=ingreso_dt.strftime(FORMATO_DT) if ingreso_dt else None,
                    salida=salida_dt.strftime(FORMATO_DT) if salida_dt else None,
                    descanso_min=descanso_min,
                    acumulado_previo_min=0,
                    origen_ingreso="App Android (Sync)",
                    origen_salida="App Android (Sync)" if salida_dt else "Pendiente",
                    captura_ingreso=ev_ing,
                    captura_salida=ev_sal,
                    es_alta_provisional=es_provisional,
                    especialidad=especialidad,
                    rango=rango,
                )
                self.trabajadores.append(t_ref)
                nuevos += 1

            if es_provisional:
                self.crear_incidencia(
                    trabajador=t_ref.nombre,
                    tipo="Alta provisional",
                    minutos_propuestos=0,
                    motivo="Trabajador registrado como provisional en la app Android.",
                    captura=ev_ing,
                    responsable=responsable,
                )

            salida_final = parsear_dt(t_ref.salida)
            if salida_final and salida_final > self.fin_turno_dt:
                extra_min = int((salida_final - self.fin_turno_dt).total_seconds() // 60)
                if extra_min > self.tolerancia_min:
                    self._upsert_incidencia_extra(
                        nombre_trabajador=t_ref.nombre,
                        minutos=extra_min,
                        motivo="Salida posterior al cierre del turno (sincronizado desde app).",
                        captura=t_ref.captura_salida or "APP-SYNC",
                    )

        self.registrar_auditoria(
            accion="Sincronización automática App",
            personal=f"{len(self.trabajadores)} trabajadores ({nuevos} nuevos, {actualizados} act.)",
            detalle=f"{self.obra} | {self.fecha_servicio} | {self.jornada_nombre}",
            responsable=responsable or "App Android",
        )

        return {
            "obra": self.obra,
            "fecha": self.fecha_servicio,
            "jornada": self.jornada_nombre,
            "turno": self.turno_referencia_str,
            "misma_sesion": misma_sesion,
            "nuevos": nuevos,
            "actualizados": actualizados,
            "total_trabajadores": len(self.trabajadores),
            "kpis": self.resumen_kpis(),
        }

    # --- Persistencia en disco (para no perder la obra cargada al reiniciar el bot) ---
    def a_dict(self) -> Dict[str, object]:
        return {
            "obra": self.obra,
            "cuadrilla": self.cuadrilla,
            "fecha_servicio": self.fecha_servicio,
            "jornada_nombre": self.jornada_nombre,
            "hora_inicio_turno": self.hora_inicio_turno,
            "duracion_turno_bruto_min": self.duracion_turno_bruto_min,
            "descanso_estandar_min": self.descanso_estandar_min,
            "tolerancia_min": self.tolerancia_min,
            "responsable_defecto": self.responsable_defecto,
            "origen_datos": self.origen_datos,
            "revision": self.revision,
            "estado_cierre": self.estado_cierre,
            "_contador_dictados": self._contador_dictados,
            "trabajadores": [asdict(t) for t in self.trabajadores],
            "incidencias": [asdict(i) for i in self.incidencias],
            "auditoria": [asdict(a) for a in self.auditoria],
        }

    def guardar_en_archivo(self, ruta: str) -> None:
        os.makedirs(os.path.dirname(ruta), exist_ok=True)
        with open(ruta, "w", encoding="utf-8") as f:
            json.dump(self.a_dict(), f, ensure_ascii=False, indent=2)

    @classmethod
    def cargar_desde_archivo(cls, ruta: str) -> Optional["GestorTareo"]:
        if not os.path.exists(ruta):
            return None
        try:
            with open(ruta, "r", encoding="utf-8") as f:
                data = json.load(f)
            g = cls(
                obra=data.get("obra", "Obra"),
                cuadrilla=data.get("cuadrilla", "General"),
                fecha_servicio=data.get("fecha_servicio", hoy_lima_str()),
                jornada_nombre=data.get("jornada_nombre", "Diurna"),
                hora_inicio_turno=data.get("hora_inicio_turno"),
                duracion_turno_bruto_min=data.get("duracion_turno_bruto_min"),
                descanso_estandar_min=data.get("descanso_estandar_min"),
                tolerancia_min=int(data.get("tolerancia_min", 5)),
                responsable_defecto=data.get("responsable_defecto", "Residente de obra"),
                cargar_demo_inicial=False,
            )
            g.origen_datos = data.get("origen_datos", "Demo")
            g.revision = int(data.get("revision", 1))
            g.estado_cierre = data.get("estado_cierre", "Abierto")
            g._contador_dictados = int(data.get("_contador_dictados", 0))
            g.trabajadores = [TrabajadorTareo(**t) for t in data.get("trabajadores", [])]
            g.incidencias = [Incidencia(**i) for i in data.get("incidencias", [])]
            g.auditoria = [EventoAuditoria(**a) for a in data.get("auditoria", [])]
            return g
        except Exception:
            return None

    # --- Helpers de búsqueda y secuencia ---
    def nomina_nombres(self) -> List[str]:
        return [t.nombre for t in self.trabajadores]

    def buscar_trabajador(self, nombre_buscado: str) -> Optional[TrabajadorTareo]:
        objetivo = normalizar_texto(nombre_buscado)
        if not objetivo:
            return None

        for t in self.trabajadores:
            if normalizar_texto(t.codigo) == objetivo or normalizar_texto(t.nombre) == objetivo:
                return t

        coincidencias = []
        for t in self.trabajadores:
            partes = normalizar_texto(t.nombre).split()
            if objetivo in partes or normalizar_texto(t.nombre).startswith(objetivo):
                coincidencias.append(t)

        if len(coincidencias) == 1:
            return coincidencias[0]
        return None

    def siguiente_codigo_trabajador(self) -> str:
        usa_tr = any(t.codigo.startswith("TR-") for t in self.trabajadores) or self.origen_datos == "App Android"
        prefijo = "TR-" if usa_tr else "T-"
        ancho = 4 if usa_tr else 3
        max_num = 0
        for t in self.trabajadores:
            if "-" in t.codigo:
                try:
                    max_num = max(max_num, int(t.codigo.split("-")[1]))
                except ValueError:
                    pass
        return f"{prefijo}{max_num + 1:0{ancho}d}"

    def siguiente_id_incidencia(self) -> str:
        max_num = 0
        for inc in self.incidencias:
            if inc.id.startswith("INC-"):
                try:
                    max_num = max(max_num, int(inc.id.split("-")[1]))
                except ValueError:
                    pass
        return f"INC-{max_num + 1:03d}"

    def siguiente_id_dictado(self) -> str:
        self._contador_dictados += 1
        return f"DIC-{self._contador_dictados:03d}"

    def nombre_archivo_excel(self) -> str:
        obra_limpia = "".join(c if c.isalnum() or c in ("-", "_") else "-" for c in self.obra.strip())
        obra_limpia = obra_limpia.strip("-") or "Obra"
        return f"Tareo_{obra_limpia}_{self.fecha_servicio}_R{self.revision}.xlsx"

    def registrar_auditoria(
        self,
        accion: str,
        personal: str,
        detalle: str,
        responsable: Optional[str] = None,
        fecha_hora_lima: Optional[str] = None,
    ) -> EventoAuditoria:
        evento = EventoAuditoria(
            fecha_hora_lima=fecha_hora_lima or ahora_lima_str(),
            revision=self.revision,
            accion=accion,
            personal=personal,
            detalle=detalle,
            responsable=responsable or self.responsable_defecto,
        )
        self.auditoria.append(evento)
        return evento

    # --- Resolución de horarios relativos al turno ---
    def resolver_hora_en_turno(self, hhmm: str, es_salida: bool = False, ingreso_dt: Optional[datetime] = None) -> datetime:
        """Convierte 'HH:MM' a datetime en el contexto del turno nocturno/diurno."""
        hhmm = hhmm.strip()
        if len(hhmm) >= 16 and "-" in hhmm:
            dt = parsear_dt(hhmm)
            if dt:
                return dt

        partes = hhmm.split(":")
        hora = int(partes[0])
        minuto = int(partes[1]) if len(partes) > 1 else 0

        fecha_base = datetime.strptime(self.fecha_servicio, FORMATO_FECHA)
        candidato = fecha_base.replace(hour=hora, minute=minuto)

        if self.inicio_turno_dt.hour >= 18 and hora < 16:
            candidato += timedelta(days=1)

        if es_salida and ingreso_dt and candidato <= ingreso_dt:
            candidato += timedelta(days=1)

        return candidato

    # --- Cálculos por trabajador ---
    def _incidencias_de(self, nombre_trabajador: str) -> List[Incidencia]:
        objetivo = normalizar_texto(nombre_trabajador)
        return [i for i in self.incidencias if normalizar_texto(i.trabajador) == objetivo]

    @staticmethod
    def _es_incidencia_epp(tipo: str) -> bool:
        t = normalizar_texto(tipo)
        return any(k in t for k in ("epp", "chaleco", "casco", "botas", "guantes", "lentes", "arnes"))

    @staticmethod
    def _es_incidencia_extra(tipo: str) -> bool:
        t = normalizar_texto(tipo)
        return "extra" in t

    @staticmethod
    def _es_incidencia_alta(tipo: str) -> bool:
        t = normalizar_texto(tipo)
        palabras = t.split()
        return "alta" in palabras or "provisional" in palabras

    def calcular_fila_trabajador(self, t: TrabajadorTareo) -> Dict[str, object]:
        ingreso_dt = parsear_dt(t.ingreso)
        salida_dt = parsear_dt(t.salida)

        tardanza_min = 0
        if ingreso_dt and ingreso_dt > self.inicio_turno_dt + timedelta(minutes=self.tolerancia_min):
            tardanza_min = int((ingreso_dt - self.inicio_turno_dt).total_seconds() // 60)

        bruto_min = 0
        if ingreso_dt and salida_dt and salida_dt > ingreso_dt:
            bruto_min = int((salida_dt - ingreso_dt).total_seconds() // 60)

        descanso_min = max(0, int(t.descanso_min))
        neto_observado = max(0, bruto_min - descanso_min) if bruto_min > 0 else 0

        extra_observadas = 0
        if salida_dt and salida_dt > self.fin_turno_dt:
            extra_observadas = int((salida_dt - self.fin_turno_dt).total_seconds() // 60)
            extra_observadas = min(extra_observadas, neto_observado)

        ordinarias = max(0, neto_observado - extra_observadas)

        incs = self._incidencias_de(t.nombre)
        pendientes = [i for i in incs if normalizar_texto(i.estado) == "pendiente"]
        aprobadas = [i for i in incs if normalizar_texto(i.estado) == "aprobada"]

        extra_pendientes = sum(
            int(i.minutos_propuestos) for i in pendientes if self._es_incidencia_extra(i.incidencia)
        )
        extra_aprobadas = sum(
            int(i.minutos_propuestos) for i in aprobadas if self._es_incidencia_extra(i.incidencia)
        )
        ajuste_epp_aprobado = sum(
            int(i.minutos_propuestos) for i in aprobadas if self._es_incidencia_epp(i.incidencia)
        )

        if any(self._es_incidencia_alta(i.incidencia) for i in pendientes):
            estado = "Alta pendiente"
        elif any(self._es_incidencia_epp(i.incidencia) for i in pendientes):
            estado = "EPP por revisar"
        elif extra_pendientes > 0 or any(self._es_incidencia_extra(i.incidencia) for i in pendientes):
            estado = "Extra por aprobar"
        elif pendientes:
            estado = "Incidencia pendiente"
        elif not ingreso_dt or not salida_dt:
            estado = "Incompleto"
        elif salida_dt < self.fin_turno_dt - timedelta(minutes=self.tolerancia_min):
            estado = "Salida anticipada"
        elif tardanza_min > 0:
            estado = "Tardanza"
        elif extra_aprobadas > 0:
            estado = "Extra aprobada"
        else:
            estado = "Conforme"

        acumulado_semanal = int(t.acumulado_previo_min) + neto_observado
        ids_pendientes = ", ".join(i.id for i in pendientes)

        return {
            "Obra": self.obra,
            "Cuadrilla": self.cuadrilla,
            "Fecha de servicio": self.fecha_servicio,
            "Revisión": self.revision,
            "Estado del cierre": self.estado_cierre,
            "Código": t.codigo,
            "Trabajador": t.nombre,
            "Ingreso (hora de Lima)": t.ingreso or "",
            "Salida (hora de Lima)": t.salida or "",
            "Descanso (min)": descanso_min,
            "Tardanza (min)": tardanza_min,
            "Neto observado (min)": neto_observado,
            "Ordinarias (min)": ordinarias,
            "Extra observadas (min)": extra_observadas,
            "Extra pendientes (min)": extra_pendientes,
            "Extra aprobadas (min)": extra_aprobadas,
            "Ajuste EPP aprobado (min)": ajuste_epp_aprobado,
            "Acumulado semanal observado (min)": acumulado_semanal,
            "Origen ingreso": t.origen_ingreso,
            "Origen salida": t.origen_salida,
            "Captura ingreso": t.captura_ingreso,
            "Captura salida": t.captura_salida,
            "Estado": estado,
            "Incidencias pendientes": ids_pendientes,
        }

    def filas_tareo(self) -> List[Dict[str, object]]:
        return [self.calcular_fila_trabajador(t) for t in self.trabajadores]

    def filas_incidencias(self) -> List[Dict[str, object]]:
        return [
            {
                "ID": i.id,
                "Trabajador": i.trabajador,
                "Incidencia": i.incidencia,
                "Estado": i.estado,
                "Minutos propuestos": int(i.minutos_propuestos),
                "Motivo": i.motivo,
                "Decisión": i.decision,
                "Captura": i.captura,
            }
            for i in self.incidencias
        ]

    def filas_auditoria(self) -> List[Dict[str, object]]:
        return [
            {
                "Fecha y hora de Lima": e.fecha_hora_lima,
                "Revisión": e.revision,
                "Acción": e.accion,
                "Personal": e.personal,
                "Detalle": e.detalle,
                "Responsable": e.responsable,
            }
            for e in self.auditoria
        ]

    # --- Gestión de incidencias ---
    def _upsert_incidencia_extra(self, nombre_trabajador: str, minutos: int, motivo: str, captura: str) -> Optional[Incidencia]:
        incs = self._incidencias_de(nombre_trabajador)
        existente_pend = next(
            (i for i in incs if self._es_incidencia_extra(i.incidencia) and normalizar_texto(i.estado) == "pendiente"),
            None,
        )
        if minutos <= 0:
            if existente_pend:
                existente_pend.estado = "Rechazada"
                existente_pend.decision = f"Ajustada a 0 min ({ahora_lima_str()})"
            return None

        if existente_pend:
            existente_pend.minutos_propuestos = minutos
            if motivo:
                existente_pend.motivo = motivo
            if captura:
                existente_pend.captura = captura
            return existente_pend

        nueva = Incidencia(
            id=self.siguiente_id_incidencia(),
            trabajador=nombre_trabajador,
            incidencia="Horas extra",
            estado="Pendiente",
            minutos_propuestos=minutos,
            motivo=motivo or "Salida posterior al cierre del turno.",
            decision="",
            captura=captura,
        )
        self.incidencias.append(nueva)
        return nueva

    def crear_incidencia(
        self,
        trabajador: str,
        tipo: str,
        minutos_propuestos: int,
        motivo: str,
        captura: str = "",
        responsable: Optional[str] = None,
    ) -> Incidencia:
        for i in self._incidencias_de(trabajador):
            if (
                normalizar_texto(i.estado) == "pendiente"
                and normalizar_texto(i.incidencia) == normalizar_texto(tipo)
            ):
                i.minutos_propuestos = int(minutos_propuestos)
                if motivo:
                    i.motivo = motivo
                if captura:
                    i.captura = captura
                return i

        inc = Incidencia(
            id=self.siguiente_id_incidencia(),
            trabajador=trabajador,
            incidencia=tipo,
            estado="Pendiente",
            minutos_propuestos=int(minutos_propuestos),
            motivo=motivo,
            decision="",
            captura=captura,
        )
        self.incidencias.append(inc)
        self.registrar_auditoria(
            accion="Incidencia registrada",
            personal=trabajador,
            detalle=f"{inc.id}: {inc.incidencia} ({inc.minutos_propuestos} min)",
            responsable=responsable,
        )
        return inc

    def resolver_incidencia(
        self,
        incidencia_id: str,
        aprobar: bool,
        responsable: Optional[str] = None,
    ) -> Optional[Incidencia]:
        inc = next((i for i in self.incidencias if i.id.upper() == incidencia_id.upper()), None)
        if not inc:
            return None

        ahora_txt = ahora_lima_str()
        if aprobar:
            inc.estado = "Aprobada"
            inc.decision = f"Aprobada ({ahora_txt})"
            accion = "Incidencia aprobada"
        else:
            inc.estado = "Rechazada"
            inc.decision = f"Rechazada ({ahora_txt})"
            accion = "Incidencia rechazada"

        self.registrar_auditoria(
            accion=accion,
            personal=inc.trabajador,
            detalle=f"{inc.id} - {inc.incidencia} ({inc.minutos_propuestos} min)",
            responsable=responsable,
        )
        return inc

    def obtener_incidencias_pendientes(self) -> List[Incidencia]:
        return [i for i in self.incidencias if normalizar_texto(i.estado) == "pendiente"]

    # --- Aplicar dictado estructurado de IA ---
    def aplicar_dictado(
        self,
        resultado_ia: Dict[str, object],
        canal: str = "Dictado texto",
        responsable: Optional[str] = None,
    ) -> Dict[str, object]:
        if self.estado_cierre == "Cerrado":
            self.revision += 1
            self.estado_cierre = "Abierto"
            self.registrar_auditoria(
                accion="Reapertura de tareo",
                personal=f"Cuadrilla {self.cuadrilla}",
                detalle=f"Inicia revisión R{self.revision}",
                responsable=responsable,
            )

        id_dictado = self.siguiente_id_dictado()
        afectados: List[str] = []
        incidencias_creadas: List[str] = []
        altas_creadas: List[str] = []

        for alta in resultado_ia.get("altas_provisionales", []) or []:
            nombre_nuevo = (alta.get("trabajador") or "").strip()
            if not nombre_nuevo:
                continue

            trabajador = self.buscar_trabajador(nombre_nuevo)
            if not trabajador:
                ingreso_dt = self.inicio_turno_dt
                if alta.get("hora_ingreso"):
                    ingreso_dt = self.resolver_hora_en_turno(str(alta["hora_ingreso"]), es_salida=False)
                salida_dt = self.fin_turno_dt
                if alta.get("hora_salida"):
                    salida_dt = self.resolver_hora_en_turno(
                        str(alta["hora_salida"]), es_salida=True, ingreso_dt=ingreso_dt
                    )
                descanso = (
                    int(alta["descanso_min"])
                    if alta.get("descanso_min") is not None
                    else self.descanso_estandar_min
                )
                trabajador = TrabajadorTareo(
                    codigo=self.siguiente_codigo_trabajador(),
                    nombre=nombre_nuevo,
                    ingreso=ingreso_dt.strftime(FORMATO_DT),
                    salida=salida_dt.strftime(FORMATO_DT),
                    descanso_min=descanso,
                    acumulado_previo_min=0,
                    origen_ingreso=canal,
                    origen_salida=canal,
                    captura_ingreso=id_dictado,
                    captura_salida=id_dictado,
                    es_alta_provisional=True,
                )
                self.trabajadores.append(trabajador)
                altas_creadas.append(f"{trabajador.codigo} {trabajador.nombre}")
                afectados.append(trabajador.nombre)

                motivo_alta = (
                    (alta.get("motivo") or "").strip()
                    or "Identidad pendiente de acreditación por administración."
                )
                inc = self.crear_incidencia(
                    trabajador=trabajador.nombre,
                    tipo="Alta provisional",
                    minutos_propuestos=0,
                    motivo=motivo_alta,
                    captura=id_dictado,
                    responsable=responsable,
                )
                incidencias_creadas.append(f"{inc.id} ({trabajador.nombre} - Alta provisional)")

        for reg in resultado_ia.get("registros", []) or []:
            nombre = (reg.get("trabajador") or "").strip()
            trabajador = self.buscar_trabajador(nombre)
            if not trabajador:
                continue

            cambio = False
            ingreso_dt = parsear_dt(trabajador.ingreso) or self.inicio_turno_dt
            salida_dt = parsear_dt(trabajador.salida) or self.fin_turno_dt

            if reg.get("hora_ingreso"):
                ingreso_dt = self.resolver_hora_en_turno(str(reg["hora_ingreso"]), es_salida=False)
                trabajador.ingreso = ingreso_dt.strftime(FORMATO_DT)
                trabajador.origen_ingreso = canal
                trabajador.captura_ingreso = id_dictado
                cambio = True
            elif reg.get("tardanza_min") is not None:
                tardanza = max(0, int(reg["tardanza_min"]))
                ingreso_dt = self.inicio_turno_dt + timedelta(minutes=tardanza)
                trabajador.ingreso = ingreso_dt.strftime(FORMATO_DT)
                trabajador.origen_ingreso = canal
                trabajador.captura_ingreso = id_dictado
                cambio = True

            if reg.get("hora_salida"):
                salida_dt = self.resolver_hora_en_turno(
                    str(reg["hora_salida"]), es_salida=True, ingreso_dt=ingreso_dt
                )
                trabajador.salida = salida_dt.strftime(FORMATO_DT)
                trabajador.origen_salida = canal
                trabajador.captura_salida = id_dictado
                if trabajador.descanso_min == 0:
                    trabajador.descanso_min = self.descanso_estandar_min
                cambio = True
            elif reg.get("horas_turno") is not None:
                horas_turno = float(reg["horas_turno"])
                extra_h = float(reg.get("horas_extra") or 0)
                total_min = int(round((horas_turno + extra_h) * 60))
                salida_dt = ingreso_dt + timedelta(minutes=total_min)
                trabajador.salida = salida_dt.strftime(FORMATO_DT)
                trabajador.origen_salida = canal
                trabajador.captura_salida = id_dictado
                cambio = True
            elif reg.get("horas_extra") is not None:
                extra_h = float(reg["horas_extra"])
                extra_min = max(0, int(round(extra_h * 60)))
                salida_dt = self.fin_turno_dt + timedelta(minutes=extra_min)
                trabajador.salida = salida_dt.strftime(FORMATO_DT)
                trabajador.origen_salida = canal
                trabajador.captura_salida = id_dictado
                cambio = True

            if reg.get("descanso_min") is not None:
                trabajador.descanso_min = max(0, int(reg["descanso_min"]))
                cambio = True

            if cambio:
                if trabajador.nombre not in afectados:
                    afectados.append(trabajador.nombre)

                extra_obs = 0
                if trabajador.salida and salida_dt > self.fin_turno_dt:
                    extra_obs = int((salida_dt - self.fin_turno_dt).total_seconds() // 60)

                if extra_obs > 0:
                    inc_extra = self._upsert_incidencia_extra(
                        nombre_trabajador=trabajador.nombre,
                        minutos=extra_obs,
                        motivo="Salida posterior al cierre del turno.",
                        captura=id_dictado,
                    )
                    if inc_extra:
                        tag = f"{inc_extra.id} ({trabajador.nombre} - Horas extra {extra_obs} min)"
                        if tag not in incidencias_creadas:
                            incidencias_creadas.append(tag)
                elif reg.get("hora_salida") or reg.get("horas_turno") is not None or reg.get("horas_extra") is not None:
                    self._upsert_incidencia_extra(trabajador.nombre, 0, "", id_dictado)

        for inc_ia in resultado_ia.get("incidencias", []) or []:
            nombre = (inc_ia.get("trabajador") or "").strip()
            trabajador = self.buscar_trabajador(nombre)
            if not trabajador:
                continue

            tipo = (inc_ia.get("incidencia") or "Incidencia").strip()
            minutos = int(inc_ia.get("minutos_propuestos") or 0)
            if self._es_incidencia_epp(tipo) and minutos == 0:
                minutos = 15
            motivo = (inc_ia.get("motivo") or "").strip()
            if not motivo:
                if self._es_incidencia_epp(tipo):
                    motivo = f"{tipo} reportado en dictado. Ajuste propuesto de {minutos} min."
                else:
                    motivo = f"{tipo} reportado en dictado del residente."

            inc = self.crear_incidencia(
                trabajador=trabajador.nombre,
                tipo=tipo,
                minutos_propuestos=minutos,
                motivo=motivo,
                captura=id_dictado,
                responsable=responsable,
            )
            tag = f"{inc.id} ({trabajador.nombre} - {inc.incidencia})"
            if tag not in incidencias_creadas:
                incidencias_creadas.append(tag)
            if trabajador.nombre not in afectados:
                afectados.append(trabajador.nombre)

        personal_str = ", ".join(afectados) if afectados else f"Cuadrilla {self.cuadrilla}"
        transcripcion = (resultado_ia.get("transcripcion") or "").strip()
        detalle_aud = f"{id_dictado}: {transcripcion[:120]}" if transcripcion else id_dictado
        self.registrar_auditoria(
            accion=f"{canal} confirmado",
            personal=personal_str,
            detalle=detalle_aud,
            responsable=responsable,
        )

        return {
            "id_dictado": id_dictado,
            "afectados": afectados,
            "incidencias_creadas": incidencias_creadas,
            "altas_creadas": altas_creadas,
        }

    # --- Cierre / nueva revisión ---
    def alternar_cierre(self, responsable: Optional[str] = None) -> Tuple[str, int]:
        if self.estado_cierre == "Abierto":
            self.estado_cierre = "Cerrado"
            self.registrar_auditoria(
                accion="Cierre de tareo",
                personal=f"Cuadrilla {self.cuadrilla}",
                detalle=f"Revisión R{self.revision} cerrada",
                responsable=responsable,
            )
        else:
            self.revision += 1
            self.estado_cierre = "Abierto"
            self.registrar_auditoria(
                accion="Nueva revisión abierta",
                personal=f"Cuadrilla {self.cuadrilla}",
                detalle=f"Revisión R{self.revision} abierta",
                responsable=responsable,
            )
        return self.estado_cierre, self.revision

    # --- Resumen de KPIs ---
    def resumen_kpis(self) -> Dict[str, int]:
        filas = self.filas_tareo()
        pendientes = self.obtener_incidencias_pendientes()
        return {
            "total_trabajadores": len(filas),
            "neto_total_min": sum(int(f["Neto observado (min)"]) for f in filas),
            "ordinarias_total_min": sum(int(f["Ordinarias (min)"]) for f in filas),
            "extra_observadas_min": sum(int(f["Extra observadas (min)"]) for f in filas),
            "extra_pendientes_min": sum(int(f["Extra pendientes (min)"]) for f in filas),
            "extra_aprobadas_min": sum(int(f["Extra aprobadas (min)"]) for f in filas),
            "ajuste_epp_aprobado_min": sum(int(f["Ajuste EPP aprobado (min)"]) for f in filas),
            "incidencias_pendientes": len(pendientes),
            "incidencias_totales": len(self.incidencias),
            "eventos_auditoria": len(self.auditoria),
        }
