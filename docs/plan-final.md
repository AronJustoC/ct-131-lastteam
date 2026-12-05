# Plan final · completar la app Tareo en obra (ECC, ejecución en paralelo)

Estado: `main` local con el trabajo de Aron (#2 a #8, #9, #11), el de Antonio (#12 a #15) y el home por iconos. 75 pruebas en verde antes del último merge. Pendiente de subir.

## Huecos reales (verificados en el código)

| # | Hueco | Evidencia |
|---|---|---|
| G1 | Exportación **XLSX** de cierre (#7). Solo hay CSV. | No hay ninguna clase de escritura XLSX en `app`/`core-*`. Antonio lo marca como dependencia de su guion. |
| G2 | Horas extra expuestas en `Calculo` (#4). | `Calculo.kt` no calcula horas extra; solo `InterpreteExcepciones` reconoce el tipo. |
| G3 | Dictado en vivo depende de `whisper-dictado` (servicio local caído, sin modelo). | `systemctl --user status whisper-dictado`: modelo inexistente. |
| G4 | Prueba en dispositivo de CameraX, comprobante y cierre (#6 a #8, #12). | Waydroid: cámara bloqueada; ningún recorrido completo verificado. |
| G5 | Colores en crudo (`Color.White`) en pantallas (#9). | Pantallas de `ui/pantallas` y componentes de barra. |
| G6 | Verificar el merge completo: build de los dos flavors (`standard`, `demo`), tests, y un recorrido Inicio → Personal → Identificación → Captura → Cierre. | Merge de Antonio y mío resuelto a mano. |
| G7 | Pedido sin ubicar: proceso de IA que elige "mejores proyectos" y debe seleccionar un ganador. | No encontrado en `ADNlabs`. Pendiente de que el usuario indique dónde. |

## Olas (en paralelo dentro de cada ola)

**Ola 1 (ahora, paralelo):**
- **Sonnet S1 · G1:** exportación XLSX del cierre en `core-domain` (generador puro, sin dependencias pesadas) + prueba unitaria.
- **opencode O1 · G2:** horas extra en `Calculo`/`CerrarJornada`, con tests de borde.
- **Haiku H1 · G5:** reemplazar `Color.White` y colores en crudo por tokens de `core-ui`.
- **Sonnet S2 · G6:** build de `standard` y `demo` + tests + recorrido en Waydroid. Solo reporta; no edita código.

**Ola 2 (tras mergear la ola 1):**
- **Codex C1 · revisión:** revisa el diff completo de la ola 1 y señala errores (no escribe código).
- **opencode O2 · G3:** documentar en README el requisito de dictado y el fallback sin servicio.

**Ola 3:** build final, tests, recorrido en emulador, capturas, merge a `main`. Push solo con confirmación.

## Reglas
- Cada agente trabaja en su worktree desde `main`, sin commit ni push.
- Yo verifico build y pruebas al recibir cada resultado, y hago los commits y merges locales.
- Codex no compila (su entorno no alcanza Gradle): solo revisa.
- Sin push a `origin/main` hasta confirmación.
