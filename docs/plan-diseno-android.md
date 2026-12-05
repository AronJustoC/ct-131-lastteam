# Plan de diseño Android · Tareo en obra (estilo Apple, Compose)

Fuente de verdad visual: `docs/canvas/*.dc.html` (Claude Design). Logo nuevo: `/home/aron/ADNlabs/ADNwebs/Deska/tareo-logo/tareo-logo.svg`.
Skill de referencia: `ui-ux-pro-max` con `--stack jetpack-compose`. `liquid-glass-design` descartado: es solo SwiftUI/UIKit.

## Tokens (no cambian)
- Navy #12233A · Amarillo #FFD050 · Verde azulado #0F6B63 · Fondo #F4F6F9 · Superficie #FFFFFF · Borde #E1E6EE · Texto secundario #4A5568.
- Tipografía: escala 12 / 14 / 16 / 18 / 24 / 32. Títulos 700, etiquetas 500, cuerpo 400. Interlineado 1.5.

## Reglas de estilo Apple para Compose
1. **Botones pill:** forma `RoundedCornerShape(50)`, alto 52 dp, ancho completo. Primario amarillo con texto navy; secundario blanco con borde 1 dp `Borde`.
2. **Feedback de presión:** escala 0.96 con `spring` (rebote suave), 150–300 ms. Sin cambiar el layout.
3. **Tarjetas:** radio 20 dp, borde 0.5 dp `Borde`, sombra suave de 2 dp. Sin bordes de color a un lado.
4. **Superficies translúcidas:** barra inferior de CTA y encabezados con fondo blanco al 85 %. Con `Modifier.blur` solo en API 31+; en API 26–30, color sólido.
5. **Área táctil:** mínimo 48 dp en todo lo tocable, separación de 8 dp entre elementos.
6. **Iconos:** Material icons-core, un solo estilo y grosor. Sin emoji.
7. **Logo:** convertir `tareo-logo.svg` a `res/drawable/ic_logo_tareo.xml` (VectorDrawable). Reemplaza el check de placeholder.
8. **Un CTA primario por pantalla**, abajo, dentro de un área con safe-area.
9. **Estados visibles:** chips confirmado (verde azulado), provisional (ámbar), observado (naranja).
10. **Movimiento:** solo transform y alpha. Respetar reducción de movimiento.

## Pantallas a revisar contra el canvas
Inicio (Main), Registro de personal, Información laboral, Capturar asistencia (ingreso y salida), Cierre.

## Criterios de aceptación
- [ ] Compila: `./gradlew assembleDebug` pasa.
- [ ] Cada pantalla usa solo tokens de `ui/theme`; sin colores en crudo en pantallas.
- [ ] Botones pill con estado presionado y deshabilitado.
- [ ] Logo vectorial en Inicio y encabezados.
- [ ] Captura en Waydroid de cada pantalla, comparada con el canvas.

## Fuera de alcance
Cambios de lógica, de datos o de navegación. Solo presentación.
