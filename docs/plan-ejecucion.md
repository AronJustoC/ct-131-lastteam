# Plan de ejecución · issues CT-131 (#2 a #15)

Estado al cierre de #2: base multimódulo, CI, Hilt y rediseño visual en `main`. Pendiente: README de #2 y el resto de issues.

## Reglas de delegación
- **Sonnet:** cambios de varios archivos con criterio (dominio, Room, pantallas, verificación en emulador).
- **opencode:** tareas mecánicas y acotadas (tests, DAOs, plantillas, documentación).
- **Haiku:** cambios pequeños de un archivo (textos, validaciones simples, ajustes de estilo).
- **Codex:** segunda opinión o revisión de diff; no lo uso para escribir archivos, ya falló dos veces sin escribir.
- **Yo:** verifico build, pruebas y capturas; hago commits y merges locales. Push solo con confirmación.

Cada agente trabaja en su rama desde `main` y no hace commit. Yo reviso el diff, verifico y commiteo.

## Fase 1 · base de datos y dominio
| Issue | Qué falta | Agente | Verificación |
|---|---|---|---|
| #3 Modelo Room y migraciones | Entidades v2 completas, DAOs, migración real (hoy `fallbackToDestructiveMigration`) | Sonnet | `testDebugUnitTest`, schema JSON generado |
| #4 Motor de cómputo | Tests de tolerancia, refrigerio, extra y decimal; casos de borde | opencode | `:core-domain:test` |

## Fase 2 · casos de uso y flujo de asistencia
| Issue | Agente | Verificación |
|---|---|---|
| #5 Casos de uso y repositorios | Sonnet | tests de repositorio con fake |
| #6 Flujo identificación, ingreso, salida, provisional, EPP | Sonnet | recorrido en emulador |
| #7 Cierre y exportación Excel en horas decimales | Sonnet + Haiku (CSV) | exportación verificada en emulador |
| #8 Comprobante y envío WhatsApp o correo | Sonnet | intent verificado |

## Fase 3 · diseño y pantallas de Daniel y Antonio
| Issue | Dueño | Agente | Verificación |
|---|---|---|---|
| #9 Sistema de diseño Compose | Daniel | Haiku (tokens y componentes ya existen en core-ui) | captura vs canvas |
| #10 Registro de personal con validaciones | Daniel | Sonnet | pruebas de validadores |
| #11 Configuración de jornada 48 h | Daniel | Sonnet | `:core-domain:test` |
| #12 Captura con CameraX y marca de agua | Antonio | Sonnet (cámara bloqueada en Waydroid; revisar entorno) | verificación parcial |
| #13 Reporte de disconformidad y alertas | Antonio | Sonnet | recorrido |
| #14 Excepciones por dictado de voz | Antonio | Sonnet | recorrido |
| #15 Datos demo, guion QA, checklist | Antonio | opencode | revisión |

## Pendientes transversales
- README: secciones 1 a 5 (AGENTS.md) y licencias de Hilt y `hilt-navigation-compose`.
- Contraste del título sobre la foto (blanco sobre fondo oscurecido).
- Hueco: "registro completo" sin UI.

## Orden de ejecución
1. Fase 1 en paralelo: #3 (Sonnet) y #4 (opencode).
2. Fase 2 secuencial, porque #5 es base de #6 a #8.
3. Fase 3 en paralelo con fase 2, solo en archivos de UI que no toque fase 2.
