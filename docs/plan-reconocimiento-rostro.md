# Plan ECC · identificación por foto (reconocimiento facial en el dispositivo)

Objetivo: en Identificación, la cámara captura la foto del trabajador; la app propone a la persona con mayor coincidencia (porcentaje) y el usuario confirma. Búsqueda manual queda como respaldo. Sigue la pantalla `Confirmar-identidad` del diseño (sugerencia de IA con porcentaje).

## Estado al inicio (verificado en el código)

- Las fotos de referencia de Registro personal son solo visuales: "Solo visual: sin captura todavía" (`RegistroPersonalScreen.kt`).
- `Trabajador` no tiene fotos ni embeddings (`core-domain/.../Modelos.kt`).
- Base de datos en versión 4; cualquier tabla nueva requiere migración 4→5.
- No hay dependencias de ML (ML Kit ni TFLite).
- La cámara en Waydroid no funcionó antes (issue #12). La prueba de punta a punta necesita dispositivo real.

## Decisiones por defecto

- Detección de rostro: ML Kit Face Detection (Apache-2.0).
- Embedding facial: modelo TFLite MobileFaceNet en `app/src/main/assets/`. Licencia verificada antes de incluirlo; si no es compatible, se detiene y se reporta.
- Comparación: similitud coseno entre embeddings. Umbral y porcentaje en core-domain, con pruebas.
- Sin foto registrada o sin rostro detectado: se pide búsqueda manual, no se adivina.
- Enrolamiento: 3 fotos (Frontal, Perfil izquierdo, Perfil derecho) en Registro personal.

## Fases

**Fase 1 · datos y dominio (Sonnet, worktree `feat/rostro-datos`)**
- Captura real de las 3 fotos en Registro personal con `CamaraEvidencia`, guardadas en `filesDir/rostros/<trabajadorId>/`.
- Tabla `rostros` (trabajadorId, tipo, ruta, embedding BLOB) y migración 4→5 con SQL explícito.
- Dominio puro `Coincidencia`: ranking por similitud coseno, umbral, devuelve top-3 con porcentaje. Pruebas JUnit 4.

**Fase 2 · modelo (Sonnet, worktree `feat/rostro-modelo`)**
- Obtener MobileFaceNet TFLite y verificar licencia. Documentar en README sección 3 (modelo) y sección 5 (licencia).
- `ReconocedorRostro`: detecta rostro (ML Kit), recorta, calcula embedding (TFLite). Interfaz definida en core-domain para que la UI no dependa de ML.

**Fase 3 · UI (Haiku, worktree `feat/rostro-ui`)**
- Pantalla Identificación: botón "Tomar foto", tarjeta de sugerencia con foto, nombre y porcentaje, botones "Confirmar identidad", "Buscar manualmente" y "No está registrado → Registro provisional" (como el diseño).
- Mientras no exista la interfaz de Fase 2, usa un reconocedor falso que devuelve lista vacía.

**Fase 4 · integración (yo)**
- Unir las tres ramas, build de ambos flavors, pruebas, prueba en dispositivo real.

## Criterio de terminado

- Con foto de un trabajador enrolado, el top-1 es ese trabajador y el porcentaje se muestra.
- Sin rostro o sin enrolamiento, la app pide búsqueda manual sin error.
- `./gradlew testStandardDebugUnitTest testDemoDebugUnitTest assembleDebug` en verde.
- Prueba de cámara en dispositivo real documentada (Waydroid no basta).
