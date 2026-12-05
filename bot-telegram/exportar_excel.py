from __future__ import annotations

import os
from io import BytesIO
from typing import Dict, List, Optional, Tuple

from openpyxl import Workbook
from openpyxl.styles import Alignment, Border, Font, PatternFill, Side
from openpyxl.utils import get_column_letter

from estado_tareo import GestorTareo

COLUMNAS_TAREO = [
    "Obra",
    "Cuadrilla",
    "Fecha de servicio",
    "Revisión",
    "Estado del cierre",
    "Código",
    "Trabajador",
    "Ingreso (hora de Lima)",
    "Salida (hora de Lima)",
    "Descanso (min)",
    "Tardanza (min)",
    "Neto observado (min)",
    "Ordinarias (min)",
    "Extra observadas (min)",
    "Extra pendientes (min)",
    "Extra aprobadas (min)",
    "Ajuste EPP aprobado (min)",
    "Acumulado semanal observado (min)",
    "Origen ingreso",
    "Origen salida",
    "Captura ingreso",
    "Captura salida",
    "Estado",
    "Incidencias pendientes",
]

COLUMNAS_INCIDENCIAS = [
    "ID",
    "Trabajador",
    "Incidencia",
    "Estado",
    "Minutos propuestos",
    "Motivo",
    "Decisión",
    "Captura",
]

COLUMNAS_AUDITORIA = [
    "Fecha y hora de Lima",
    "Revisión",
    "Acción",
    "Personal",
    "Detalle",
    "Responsable",
]

FILL_HEADER = PatternFill(start_color="185A43", end_color="185A43", fill_type="solid")
FILL_ZEBRA = PatternFill(start_color="F6FAF8", end_color="F6FAF8", fill_type="solid")
FILL_WHITE = PatternFill(start_color="FFFFFF", end_color="FFFFFF", fill_type="solid")

FILL_AMBAR = PatternFill(start_color="FFF4D6", end_color="FFF4D6", fill_type="solid")
FONT_AMBAR = Font(name="Calibri", size=11, bold=True, color="8A5A00")

FILL_ROJO = PatternFill(start_color="FDE8E8", end_color="FDE8E8", fill_type="solid")
FONT_ROJO = Font(name="Calibri", size=11, bold=True, color="9B1C1C")

FILL_VERDE = PatternFill(start_color="DEF7EC", end_color="DEF7EC", fill_type="solid")
FONT_VERDE = Font(name="Calibri", size=11, bold=True, color="03543F")

FONT_HEADER = Font(name="Calibri", size=11, bold=True, color="FFFFFF")
FONT_DATA = Font(name="Calibri", size=11, color="1F2937")

BORDER_THIN = Border(
    left=Side(style="thin", color="D5E0DC"),
    right=Side(style="thin", color="D5E0DC"),
    top=Side(style="thin", color="D5E0DC"),
    bottom=Side(style="thin", color="D5E0DC"),
)

COLUMNAS_NUMERICAS = {
    "Revisión",
    "Descanso (min)",
    "Tardanza (min)",
    "Neto observado (min)",
    "Ordinarias (min)",
    "Extra observadas (min)",
    "Extra pendientes (min)",
    "Extra aprobadas (min)",
    "Ajuste EPP aprobado (min)",
    "Acumulado semanal observado (min)",
    "Minutos propuestos",
}

COLUMNAS_CENTRADAS = {
    "Cuadrilla",
    "Fecha de servicio",
    "Revisión",
    "Estado del cierre",
    "Código",
    "ID",
    "Origen ingreso",
    "Origen salida",
    "Captura ingreso",
    "Captura salida",
    "Captura",
    "Incidencias pendientes",
    "Ingreso (hora de Lima)",
    "Salida (hora de Lima)",
    "Fecha y hora de Lima",
}

COLUMNAS_WRAP = {"Motivo", "Personal", "Detalle", "Decisión"}

ANCHOS_MINIMOS = {
    "Obra": 12,
    "Cuadrilla": 11,
    "Fecha de servicio": 17,
    "Revisión": 11,
    "Estado del cierre": 17,
    "Código": 10,
    "Trabajador": 18,
    "Ingreso (hora de Lima)": 22,
    "Salida (hora de Lima)": 22,
    "Descanso (min)": 15,
    "Tardanza (min)": 15,
    "Neto observado (min)": 20,
    "Ordinarias (min)": 16,
    "Extra observadas (min)": 21,
    "Extra pendientes (min)": 20,
    "Extra aprobadas (min)": 20,
    "Ajuste EPP aprobado (min)": 24,
    "Acumulado semanal observado (min)": 31,
    "Origen ingreso": 15,
    "Origen salida": 14,
    "Captura ingreso": 16,
    "Captura salida": 15,
    "Estado": 19,
    "Incidencias pendientes": 22,
    "ID": 11,
    "Incidencia": 20,
    "Minutos propuestos": 19,
    "Motivo": 58,
    "Decisión": 26,
    "Captura": 12,
    "Fecha y hora de Lima": 21,
    "Acción": 24,
    "Personal": 52,
    "Detalle": 36,
    "Responsable": 20,
}

ANCHOS_MAXIMOS = {
    "Motivo": 68,
    "Personal": 60,
    "Detalle": 50,
}


