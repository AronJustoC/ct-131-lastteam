# Plan ECC · completar la app con todas las pantallas del diseño

Fuente: artifact de Claude Design `MQGdWt9DiLSFT2zED7bXrD` (17 artboards en `project/*.dc.html`).

## Estado al inicio

- Issues abiertos: #2 a #15 (ninguno cerrado todavía).
- Release `latest-apk` creado por `.github/workflows/release-apk.yml`. El repo es privado: el enlace sólo abre con acceso.
- Pantallas del diseño sin cubrir: Consolidado semanal, Resumen del turno, Configuración de jornada, Revisión de incidencia, Ingreso excepcional (Registro provisional), Confirmar identidad (ajuste).

## Olas

**Ola 1 (en paralelo, worktrees separados):**
- D1 · `feat/diseno-consolidado`: Consolidado semanal + Resumen del turno.
- D2 · `feat/diseno-configuracion`: Configuración de jornada (48 h) + ajuste de Confirmar identidad.
- D3 · `feat/diseno-excepciones`: Revisión de incidencia + Registro provisional.

**Ola 2 (yo):** merge de D1 a D3 en `main`, resolver conflictos en `TareoNavHost.kt`, build `standardDebug` y `demoDebug`, pruebas.

**Ola 3:** recorrido en Waydroid por cada pantalla nueva y comparación contra el artboard. Capturas en `docs/img/`.

**Ola 4:** cerrar issues sólo con evidencia: build verde, pruebas, pantalla verificada. Issues de Antonio y Daniel se cierran con su confirmación.

## Criterio de terminado

- Las 17 pantallas del diseño tienen equivalente en la app o una decisión explícita de omitirla.
- `./gradlew testStandardDebugUnitTest testDemoDebugUnitTest assembleDebug` en verde.
- Workflow `Release APK` en verde en cada push a `main`.
- Issues #2 a #15 cerrados o con motivo.

## Pase 2 · refinado gráfico contra el diseño

Referencia: estilos inline de cada artboard (px, colores, tipografía, espaciado, textos). Sin capturas del diseño (el navegador headless recibe el challenge de Cloudflare).

Decisiones por defecto:
- Consolidado semanal: 6 columnas (lunes a sábado), como el diseño.
- Jornada nocturna: tarjeta de solo lectura con modalidades A y B, como el diseño.
- Obra: error de validación bajo el campo (no al final de la pantalla). No se precarga valor.
- Repo privado y enlace de descarga: decisión del usuario, fuera de este pase.

Grupos (worktrees `feat/refinado-*`):
- G1 Inicio y barra: Main, Logo.
- G2 Captura: Capturar-ingreso, Captura-salida, Comprobante-whatsapp, Confirmar-identidad.
- G3 Cierre: Cierre-jornada, Resumen-turno, Consolidado-semanal.
- G4 EPP e información: Verificacion-EPP, Informacion-laboral, Configuracion-jornada.
- G5 Incidencias: Panel-alertas, Reporte-disconformidad, Revision-incidencia, Ingreso-excepcional, Dictado-turno.

Criterio: cada pantalla coincide en textos, jerarquía, colores de token y espaciado mayor; sin cambios de lógica.
