<p align="center"><img src="https://raw.githubusercontent.com/AECODE-ConstruThon/correo-assets/main/encabezado-construthon.jpg" alt="ConstruThon: un edificio dibujado con letras y símbolos de código" width="100%"></p>

# Tareo en obra

> **ConstruThon 2026** · Control de asistencia para obras de construcción.
> Registra ingreso y salida del personal, marca estados de tareo y calcula horas decimales para planillas.

Aplicación Android para residentes de obra, supervisores y jefes de cuadrilla que necesitan llevar el tareo diario del personal sin depender de cuadernos ni planillas manuales.

## 1. Problema e impacto

- **El problema real:** en obra, la asistencia se anota en cuadernos o hojas de cálculo que se pierden, duplican o se llenan tarde. Al cierre de jornada hay que reconstruir quién ingresó, quién salió y cuántas horas corresponden, y los errores de minutos se convierten en diferencias de pago.
- **Para quién es:** residentes y supervisores de obra, jefes de cuadrilla y personal administrativo que consolida el tareo del día.
- **Qué cambia con ella:** antes el control se hacía en papel y se pasaba a planilla por la noche; ahora cada ingreso y salida se registra en el momento, cada trabajador queda con un estado visible (presente, provisional, observado) y las horas se muestran en formato decimal para facilitar el cierre y la revisión.

## 2. Cómo probar la solución

- **Enlace o canal de prueba:** aplicación Android instalable desde este repositorio (no requiere backend). Se prueba levantando el APK debug en un emulador o dispositivo.
- **Acceso:** no usa usuario ni clave; todos los datos son de prueba y se ingresan manualmente.
- **Caso de uso principal, paso a paso:**
  1. Abrir la app en el emulador o dispositivo e ir a **Personal**.
  2. Registrar un trabajador de prueba (nombre, documento y puesto ficticios).
  3. Volver a **Inicio**, tocar **Ingreso** y seleccionar al trabajador. Repetir con **Salida**.
  4. Abrir **Cierre de jornada** y revisar el resumen: trabajadores activos, registros provisionales y horas decimales del día.
- **Qué hace la solución con la información:** no solo muestra datos; guía el registro (identificación manual, marcado de ingreso/salida, estado provisional y verificación de EPP), calcula las horas decimales y deja el cierre listo para que la persona lo revise y confirme.
- **Ejecución local:**
  - Requisitos: JDK 17, Android SDK con `compileSdk 37` y un emulador o dispositivo con Android 8.0 (API 26) o superior.
  - `minSdk 26`, `targetSdk 36`.
  - Compilar: `./gradlew assembleDebug`
  - Pruebas unitarias: `./gradlew testDebugUnitTest`
  - Instalar en un emulador o dispositivo conectado: `./gradlew installDebug` (o `adb install -r app/build/outputs/apk/debug/app-debug.apk`).
  - No requiere variables de entorno ni claves: la app funciona con datos de prueba locales.

## 3. Modelos de IA y flujos

- **Modelos de IA:** esta versión no usa modelos de IA ni servicios de inferencia. Todo el procesamiento ocurre localmente en el dispositivo.
- **Flujos de la app:**
  - **Identificación manual:** el usuario elige o registra al trabajador; no hay reconocimiento automático de personas.
  - **Ingreso / salida:** cada movimiento queda asociado a un trabajador y a la jornada del día.
  - **Estado provisional:** permite marcar registros que todavía deben confirmarse (por ejemplo, datos incompletos o por validar) para revisarlos antes del cierre.
  - **EPP:** lista de verificación de equipo de protección personal para reforzar el control en obra.
- **Cómo se verifica el resultado:** cada registro muestra de dónde sale (trabajador, movimiento y hora), y el resumen de cierre permite contrastar los registros antes de dar la jornada por válida.
- **Quién decide al final:** la app ordena y calcula, pero el supervisor mantiene la decisión de confirmar, corregir o anular un registro; la herramienta no reemplaza su criterio.

## 4. Arquitectura

El proyecto está dividido en módulos con responsabilidades separadas:

- **`app`:** punto de entrada Android, navegación, pantallas Compose y ViewModels de la interfaz. Orquesta los flujos de asistencia y cierre.
- **`core-domain`:** modelos y reglas de negocio del tareo (trabajadores, movimientos, estados y cálculo de horas decimales). No depende de Android ni de la base de datos.
- **`core-data`:** persistencia y repositorios. Implementa el almacenamiento local con Room y expone los datos al dominio y a la app.
- **`core-ui`:** componentes y tema Compose reutilizables (chips de estado, tarjetas, colores y tipografía) compartidos entre pantallas.

## 5. Componentes reutilizados y licencias

La solución se construyó durante el hackathon sobre librerías abiertas. El equipo responde por las licencias de lo que usa.

| Componente | Versión | Licencia |
|---|---|---|
| Jetpack Compose (BOM) | 2026.09.00 | Apache 2.0 |
| Material3 (`androidx.compose.material3`) | vía Compose BOM | Apache 2.0 |
| Navigation Compose | 2.10.2 | Apache 2.0 |
| Room (`room-runtime`, `room-ktx`, `room-compiler`) | 2.8.5 | Apache 2.0 |
| Hilt (`hilt-android`, `hilt-compiler`) | 2.59 | Apache 2.0 |
| Hilt Navigation Compose | 1.3.0 | Apache 2.0 |
| KSP (Kotlin Symbol Processing) | 2.3.12 | Apache 2.0 |
| Kotlin | 2.2.10 | Apache 2.0 |
| Kotlinx Coroutines | 1.11.0 | Apache 2.0 |
| AndroidX Core / Core-ktx | 1.18.0 | Apache 2.0 |
| AndroidX Activity Compose | 1.13.0 | Apache 2.0 |
| AndroidX Lifecycle (ViewModel/Runtime Compose) | 2.11.0 | Apache 2.0 |
| JUnit 4 | 4.13.2 | EPL 1.0 |
| Android Gradle Plugin | 9.4.1 | Verificar |

No se reutilizaron componentes privados ni código de otros equipos. No se incluyen claves, tokens ni datos personales; los ejemplos de uso son datos de prueba.

## 6. Equipo

Entrega del equipo de ConstruThon 2026. No se publican nombres ni datos personales en este repositorio.

## 7. Demo

No aplica en esta versión.
