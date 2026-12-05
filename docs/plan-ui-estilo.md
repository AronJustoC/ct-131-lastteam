# Plan ECC · estilo visual unificado (referencias de apps móviles)

Objetivo: toda la app con un mismo sistema visual inspirado en las referencias del usuario (fondo claro neutro, títulos grandes y rotundos, botones pill oscuros, tarjetas redondeadas con sombra suave, barra inferior con etiquetas). Se mantiene la estructura y el flujo del diseño de Claude Design; cambia la capa visual.

## Referencias (del usuario)

- Imagen 35: Login, My Doctors y Track doctors. Fondo claro, título grande en negrita, botón principal negro pill, botones secundarios blancos con borde, tarjetas blancas con sombra, barra inferior con iconos y etiquetas (activo en negrita).
- Imagen 36: Schedule, Content Scheduler, Profile, Hello. Títulos de dos pesos, chips circulares, tarjetas con gradiente suave, tarjeta oscura para perfil.

## Decisiones por defecto (revisables)

- Botón principal: pill negro casi tinta (`#1C1A18`) con texto blanco. El amarillo pasa a acento para estados destacados, no a CTA principal. Antes el CTA era amarillo (`Amarillo`).
- Fondo: gris cálido muy claro (`#F4F4F2`); superficies blancas; borde sutil `#E6E6E3`.
- Azul marino `NavyPrimary` deja de ser superficie de cabecera; queda sólo como texto o acento si hace falta.
- Semántica se mantiene: `Confirmado`, `Provisional`, `Observado`, `Error`. El color nunca es el único portador de significado (icono o texto siempre).
- Tipografía: títulos bold 30–34 sp con tracking -0.5; cuerpo 16 sp; kicker en mayúsculas pequeñas.
- Radios: tarjetas 24 dp; pills 999 dp; campos 16 dp.
- Una sola acción principal por pantalla; las secundarias son botones blancos con borde.
- Sin datos inventados: no se agregan cifras ni reseñas.
- La barra inferior sigue con 4 destinos máximo y etiquetas.

## Fases

**Fase A · sistema base (un agente, Sonnet, worktree `feat/ui-estilo-base`)**
- `core-ui/theme/Color.kt`, `Type.kt`, `Shape.kt`, `Theme.kt`: nuevos tokens con los nombres existentes más los nuevos (`Tinta`, `Superficie`, `Borde`, `Acento`).
- `core-ui/componentes/Componentes.kt`: botón primario pill, secundario pill, tarjeta, campo, chip, encabezado de pantalla. Misma firma pública para no romper pantallas.
- `app/.../navegacion/BarraTareo.kt` y `pantallas/Comunes.kt`: barra y encabezado con el nuevo estilo.
- Criterio: build de ambos flavors y pruebas en verde; ninguna pantalla cambia su lógica.

**Fase B · pantallas en paralelo (tras merge de A)**
- Lane 1 (Sonnet): `InicioScreen`, `CierreScreen`, `ConsolidadoScreen`, `ConfiguracionJornadaScreen`, `RevisionIncidenciaScreen`.
- Lane 2 (Sonnet): `IdentificacionScreen`, `CapturaScreen`, `RegistroPersonalScreen`, `InformacionLaboralScreen`.
- Lane 3 (Haiku): `DisconformidadScreens`, `RegistroExcepcionesScreen`, `EppScreen`, `RegistroProvisionalScreen`.
- Reglas: cada lane sólo edita sus archivos. Si falta un componente, lo usa del core-ui; no lo crea en su lane. No cambia lógica, ViewModels ni rutas.

**Fase C · verificación (yo)**
- `./gradlew --no-daemon testStandardDebugUnitTest testDemoDebugUnitTest assembleStandardDebug assembleDemoDebug` en verde.
- Capturas en Waydroid (flavor demo) de Inicio, Personal, Ingreso, Captura, Cierre, Consolidado; comparación contra las referencias y contra el diseño.
- Merge de lanes a `feat/ui-estilo`, luego a `main` sólo tras verificar. Push sólo con confirmación.

## Criterio de terminado

- Mismo sistema visual en las 14 pantallas.
- Un CTA principal por pantalla, texto legible (contraste ≥ 4.5:1) y sin etiquetas blancas sobre fondo claro.
- Capturas del flavor demo revisadas y listadas en `docs/img/app-estilo/`.
- Build y pruebas de ambos flavors en verde.

## Pendiente de decisión del usuario

- Confirmar el cambio de CTA amarillo a pill negro (o mantener amarillo como CTA y sólo aplicar el resto del estilo).
- Modelo facial: sigue pendiente la decisión sobre MobileFaceNet entrenado con MS-Celeb-1M. No bloquea este plan.