def _estilo_estado(valor: str) -> Optional[Tuple[PatternFill, Font]]:
    v = (valor or "").strip().lower()
    if v in ("pendiente", "epp por revisar", "extra por aprobar", "alta pendiente", "incidencia pendiente"):
        return FILL_AMBAR, FONT_AMBAR
    if v in ("tardanza", "salida anticipada", "rechazada", "incompleto"):
        return FILL_ROJO, FONT_ROJO
    if v in ("conforme", "aprobada", "extra aprobada", "cerrado"):
        return FILL_VERDE, FONT_VERDE
    return None


def _escribir_hoja(ws, columnas: List[str], filas: List[Dict[str, object]]) -> None:
    ws.views.sheetView[0].showGridLines = True

    ws.row_dimensions[1].height = 25
    for col_idx, col_name in enumerate(columnas, start=1):
        cell = ws.cell(row=1, column=col_idx, value=col_name)
        cell.fill = FILL_HEADER
        cell.font = FONT_HEADER
        cell.border = BORDER_THIN
        cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=False)

    for row_idx, fila in enumerate(filas, start=2):
        zebra_fill = FILL_ZEBRA if row_idx % 2 == 1 else FILL_WHITE
        max_lineas = 1

        for col_idx, col_name in enumerate(columnas, start=1):
            valor = fila.get(col_name, "")
            cell = ws.cell(row=row_idx, column=col_idx, value=valor)
            cell.font = FONT_DATA
            cell.fill = zebra_fill
            cell.border = BORDER_THIN

            if col_name in COLUMNAS_NUMERICAS:
                cell.alignment = Alignment(horizontal="right", vertical="center")
                cell.number_format = "0" if col_name == "Revisión" else "#,##0"
            elif col_name in COLUMNAS_CENTRADAS:
                cell.alignment = Alignment(horizontal="center", vertical="center")
            elif col_name in COLUMNAS_WRAP:
                cell.alignment = Alignment(horizontal="left", vertical="center", wrap_text=True)
                texto = str(valor or "")
                ancho_ref = ANCHOS_MINIMOS.get(col_name, 40)
                if texto:
                    lineas_est = max(1, (len(texto) // max(1, ancho_ref - 4)) + 1)
                    max_lineas = max(max_lineas, lineas_est)
            else:
                cell.alignment = Alignment(horizontal="left", vertical="center")

            if col_name == "Estado":
                estilo = _estilo_estado(str(valor or ""))
                if estilo:
                    cell.fill, cell.font = estilo
                    cell.alignment = Alignment(horizontal="center", vertical="center")

        ws.row_dimensions[row_idx].height = max(20, 16 * max_lineas + 4)

    ultima_col = get_column_letter(len(columnas))
    ultima_fila = max(1, len(filas) + 1)
    ws.auto_filter.ref = f"A1:{ultima_col}{ultima_fila}"
    ws.freeze_panes = "A2"

    for col_idx, col_name in enumerate(columnas, start=1):
        letra = get_column_letter(col_idx)
        max_len = len(col_name) + 5
        for fila in filas:
            val_str = str(fila.get(col_name, "") or "")
            max_len = max(max_len, len(val_str) + 3)

        ancho = max(ANCHOS_MINIMOS.get(col_name, 12), max_len)
        if col_name in ANCHOS_MAXIMOS:
            ancho = min(ancho, ANCHOS_MAXIMOS[col_name])
        else:
            ancho = min(ancho, 42)
        ws.column_dimensions[letra].width = ancho


def generar_excel_tareo(
    gestor: GestorTareo,
    carpeta_salida: Optional[str] = None,
    responsable: Optional[str] = None,
    registrar_auditoria: bool = True,
) -> Tuple[str, str, BytesIO]:
    """
    Genera el archivo Excel de tareo con 3 hojas (Tareo, Incidencias, Auditoría).
    Retorna (nombre_archivo, ruta_guardada, buffer_bytes).
    """
    nombre_archivo = gestor.nombre_archivo_excel()

    if registrar_auditoria:
        gestor.registrar_auditoria(
            accion="Exportación de tareo",
            personal=f"Cuadrilla {gestor.cuadrilla}",
            detalle=nombre_archivo,
            responsable=responsable,
        )

    wb = Workbook()

    ws_tareo = wb.active
    ws_tareo.title = "Tareo"
    _escribir_hoja(ws_tareo, COLUMNAS_TAREO, gestor.filas_tareo())

    ws_inc = wb.create_sheet(title="Incidencias")
    _escribir_hoja(ws_inc, COLUMNAS_INCIDENCIAS, gestor.filas_incidencias())

    ws_aud = wb.create_sheet(title="Auditoría")
    _escribir_hoja(ws_aud, COLUMNAS_AUDITORIA, gestor.filas_auditoria())

    base_dir = carpeta_salida or os.path.join(os.path.dirname(os.path.abspath(__file__)), "exports")
    os.makedirs(base_dir, exist_ok=True)
    ruta_archivo = os.path.join(base_dir, nombre_archivo)
    wb.save(ruta_archivo)

    buffer = BytesIO()
    wb.save(buffer)
    buffer.seek(0)
    buffer.name = nombre_archivo

    return nombre_archivo, ruta_archivo, buffer
