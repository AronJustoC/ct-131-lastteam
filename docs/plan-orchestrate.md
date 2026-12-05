# Plan-Orchestrate Result

**Plan**: `docs/plan-implementacion.md`
**Lang**: `kotlin` (forzado con `--lang=kotlin`; aún no hay marcadores Gradle en el repo)
**ECC mode**: `plugin` (`~/.claude/plugins/marketplaces/ecc/` existe)
**Steps**: 7 (F0 a F6; las fases usan encabezados `### F<n>`)
**Scope**: all

> Codex, Sonnet y opencode son ejecutores de tareas, no agentes de cadena. Cada comando reparte el trabajo como indica el plan; ellos se invocan fuera de la cadena ECC.

## Steps overview

| # | Title | Tags | Chain |
|---|---|---|---|
| 0 | F0 Entorno Android y Waydroid | build | `ecc:kotlin-build-resolver` |
| 1 | F1 Base del proyecto y CI (#2) | impl, build | `ecc:tdd-guide`, `ecc:kotlin-build-resolver`, `ecc:kotlin-reviewer` |
| 2 | F2 Motor de cómputo y modelo Room (#3, #4) | impl, test | `ecc:tdd-guide`, `ecc:kotlin-reviewer` |
| 3 | F3 Sistema de diseño y formularios (#9, #10, #11) | impl | `ecc:tdd-guide`, `ecc:kotlin-reviewer` |
| 4 | F4 Casos de uso y flujo de asistencia (#5, #6, #12) | impl, security | `ecc:tdd-guide`, `ecc:kotlin-reviewer`, `ecc:security-reviewer` |
| 5 | F5 Salidas, Excel, comprobante, alertas, dictado (#7, #8, #13, #14) | impl | `ecc:tdd-guide`, `ecc:kotlin-reviewer` |
| 6 | F6 Demo y verificación en Waydroid (#15) | test | `ecc:tdd-guide`, `ecc:e2e-runner` |

---

## Step 0 — F0 Entorno Android y Waydroid

**Intent**: Verificar SDK, platform-tools, conexión adb a Waydroid y JDK 17 para Gradle.
**Tags**: build
**Chain rationale**: Paso de entorno. El resolutor de build cierra el paso; no requiere reviewer.

```bash
/ecc:orchestrate custom "ecc:kotlin-build-resolver" "[Plan: docs/plan-implementacion.md#step-0] Verificar Android SDK en /home/aron/Android/Sdk, platform-tools y conexion adb a Waydroid 192.168.240.112:5555 y JDK 17 para Gradle. Acceptance: adb devices lista el dispositivo; getprop sys.boot_completed devuelve 1; reporte de versiones de JDK y SDK."
```

## Step 1 — F1 Base del proyecto y CI (#2)

**Intent**: Crear proyecto Gradle Kotlin DSL con módulos app, core-domain, core-data y core-ui, Compose, Hilt y Room sin modelo; CI con tests unitarios.
**Tags**: impl, build
**Chain rationale**: impl termina en reviewer. Build va antes del reviewer para que el reviewer revise el build ya verde.

```bash
/ecc:orchestrate custom "ecc:tdd-guide,ecc:kotlin-build-resolver,ecc:kotlin-reviewer" "[Plan: docs/plan-implementacion.md#step-1] Crear proyecto Gradle Kotlin DSL con modulos app, core-domain, core-data y core-ui; Compose, Hilt y Room sin modelo; toolchain 17; minSdk 26 y compileSdk 37; CI en GitHub Actions con testDebugUnitTest. Acceptance: ./gradlew assembleDebug testDebugUnitTest en verde; la app abre un placeholder en Waydroid; el workflow corre en cada PR."
```

## Step 2 — F2 Motor de cómputo y modelo Room (#3, #4)

**Intent**: Motor puro de cálculo de horas con TDD, y modelo Room con migraciones. La hora capturada no se modifica nunca.
**Tags**: impl, test
**Chain rationale**: tdd-guide escribe tests antes que el código; kotlin-reviewer cierra el paso.

```bash
/ecc:orchestrate custom "ecc:tdd-guide,ecc:kotlin-reviewer" "[Plan: docs/plan-implementacion.md#step-2] Implementar motor de computo puro Kotlin (tolerancia ±5, refrigerio, ordinarias y extra, decimal 7.80) con TDD y modelo Room con migraciones; horaCapturada inmutable. Acceptance: tests cubren ingreso 23:12 y salida 07:00 igual a 7.80 h y acumulado 37.80 h; cobertura mayor o igual a 90 por ciento en el paquete de computo; test de migracion v1 a v2 pasa."
```

## Step 3 — F3 Sistema de diseño y formularios (#9, #10, #11)

**Intent**: Tokens y componentes Compose del canvas, más formularios de Registro de personal, Información laboral y Configuración de jornada, con validadores.
**Tags**: impl
**Chain rationale**: impl con TDD para validadores; reviewer al final. Codex, Sonnet y opencode hacen las piezas grandes fuera de la cadena.

```bash
/ecc:orchestrate custom "ecc:tdd-guide,ecc:kotlin-reviewer" "[Plan: docs/plan-implementacion.md#step-3] Implementar sistema de diseno Compose con tokens del canvas (navy 12233A, amarillo FFD050, teal 0F6B63, Inter) y formularios de Registro de personal, Informacion laboral y Configuracion de jornada con validadores. Acceptance: validadores DNI, CE, celular y correo con tests; ningun color fuera de tokens; capturas en Waydroid comparadas con docs/canvas."
```

## Step 4 — F4 Casos de uso y flujo de asistencia (#5, #6, #12)

**Intent**: Casos de uso y repositorios, flujo de identificación, ingreso, salida, registro provisional y EPP, con CameraX y marca de agua en fotos de personas.
**Tags**: impl, security
**Chain rationale**: Fotos de personas y datos personales justifican security-reviewer como cierre (regla impl+security).

```bash
/ecc:orchestrate custom "ecc:tdd-guide,ecc:kotlin-reviewer,ecc:security-reviewer" "[Plan: docs/plan-implementacion.md#step-4] Implementar casos de uso y repositorios, y el flujo de identificacion, ingreso, salida, registro provisional y EPP, con CameraX y marca de agua en fotos. Acceptance: casos de uso probados con repositorio falso; ingreso sin identificacion se rechaza con error tipado; hora de la marca igual a la de Room; permiso de camara denegado no provoca crash."
```

## Step 5 — F5 Salidas, Excel, comprobante, alertas y dictado (#7, #8, #13, #14)

**Intent**: Cierre, consolidado en XLSX con horas decimales, comprobante con intents de WhatsApp y correo, reporte de disconformidad, panel de alertas y dictado con parser.
**Tags**: impl
**Chain rationale**: impl con TDD y reviewer. El XLSX y el parser de dictado llevan tests propios.

```bash
/ecc:orchestrate custom "ecc:tdd-guide,ecc:kotlin-reviewer" "[Plan: docs/plan-implementacion.md#step-5] Implementar cierre, consolidado XLSX en horas decimales, comprobante con intents de WhatsApp y correo, reporte de disconformidad, panel de alertas y dictado con parser de reglas. Acceptance: 7 h 48 min se escribe 7.80 en el XLSX; el reporte no modifica asistencias; el parser pasa los tres ejemplos de la spec."
```

## Step 6 — F6 Demo y verificación en Waydroid (#15)

**Intent**: Ejecutar el guion de demo en Waydroid con datos del caso nocturno y comparar capturas con el canvas.
**Tags**: test
**Chain rationale**: e2e-runner orquesta el guion; tdd-guide cubre pruebas instrumentadas. Test se valida con su propio validador, sin reviewer extra.

```bash
/ecc:orchestrate custom "ecc:tdd-guide,ecc:e2e-runner" "[Plan: docs/plan-implementacion.md#step-6] Ejecutar el guion de demo completo en Waydroid con datos del caso nocturno, pruebas instrumentadas por flujo y capturas por pantalla comparadas con el canvas. Acceptance: guion completo pasa desde reset; el XLSX exportado coincide con la tabla esperada; reporte de pruebas adjunto."
```

---

## Batch execution

```bash
/ecc:orchestrate custom "ecc:kotlin-build-resolver" "[Plan: docs/plan-implementacion.md#step-0] Verificar Android SDK en /home/aron/Android/Sdk, platform-tools y conexion adb a Waydroid 192.168.240.112:5555 y JDK 17 para Gradle. Acceptance: adb devices lista el dispositivo; getprop sys.boot_completed devuelve 1; reporte de versiones de JDK y SDK."
/ecc:orchestrate custom "ecc:tdd-guide,ecc:kotlin-build-resolver,ecc:kotlin-reviewer" "[Plan: docs/plan-implementacion.md#step-1] Crear proyecto Gradle Kotlin DSL con modulos app, core-domain, core-data y core-ui; Compose, Hilt y Room sin modelo; toolchain 17; minSdk 26 y compileSdk 37; CI en GitHub Actions con testDebugUnitTest. Acceptance: ./gradlew assembleDebug testDebugUnitTest en verde; la app abre un placeholder en Waydroid; el workflow corre en cada PR."
/ecc:orchestrate custom "ecc:tdd-guide,ecc:kotlin-reviewer" "[Plan: docs/plan-implementacion.md#step-2] Implementar motor de computo puro Kotlin (tolerancia ±5, refrigerio, ordinarias y extra, decimal 7.80) con TDD y modelo Room con migraciones; horaCapturada inmutable. Acceptance: tests cubren ingreso 23:12 y salida 07:00 igual a 7.80 h y acumulado 37.80 h; cobertura mayor o igual a 90 por ciento en el paquete de computo; test de migracion v1 a v2 pasa."
/ecc:orchestrate custom "ecc:tdd-guide,ecc:kotlin-reviewer" "[Plan: docs/plan-implementacion.md#step-3] Implementar sistema de diseno Compose con tokens del canvas (navy 12233A, amarillo FFD050, teal 0F6B63, Inter) y formularios de Registro de personal, Informacion laboral y Configuracion de jornada con validadores. Acceptance: validadores DNI, CE, celular y correo con tests; ningun color fuera de tokens; capturas en Waydroid comparadas con docs/canvas."
/ecc:orchestrate custom "ecc:tdd-guide,ecc:kotlin-reviewer,ecc:security-reviewer" "[Plan: docs/plan-implementacion.md#step-4] Implementar casos de uso y repositorios, y el flujo de identificacion, ingreso, salida, registro provisional y EPP, con CameraX y marca de agua en fotos. Acceptance: casos de uso probados con repositorio falso; ingreso sin identificacion se rechaza con error tipado; hora de la marca igual a la de Room; permiso de camara denegado no provoca crash."
/ecc:orchestrate custom "ecc:tdd-guide,ecc:kotlin-reviewer" "[Plan: docs/plan-implementacion.md#step-5] Implementar cierre, consolidado XLSX en horas decimales, comprobante con intents de WhatsApp y correo, reporte de disconformidad, panel de alertas y dictado con parser de reglas. Acceptance: 7 h 48 min se escribe 7.80 en el XLSX; el reporte no modifica asistencias; el parser pasa los tres ejemplos de la spec."
/ecc:orchestrate custom "ecc:tdd-guide,ecc:e2e-runner" "[Plan: docs/plan-implementacion.md#step-6] Ejecutar el guion de demo completo en Waydroid con datos del caso nocturno, pruebas instrumentadas por flujo y capturas por pantalla comparadas con el canvas. Acceptance: guion completo pasa desde reset; el XLSX exportado coincide con la tabla esperada; reporte de pruebas adjunto."
```
