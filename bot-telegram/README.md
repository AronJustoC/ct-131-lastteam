# Bot de Telegram + IA — Tareo en obra

Módulo complementario de **Tareo en obra** (`ct-131-lastteam`) que conecta la app Android offline-first con **Telegram + Gemini** para:
- Recibir el archivo `cierre-YYYY-MM-DD.csv` (o `.json`) exportado desde la app Android y cargar automáticamente la obra real, turno (`Diurna` `07:30–17:00` o `Nocturna B` `23:00–07:00`), nómina, horarios reales e incidencias.
- Recibir **notas de voz o texto** del residente de obra para cerrar turnos abiertos, registrar descansos, tardanzas, horas extra, faltas de EPP o altas provisionales, siempre con **confirmación humana** antes de aplicar cambios.
- Aprobar o rechazar incidencias con botones inline, emitir comprobantes y exportar un **Excel consolidado de 3 hojas** (*Tareo*, *Incidencias*, *Auditoría*).

---

## Cómo ejecutarlo localmente

1. Entra a esta carpeta:
   ```bash
   cd bot-telegram
   ```
2. Crea un entorno virtual e instala las dependencias:
   ```bash
   python -m venv venv
   venv\Scripts\activate
   pip install -r requirements.txt
   ```
3. Crea un archivo `.env` dentro de `bot-telegram/` (copiando las variables de `../.env.example` y completando tus claves locales; **nunca subas `.env` a Git**):
   ```env
   TELEGRAM_BOT_TOKEN=tu_token_de_botfather
   GEMINI_API_KEY=tu_clave_de_google_ai_studio
   GEMINI_MODEL=gemini-3.5-flash-lite
   TELEGRAM_CHAT_ID=opcional
   ```
4. Inicia el bot:
   ```bash
   python telegram_bot.py
   ```

---

## Cómo vincular la App Android con este bot (Opción 1 — sin servidor extra)

Ya funciona **sin modificar una sola línea de Kotlin** en la app actual:

1. En la app Android **Tareo en obra**, entra a la pantalla de **Cierre** (`CierreScreen.kt`) y pulsa **Exportar CSV**.
2. En el menú de compartir de Android, elige **Telegram** y envíalo al chat de este bot.
3. El bot reemplaza la demo con tu obra real, detecta automáticamente si el turno es **Diurna** o **Nocturna B**, crea incidencias para trabajadores `provisional` o con horas extra y guarda el estado en `data/chat_<id>.json`.
4. Desde ese momento puedes dictar ajustes por **voz o texto** usando la nómina real de tu obra y descargar el Excel con `/exportar`.

> **Prueba rápida sin celular:** envía al bot el archivo de ejemplo `ejemplo_cierre_app.csv` incluido en esta carpeta (contiene únicamente datos ficticios de prueba).

---

## Mejora opcional para el equipo Android (si desean enriquecer el CSV)

El importador (`estado_tareo.py`) ya soporta automáticamente estas columnas opcionales si el equipo Android decide agregarlas a `CierreScreen.kt`:
- `jornada` (`Diurna` o `Nocturna B`)
- `evidencia_ingreso` y `evidencia_salida` (IDs de foto `EV-XXXXXXXX`)
- `especialidad` y `rango`
- `descanso_min`

---

## Comandos del bot
- `/start` o `/menu` — Menú principal y estado de la obra activa
- `/chatid` — Muestra el ID del chat actual para configurar `TELEGRAM_CHAT_ID` en `.env`
- `/obra Nombre | diurna` — Cambiar de proyecto y jornada manualmente (agrega `| vacio` para iniciar sin demo)
- `/resumen` — Ver el tareo actual de toda la cuadrilla
- `/incidencias` — Aprobar o rechazar incidencias pendientes
- `/comprobante` — Emitir comprobante individual de jornada
- `/exportar` — Generar y descargar el Excel de 3 hojas
- `/cerrar` — Cerrar revisión actual o abrir una nueva revisión (`R2`, `R3`...)
- `/reiniciar` — Volver a cargar los datos de demostración

---

## Sincronización automática bidireccional (App ↔ Bot en tiempo real)
Además de la importación por CSV, esta carpeta incluye `api_sync.py` (FastAPI) para sincronizar por HTTP:
- **App → Bot:** `POST /api/tareo/sync` (fusiona datos nuevos de la app sin borrar ediciones hechas por voz en Telegram y notifica al chat).
- **Bot → App:** `GET /api/tareo/estado` (devuelve el tareo actualizado con las ediciones e incidencias del bot).

Inicia el servidor puente en una segunda terminal:
```bash
python api_sync.py
```
Revisa `integracion-android/INSTRUCCIONES_ANDROID.md` y `integracion-android/SyncClient.kt` para conectar la app Android en 4 pasos sin agregar librerías a Gradle.
