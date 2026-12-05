<p align="center"><img src="https://raw.githubusercontent.com/AECODE-ConstruThon/correo-assets/main/encabezado-construthon.jpg" alt="ConstruThon: un edificio dibujado con letras y símbolos de código" width="100%"></p>

# Tareo en obra

> **ConstruThon 2026** · Control de asistencia para obras de construcción.
> Registra ingreso y salida del personal, marca estados de tareo y calcula horas decimales para planillas.

Aplicación Android **offline-first** para residentes de obra, supervisores y jefes de cuadrilla que necesitan llevar el tareo diario del personal sin depender de cuadernos ni planillas manuales, integrada con un **Bot de Telegram + IA (Gemini)** para dictado por voz/texto, gestión de incidencias y exportación a Excel de 3 hojas.


![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84) ![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF) ![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-4285F4) ![Telegram Bot](https://img.shields.io/badge/Telegram%20Bot-Python%20%2B%20FastAPI-26A5E4) ![Gemini IA](https://img.shields.io/badge/IA-Gemini%203.5%20Flash%20Lite-8E75B2)

## 1. Problema e impacto

### 🔎 Cómo se investigó

| Paso | Método |
|---|---|
| 1 | Observar el tareo en papel / planilla |
| 2 | Listar los pasos del cierre de jornada |
| 3 | Ubicar dónde se pierden minutos |
| 4 | Convertir cada pérdida en una regla de la app |

> Fuente de los hallazgos: **supuesto a validar**. No hay entrevistas ni mediciones de campo en el repo.

| Hallazgo | Fuente |
|---|---|
| El tareo se anota en cuaderno y se pasa a planilla después | Supuesto a validar |
| Minutos de tardanza y refrigerio se calculan a mano | Supuesto a validar |
| Horas en formato 7:48 generan error al pasar a decimal (7.80) | Regla de negocio del código (`Calculo.kt`) |
| Sin evidencia de quién ingresó | Supuesto a validar |

### ⏱️ Antes vs después

```mermaid
flowchart LR
  subgraph Antes
    A1[Anotar en papel] --> A2[Pasar a planilla de noche] --> A3[Calcular horas a mano] --> A4[Corregir errores]
  end
  subgraph Despues
    D1[Identificar] --> D2[Capturar foto] --> D3[Horas automáticas] --> D4[Cierre y exportar]
  end
```

### 📱 Por qué app móvil

| Criterio | 📱 Móvil | 💻 Web | 📄 Papel |
|---|---|---|---|
| Control en obra, sin computadora | Sí | No | Sí |
| Registro en el momento | Sí | Parcial | Sí |
| Cámara como evidencia | Sí | Parcial | No |
| Poca conectividad | Sí (datos locales) | No | Sí |
| Cálculo automático de horas | Sí | Sí | No |

## 2. Cómo probar la solución

```mermaid
flowchart LR
  I[Inicio] --> P[Personal] --> G[Ingreso: identificar y capturar] --> S[Salida] --> C[Cierre]
```

1. Instalar la app (flavor `demoDebug` o `standardDebug`).
2. **Personal**: registrar un trabajador ficticio.
3. **Ingreso**: buscarlo, identificarlo y capturar la foto. Si la foto no tiene coincidencia, tocar el recuadro de la persona en la foto y asignarle el trabajador: esa cara queda guardada como rostro frontal para las siguientes veces.
4. **Salida**: marcar la salida.
5. **Cierre**: revisar horas decimales y confirmar.

| Dato | Valor |
|---|---|
| Acceso | Sin usuario ni clave |
| Datos | Ficticios, locales |
| Requisitos | JDK 17, SDK `compileSdk 37`, Android 8.0+ |

```bash
./gradlew --no-daemon testDebugUnitTest assembleDebug
./gradlew installDemoDebug      # demo
./gradlew installStandardDebug  # estándar
```

### 🤖 Probar el Bot de Telegram + IA y la sincronización bidireccional

1. Copia `.env.example` como `bot-telegram/.env` y completa tus credenciales locales (`TELEGRAM_BOT_TOKEN`, `GEMINI_API_KEY`, `TELEGRAM_CHAT_ID`; **nunca subas `.env`**).
2. Instala dependencias y levanta **Bot + API de sincronización** con un solo comando:
   ```bash
   cd bot-telegram
   python -m venv venv
   venv\Scripts\activate
   pip install -r requirements.txt
   python iniciar_todo.py
   ```
3. **Conectar con la app Android:**
   - **Automático (App ↔ Bot):** pega la URL de la API (ej. `http://10.0.2.2:8000` en emulador o tu URL pública de Render usando `bot-telegram/render.yaml`) en el campo **URL del Bot IA** de la pantalla **Cierre**. Cada marca guardada se sincroniza en segundo plano y también puedes pulsar **Sincronizar ahora con Bot IA** o **Ver ediciones del Bot**.
   - **Sin servidor (vía CSV):** desde **Cierre → Exportar CSV**, comparte `cierre-YYYY-MM-DD.csv` directo al chat del bot en Telegram (o prueba con `bot-telegram/ejemplo_cierre_app.csv`).
4. En Telegram usa `/chatid`, `/resumen`, dicta ajustes por **voz o texto** (confirmando con botones inline), aprueba incidencias con `/incidencias` y descarga el Excel de 3 hojas (*Tareo*, *Incidencias*, *Auditoría*) con `/exportar`.

## 3. Modelos de IA y flujos

La solución combina **cálculo 100% determinista y offline en la app Android** (sin alucinaciones ni alteración de la hora real) con un **asistente de IA generativa en Telegram** para dictado en lenguaje natural, clasificación de incidencias y consolidación del cierre.

| Herramienta o modelo | Para qué se usa | Dónde corre |
|---|---|---|
| **Gemini (`gemini-3.5-flash-lite`)** vía `google-genai` | Transcribe notas de voz y texto del residente de obra a JSON estructurado: horarios, descansos, tardanzas, horas extra, faltas de EPP y altas provisionales, emparejando contra la nómina real sincronizada | Parte de la solución (`bot-telegram/dictado_ia.py`) |
| **Android `SpeechRecognizer`** | Dictado de voz local en el dispositivo para excepciones (el texto siempre se revisa antes de aplicar) | En el dispositivo Android |

### Flujos de automatización y reglas deterministas

| Flujo | Regla / comportamiento | Código |
|---|---|---|
| Cálculo de horas | Minutos a decimal: 7 h 48 min = 7.80 | `Calculo.kt` |
| Tolerancia | ±5 min | `Jornada.toleranciaMin` |
| Refrigerio | 12:00 a 13:00 no computable (jornada diurna) | `Jornada.DIURNA` |
| Validación de jornada | Total semanal debe ser 48 h | `ValidacionJornada.kt` |
| Excepciones locales | Texto interpretado por reglas | `InterpreteExcepciones.kt` |
| Exportación móvil | Cierre a CSV / XLSX desde la app | `ExportadorCierre*.kt` |
| Auto-sincronización App ↔ Bot | Observa cambios en Room y envía `POST /api/tareo/sync` en segundo plano (con fallback offline) | `TareoApp.kt`, `SyncClient.kt`, `api_sync.py` |
| Fusión inteligente y Excel 3 hojas | Fusiona datos de la app sin sobrescribir ediciones de Telegram, genera alertas de EPP/extras/provisionales y exporta Excel (*Tareo*, *Incidencias*, *Auditoría*) | `estado_tareo.py`, `exportar_excel.py`, `telegram_bot.py` |

| Componente opcional | Estado |
|---|---|
| Dictado por voz (excepciones) | Usa el `SpeechRecognizer` de Android del dispositivo; el texto siempre se revisa antes de interpretar |
| Servicio local whisper | Solo aparece en `docs/plan-final.md` como plan. **No está integrado en el código** |

| Modelo de rostro (embedding) | MobileFaceNet TFLite (`app/src/main/assets/mobilefacenet.tflite`, 5 MB, entrada 112x112 RGB, salida 128 floats). Pesos de [sirius-ai/MobileFaceNet_TF](https://github.com/sirius-ai/MobileFaceNet_TF) (`MobileFaceNet_9925_9680.pb`) convertidos a TFLite. Detección con ML Kit Face Detection; coincidencia por similitud coseno. Todo en el dispositivo (`ReconocedorRostroMl.kt`) |

El supervisor confirma, corrige o anula cada registro.
- **Cómo se verifica el resultado (art. 2.3):** antes de aplicar cualquier cambio, el bot muestra la transcripción exacta y cada dato interpretado; cada registro mantiene trazabilidad por código (`TR-XXXX`), evidencia (`EV-ID` / `DIC-XXX`) y queda anotado en la hoja **Auditoría**.
- **Quién decide al final:** la IA nunca modifica ni aprueba registros por su cuenta. El supervisor o residente confirma/descarta cada dictado y aprueba/rechaza cada incidencia (horas extra, EPP o alta provisional) con botones explícitos.

## 4. Arquitectura

```mermaid
flowchart TD
  app["app: navegación, pantallas, ViewModels, SyncClient"] --> ui["core-ui: tema y componentes"]
  app --> data["core-data: Room, repositorios"]
  app --> dom["core-domain: reglas y cálculo"]
  data --> dom
  app -. "HTTP JSON / CSV" .-> api["bot-telegram/api_sync.py: FastAPI"]
  api <--> estado[("estado_tareo.py + JSON por chat")]
  bot["bot-telegram/telegram_bot.py"] <--> estado
  bot --> ia["dictado_ia.py: Gemini 3.5 Flash Lite"]
  bot --> xlsx["exportar_excel.py: Excel 3 hojas"]
```

```mermaid
flowchart LR
  UI[Compose] --> VM[ViewModel Hilt] --> Repo[Repositorio] --> DB[(Room)]
  VM --> Dom[Reglas de dominio]
  DB -. "Auto-sync" .-> API[FastAPI] <--> TG[Bot Telegram + Gemini]
```

| Tecnología | Versión |
|---|---|
| Kotlin | 2.2.10 |
| Android Gradle Plugin | 9.4.1 |
| Compose BOM / Material3 | 2026.09.00 |
| Room | 2.8.5 |
| Hilt | 2.59 |
| KSP | 2.3.12 |
| CameraX | 1.4.2 |
| minSdk / targetSdk / compileSdk | 26 / 36 / 37 |
| Python (Bot + API puente) | 3.9+ |
| Google GenAI SDK (`gemini-3.5-flash-lite`) | >= 1.47.0 |
| `python-telegram-bot` / FastAPI / Uvicorn | >= 22.5 / >= 0.115 / >= 0.32 |

## 5. Componentes reutilizados y licencias

| Componente | Versión | Licencia |
|---|---|---|
| Jetpack Compose + Material3 (BOM) | 2026.09.00 | Apache-2.0 |
| Navigation Compose | 2.10.2 | Apache-2.0 |
| Room | 2.8.5 | Apache-2.0 |
| Hilt / Hilt Navigation Compose | 2.59 / 1.3.0 | Apache-2.0 |
| CameraX | 1.4.2 | Apache-2.0 |
| AndroidX Core-ktx / Activity / Lifecycle | 1.18.0 / 1.13.0 / 2.11.0 | Apache-2.0 |
| KSP | 2.3.12 | Apache-2.0 |
| Kotlin / Coroutines | 2.2.10 / 1.11.0 | Apache-2.0 |
| Android Gradle Plugin | 9.4.1 | Apache-2.0 |
| ML Kit Face Detection | 16.1.7 | Términos de ML Kit (SDK de Google; detección en el dispositivo) |
| TensorFlow Lite | 2.16.1 | Apache-2.0 |
| MobileFaceNet (sirius-ai/MobileFaceNet_TF) | MobileFaceNet_9925_9680 | Apache-2.0 (`app/src/main/assets/licencias/`) |
| JUnit 4 | 4.13.2 | EPL-1.0 |
| `google-genai` (Gemini API SDK) | >= 1.47.0 | Apache-2.0 |
| `python-telegram-bot` | >= 22.5 | LGPL-3.0 |
| FastAPI | >= 0.115.0 | MIT |
| Uvicorn | >= 0.32.0 | BSD-3-Clause |
| `openpyxl` | >= 3.1.5 | MIT |
| `python-dotenv` | >= 1.2.1 | BSD-3-Clause |
| `requests` | >= 2.32.5 | Apache-2.0 |

Sin claves, tokens ni datos personales en el repositorio (`.env` fuera de Git; solo nombres de variables en `.env.example`). Datos de prueba ficticios.

## 6. Equipo

Equipo ConstruThon 2026. No se publican nombres ni datos personales.

## 7. Demo

▶️ [Diseño completo en Claude Design](https://claude.ai/artifact/MQGdWt9DiLSFT2zED7bXrD#page-dcb81aee8d83) · [Demo HTML](https://claude.ai/artifact/PNWfj91rrtnkX2YPjWxNq2) · [copia local](docs/demo/index.html)

Pantallas del diseño (16, fuente: canvas de Claude Design):

| | | | |
|---|---|---|---|
| ![Registro personal](docs/img/diseno/01-registro-personal.png) | ![Información laboral](docs/img/diseno/02-informacion-laboral.png) | ![Captura de ingreso](docs/img/diseno/03-captura-ingreso.png) | ![Identificación con sugerencia](docs/img/diseno/04-confirmar-identidad.png) |
| **Registro personal** | **Información laboral** | **Captura de ingreso** | **Identificación con sugerencia** |
| ![Registro provisional](docs/img/diseno/05-registro-provisional.png) | ![Verificación EPP](docs/img/diseno/06-verificacion-epp.png) | ![Captura de salida](docs/img/diseno/07-captura-salida.png) | ![Dictado de excepciones](docs/img/diseno/08-dictado-turno.png) |
| **Registro provisional** | **Verificación EPP** | **Captura de salida** | **Dictado de excepciones** |
| ![Cierre de jornada](docs/img/diseno/09-cierre-jornada.png) | ![Comprobante](docs/img/diseno/10-comprobante-whatsapp.png) | ![Reporte de disconformidad](docs/img/diseno/11-reporte-disconformidad.png) | ![Panel de alertas](docs/img/diseno/12-panel-alertas.png) |
| **Cierre de jornada** | **Comprobante** | **Reporte de disconformidad** | **Panel de alertas** |
| ![Configuración de jornada](docs/img/diseno/13-configuracion-jornada.png) | ![Consolidado semanal](docs/img/diseno/14-consolidado-semanal.png) | ![Resumen del turno](docs/img/diseno/15-resumen-turno.png) | ![Revisión de incidencia](docs/img/diseno/16-revision-incidencia.png) |
| **Configuración de jornada** | **Consolidado semanal** | **Resumen del turno** | **Revisión de incidencia** |

Logo de la marca:

![Logo Tareo en obra](docs/img/diseno/17-logo.png)
