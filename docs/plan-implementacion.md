# Plan de implementación · Tareo en obra (app Android Kotlin)

Issues: #2 a #15 en el Project https://github.com/users/AronJustoC/projects/4
Arquitectura: `docs/arquitectura/architecture-tareo-app.html`
Diseño: `docs/canvas/` (16 pantallas + Logo)

## 0. Estado del entorno (verificado)

| Pieza | Estado |
|---|---|
| Android SDK `/home/aron/Android/Sdk` | Existe: `platforms/android-37.0`, `build-tools/36.0.0`, `platform-tools` (adb) |
| `sdkmanager` / cmdline-tools | Falta |
| Emulador y system image | Faltan |
| AVD | No hay |
| JDK | OpenJDK 27 instalado. AGP requiere JDK 17 o 21: usar toolchain 17 |
| Kotlin / Gradle | Solo vía wrapper del proyecto |
| opencode, codex | Instalados |
| KVM para emulador | Verificar en F0 (`/dev/kvm`) |

## 1. Roles de delegación

| Agente | Tipo de tarea | Ejemplos concretos |
|---|---|---|
| Opus (orquestador, yo) | Decisiones de arquitectura, revisión de PRs, integración, criterios de aceptación | Diseño de capas, contratos entre módulos, revisión final |
| ECC `planner` / `architect` | Plan por issue, dependencias | Secuencia de F1 a F6 |
| ECC `tdd-guide` + skill `kotlin-testing` | Tests de dominio antes de código | Motor de cómputo (#4), validadores (#10) |
| Codex (`codex:codex-rescue`) | Lógica pura y repos bien especificados | Room DAOs y migraciones (#3), XLSX (#7), casos de uso (#5) |
| Sonnet (subagente) | UI Compose con estados y navegación | Pantallas #6, #9, #10, #12, #13, #14 |
| opencode (`opencode-rescue`) | Mecánico y acotado | Tokens de color y tipografía (#9), importar logo, plantillas de pantalla, README |
| Haiku | Tareas triviales | Workflow de CI, `.gitignore`, etiquetas de issues |
| ECC `kotlin-build-resolver` | Errores de compilación Gradle/Kotlin | Cualquier fallo de build |
| ECC `kotlin-reviewer` + `code-reviewer` | Revisión antes de merge | Todo PR |
| ECC `e2e-runner` + skill `e2e-testing` | Pruebas en emulador | Flujos completos en F5 |

Regla: un agente nunca toca dos capas a la vez. Cada entrega: rama por issue, PR, tests en verde, revisión, merge.

## 2. Fases

### F0 · Entorno (bloqueante)
1. Instalar cmdline-tools, `platform-tools`, `emulator`, `system-images;android-37.0;google_apis;x86_64` con `sdkmanager`.
2. Crear AVD `tareo_pixel` (Pixel 7, API 37).
3. Verificar KVM (`ls /dev/kvm`); sin KVM el emulador es inusable.
4. Arrancar emulador headless y comprobar con `adb devices` y `adb shell getprop sys.boot_completed`.
- Criterio: emulador arranca en menos de 3 min y `adb` lo ve.

### F1 · Base (issue #2, Aron)
- Gradle wrapper, módulos `app`, `core-domain`, `core-data`, `core-ui`, Compose, Hilt, Room sin modelo.
- Build con toolchain 17.
- CI: build + unit tests.
- Criterio: `./gradlew assembleDebug testDebugUnitTest` verde; app abre pantalla placeholder en el emulador.

### F2 · Núcleo de dominio (en paralelo tras F1)
- #4 Motor de cómputo (Aron, TDD con ECC `tdd-guide`). Puro Kotlin, sin Android.
- #3 Modelo Room (Codex). Depende de #4 solo para tipos.
- Criterio: tests del motor cubren los ejemplos de la spec (23:12 a 07:00 = 7.80 h, acumulado 37.80 h).

### F3 · Diseño y ficha (en paralelo, sin dependencias entre sí)
- #9 Sistema de diseño (Daniel con opencode para tokens; Sonnet revisa componentes).
- #10 Registro de personal e información laboral (Daniel; validadores con TDD).
- #11 Configuración de jornada (Daniel; validación 48 h).
- Criterio: previews de componentes en Android Studio y capturas en emulador comparadas con el canvas.

### F4 · Captura y flujo (depende de F2 y F3)
- #5 Casos de uso y repositorios (Codex, tests con repo falso).
- #6 Flujo de asistencia: identificación, ingreso, salida, provisional, EPP (Sonnet para UI, Aron integra).
- #12 Cámara y marca de agua (Antonio; CameraX; prueba instrumentada de la hora).
- Criterio: flujo ingreso manual completo en emulador con cámara virtual.

### F5 · Salidas y consolidación (depende de F4)
- #7 Cierre y Excel (Codex para XLSX; verificación con LibreOffice en host si está instalado).
- #8 Comprobante y envío por intents (Aron; prueba manual con WhatsApp en emulador o con app de correo).
- #13 Disconformidad y panel de alertas (Antonio con Sonnet).
- #14 Dictado de voz (Antonio; el reconocedor del emulador puede no estar; se prueba con texto y se documenta).
- Criterio: Excel con 7.80 y no 7.48.

### F6 · Demo y verificación en emulador real (depende de todo)
- #15 Datos de demo y guion. ECC `e2e-runner` ejecuta el guion en el emulador.
- Pruebas instrumentadas (`connectedDebugAndroidTest`) por flujo.
- Capturas de cada pantalla desde `adb exec-out screencap` y comparación con el canvas.
- Criterio: guion completo pasa en emulador limpio; Excel exportado coincide con tabla esperada.

## 3. Asignación por capacidad (resumen)

| Issue | Dueño | Agente ejecutor | Fase |
|---|---|---|---|
| #2 Base | Aron | Opus + Haiku (CI) | F1 |
| #3 Room | Aron | Codex | F2 |
| #4 Cómputo | Aron | ECC tdd-guide | F2 |
| #5 Casos de uso | Aron | Codex | F4 |
| #6 Flujo asistencia | Aron | Sonnet | F4 |
| #7 Excel | Aron | Codex | F5 |
| #8 Comprobante | Aron | Sonnet | F5 |
| #9 Sistema de diseño | Daniel | opencode + Sonnet review | F3 |
| #10 Registro | Daniel | Daniel + ECC kotlin-testing | F3 |
| #11 Configuración | Daniel | Daniel | F3 |
| #12 Cámara | Antonio | Antonio + Sonnet | F4 |
| #13 Disconformidad | Antonio | Sonnet | F5 |
| #14 Dictado | Antonio | Antonio + opencode | F5 |
| #15 Demo y QA | Antonio | ECC e2e-runner | F6 |

## 4. Riesgos

- Emulador sin KVM o sin GPU: se usa `-gpu swiftshader_indirect`; si no arranca, F6 queda bloqueado.
- JDK 27 incompatible con AGP: se fija toolchain 17.
- Reconocimiento de voz no disponible en emulador: la prueba cubre la interpretación con texto.
- Cámara: usar escena virtual de la AVD; la demo real requiere dispositivo.
- WhatsApp no instalado en emulador: el intent se prueba con resolución de actividad y con correo.
- Excel: validar con LibreOffice si existe; si no, prueba estructural del XML.

## 5. Preguntas abiertas (para decidir antes de F2)

1. Reconocimiento facial de identidad: mock local en la demo o modelo real (impacta #5 y #6).
2. Librería XLSX: escritor propio o `poi` (impacta APK y #7).

## 0b. Actualización de F0 (emulador = Waydroid)

- Emulador de pruebas: **Waydroid** (no AVD). Sesión y contenedor corriendo.
- Dispositivo: Android 13, API 33, x86_64, 1296x2808.
- ADB: `adb connect 192.168.240.112:5555` (la primera vez hay que aceptar la huella en la ventana de Waydroid).
- Implicación: `minSdk` ≤ 33 para que las pruebas corran; `targetSdk`/`compileSdk` pueden seguir en 37.
- Cámara: Waydroid expone features de cámara; la captura real con marca de agua se prueba con cámara virtual si el host la pasa; si no, se valida con imagen de prueba.
- Reconocimiento de voz: depende de Google app en Waydroid; si no está, la prueba del dictado usa texto (#13).
- Pendiente: el Android SDK no tiene `emulator/` ni system images; no hacen falta con Waydroid.
- Instalado igual: cmdline-tools 12.0 en `~/Android/Sdk/cmdline-tools/latest` (sdkmanager sirve para platforms y build-tools).
