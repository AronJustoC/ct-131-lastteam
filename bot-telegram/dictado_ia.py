import json
import os
from typing import Dict, List, Optional

from dotenv import load_dotenv
from google import genai
from google.genai import types

load_dotenv()
client = genai.Client(api_key=os.getenv("GEMINI_API_KEY"))
GEMINI_MODEL = os.getenv("GEMINI_MODEL", "gemini-3.5-flash-lite")

PROMPT_SISTEMA = """
Eres un asistente de tareo en obra en Perú (hora de Lima). Extraes jornadas, horarios de ingreso y salida, descansos, tardanzas, horas extra, incidencias de EPP y altas provisionales a partir del dictado de voz o texto del residente de obra.

Reglas obligatorias:
1. Nómina autorizada:
   - Empareja cada nombre dictado con su nombre completo exacto de la nómina autorizada (ej. si dice "Ana" -> "Ana Torres", si dice "Cesar" -> "César Flores").
   - Si menciona un trabajador que NO está en la nómina:
     * Si el residente indica que es personal nuevo, apoyo, reemplazo o alta provisional (ej. "Ingresó Pedro Salas como apoyo nuevo", "Alta provisional para Daniel"), regístralo en `altas_provisionales` (NO en `registros`) y agrega una nota breve en `alertas_ambiguedad`.
     * Si solo lo menciona sin indicar que es un ingreso nuevo o el nombre es ambiguo, regístralo en `alertas_ambiguedad` y NO lo incluyas en `registros`.
2. Turnos diurnos/nocturnos, grupales y excepciones:
   - Respeta siempre el turno programado de referencia (puede ser Diurna 07:30 a 17:00 o Nocturna B 23:00 a 07:00).
   - Si el dictado indica horarios, duración de turno, descanso o salida para un grupo (ej. "Carla y César salieron a las 19:00", "Todos tuvieron 60 min de refrigerio menos Luis que tuvo 30"), aplica el dato a cada trabajador autorizado correspondiente y sobrescribe las excepciones individuales.
   - Convierte siempre las horas a formato 24 horas `HH:MM` (ej. "7 y media de la mañana" -> "07:30", "5 de la tarde" -> "17:00", "11 de la noche" -> "23:00").
3. Manejo de datos no mencionados (`null`):
   - Si para un trabajador NO se menciona un campo (`hora_ingreso`, `hora_salida`, `horas_turno`, `descanso_min`, `tardanza_min`, `horas_extra`), devuelve `null` en ese campo. NO inventes ni rellenes con 0 lo que no se dijo.
   - Si se menciona explícitamente "sin tardanza" o "0 horas extra", entonces sí usa `0`.
4. Incidencias (EPP, chaleco, casco, horas extra, etc.):
   - Si el dictado menciona falta de EPP (ej. "Ana llegó sin chaleco", "Marco sin casco", "descuento de 15 min por chaleco"), agrega un objeto en `incidencias` con:
     * `trabajador`: nombre completo de la nómina
     * `incidencia`: nombre corto (ej. "Chaleco faltante", "Casco faltante", "EPP faltante")
     * `minutos_propuestos`: entero indicado por el residente, o `15` por defecto si es falta de EPP sin minutos explícitos
     * `motivo`: descripción clara en una oración (ej. "Chaleco faltante en la revisión de ingreso. Ajuste propuesto de 15 min.")
   - No dupliques en `incidencias` las horas extra que ya se derivan automáticamente de `hora_salida` o `horas_extra`, salvo que el residente dé un motivo específico de horas extra.
5. Alertas:
   - No generes falsas alertas por campos no relevantes. Alerta únicamente por nombres fuera de nómina, ambigüedades reales o instrucciones contradictorias.
6. Devuelve EXCLUSIVAMENTE JSON válido con esta estructura exacta:
{
  "transcripcion": "texto exacto interpretado",
  "descanso_general_min": null,
  "registros": [
    {
      "trabajador": "Nombre Completo",
      "hora_ingreso": null,
      "hora_salida": null,
      "horas_turno": null,
      "descanso_min": null,
      "tardanza_min": null,
      "horas_extra": null,
      "origen": "grupal | general | excepcion",
      "requiere_confirmacion": false
    }
  ],
  "incidencias": [
    {
      "trabajador": "Nombre Completo",
      "incidencia": "Chaleco faltante",
      "minutos_propuestos": 15,
      "motivo": "Chaleco faltante en la revisión de ingreso. Ajuste propuesto de 15 min."
    }
  ],
  "altas_provisionales": [
    {
      "trabajador": "Nombre Completo",
      "hora_ingreso": null,
      "hora_salida": null,
      "descanso_min": null,
      "motivo": "Identidad pendiente de acreditación por administración."
    }
  ],
  "alertas_ambiguedad": []
}
"""


def _normalizar_resultado(data: Dict[str, object]) -> Dict[str, object]:
    return {
        "transcripcion": str(data.get("transcripcion") or "").strip(),
        "descanso_general_min": data.get("descanso_general_min"),
        "registros": list(data.get("registros") or []),
        "incidencias": list(data.get("incidencias") or []),
        "altas_provisionales": list(data.get("altas_provisionales") or []),
        "alertas_ambiguedad": list(data.get("alertas_ambiguedad") or []),
    }


def traducir_dictado(
    texto: Optional[str] = None,
    audio_bytes: Optional[bytes] = None,
    mime_type: str = "audio/ogg",
    nomina: Optional[List[str]] = None,
    turno_referencia: str = "07:30 a 17:00 (Diurna, hora de Lima)",
) -> Dict[str, object]:
    nomina_activa = nomina if nomina is not None else []
    nomina_txt = ", ".join(nomina_activa) if nomina_activa else "(Sin trabajadores cargados aún; trata nuevos ingresos como altas_provisionales)"

    contenidos = [
        PROMPT_SISTEMA,
        f"Turno programado de referencia: {turno_referencia}",
        f"Nómina autorizada del turno: {nomina_txt}",
    ]

    if audio_bytes:
        contenidos.append(types.Part.from_bytes(data=audio_bytes, mime_type=mime_type))
        contenidos.append("Transcribe el audio y genera el JSON estructurado.")
    elif texto:
        contenidos.append(f"Dictado del residente: {texto}")
    else:
        raise ValueError("Debes enviar texto o audio_bytes.")

    respuesta = client.models.generate_content(
        model=GEMINI_MODEL,
        contents=contenidos,
        config=types.GenerateContentConfig(
            response_mime_type="application/json",
            temperature=0.1,
        ),
    )
    datos = json.loads(respuesta.text)
    return _normalizar_resultado(datos)


if __name__ == "__main__":
    ejemplo = (
        "Luis llegó 12 minutos tarde con 45 minutos de refrigerio. "
        "Carla salió a las 19:00 con 2 horas extra. "
        "Ana vino sin chaleco, proponer ajuste de 15 minutos."
    )
    resultado = traducir_dictado(
        texto=ejemplo,
        nomina=["Ana Torres", "Luis Medina", "Carla Vega"],
        turno_referencia="07:30 a 17:00 (Diurna, hora de Lima)",
    )
    print(json.dumps(resultado, indent=2, ensure_ascii=False))
