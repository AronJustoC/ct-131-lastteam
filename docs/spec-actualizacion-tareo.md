# Actualización del prototipo Tareo en obra (CT-131) — resumen para diseño

Mantener identidad gráfica (navy #12233A, amarillo #FFD050, verde azulado #0F6B63 para kicker, fondo #F4F6F9, Inter). Solo diseño en Claude Design; no tocar la app web.

## Terminología (reemplazos obligatorios)
- "Alta de personal" → "Registro de personal".
- "Asignación" → "Información laboral".
- "Capturar ingreso" → "Capturar asistencia — ingreso" (y "— salida").
- "Confirmar identidad" → "Identificación del personal".
- "Nuevo personal" → "Registro provisional".
- "Dictado del turno" → "Registro de excepciones".
- "Cierre de jornada" → "Cierre y consolidación de jornada".
- "Comprobante WhatsApp" → "Comprobante de asistencia" (canales: WhatsApp y correo).
- "Cuadrilla" → priorizar "Especialidad" en interfaces.
- "Horas extra por aprobar / aprobar / rechazar" → "Horas extra registradas / ejecutadas". No hay flujo de aprobación de horas extra.

## Pantallas a diseñar
1. Registro de personal: campos separados: apellidos, nombres, tipo de documento (DNI | Carné de extranjería), número de documento, celular para llamadas, celular para WhatsApp, casilla "Mi número de WhatsApp es el mismo que mi número de celular" (si está activa, copia el celular), correo electrónico, fotos de referencia (frontal, perfil izquierdo, perfil derecho). Ficha única, distinta del registro provisional.
2. Información laboral (segundo paso): especialidad (Obras civiles; Instalaciones eléctricas; Instalaciones sanitarias; Drywall; Pintura; Carpintería; Estructuras metálicas; Instalaciones de aire acondicionado y ventilación; Instalaciones de agua contra incendios; Comunicaciones y data; Otras especialidades) y rango (Ayudante | Oficial | Operario | Capataz). No asignar obra ni cuadrilla en la ficha.
3. Capturar asistencia — ingreso y salida: foto como evidencia, marca de agua (obra, fecha real, hora real, tipo de movimiento, responsable, identificador). Muestra hora programada, hora real de captura y hora computable (tolerancia ±5 min).
4. Identificación del personal — Situación A (ya registrado): sugerencia de IA, búsqueda manual en personal registrado y confirmación. Mantener la lógica de asignación actual: búsqueda por nombre o código; al elegir a alguien, destino enmascarado de WhatsApp verificado, o aviso "Sin WhatsApp verificado: no se enviará comprobante".
5. Registro provisional — Situación B (no registrado): apellidos, nombres, tipo y número de documento, especialidad, rango. Estado "Registro provisional — pendiente de completar". Acumula asistencia desde el primer registro.
6. Verificación de EPP e indumentaria: tres elementos — casco de seguridad, prenda de manga larga, calzado de seguridad. Cuatro estados: Detectado · No detectado · Pendiente de verificación manual · Incumplimiento confirmado. "No detectado" no equivale a incumplimiento. Confirmación manual por persona. No modifica la hora de asistencia.
7. Captura de salida: igual que ingreso, con marca de agua de salida.
8. Registro de excepciones (dictado por voz): textarea con dictado. Ejemplos: "Luis tuvo solamente treinta minutos de refrigerio", "Marco se retiró a las tres de la tarde", "César y José trabajaron dos horas extra". Muestra interpretación por trabajador para confirmar. Ambigüedades quedan pendientes, sin aplicar automáticamente.
9. Cierre y consolidación de jornada: resumen por persona, horas decimales, pendientes, estado de registro personal (asistencia registrada | registro pendiente de completar | registro completo).
10. Comprobante de asistencia (entrada/salida): encabezado "TAREO EN OBRA — REGISTRO DE INGRESO/SALIDA", campos separados (Trabajador, Especialidad, Rango, Fecha, Ingreso programado, Captura fotográfica, Ingreso registrado para tareo, Tardanza, Estado, Evidencia). Botones: "Enviar por WhatsApp" (principal) y "Enviar por correo" (secundario). Botón "Reportar disconformidad" visible. Recorte individual, nunca la foto grupal.
   Ejemplo de salida: ingreso 05/12/2026 23:12; salida 06/12/2026 07:00; refrigerio: ninguno; tardanza 12 min; horas ordinarias 7 h 48 min = 7.80 h; horas extra registradas 0 h; total 7 h 48 min; acumulado semanal 37 h 48 min (30 h previas).
11. Reporte de disconformidad (vista del trabajador): motivos (hora de ingreso incorrecta; hora de salida incorrecta; tardanza incorrecta; refrigerio incorrecto; horas extra no registradas; total de horas incorrecto; evidencia fotográfica incorrecta; identidad incorrecta; otro), comentario libre, envío. No cambia horas automáticamente.
12. Panel de alertas y observaciones (encargado): lista de disconformidades con estados: Sin observaciones · Disconformidad reportada · En revisión · Registro corregido · Observación atendida.
13. Configuración de jornada: diurna lun–vie 07:30–17:00, refrigerio 12:00–13:00 (8.5 h efectivas, 42.5 h semana); sábado 07:30–13:00 (5.5 h, sin refrigerio); total 48.0 h. Nocturna modalidad A 22:00–06:00 y B 23:00–07:00, sin refrigerio, 8 h × 6 días = 48.0 h. Tolerancia ±5 min. Todo configurable.
14. Consolidado semanal (Excel en horas decimales): tabla por trabajador con Lun–Sáb y total; 15 min = 0.25, 7 h 48 min = 7.80 (nunca 7.48), 8 h 30 min = 8.50. Columnas clave: código, apellidos, nombres, documento, especialidad, rango, obra, fecha, programado/real/computable de entrada y salida, refrigerio, tardanza, ordinarias, extra, total, acumulado semanal, estado del registro personal, origen de evidencia, observaciones, ids de evidencia. Registro provisional aparece identificado.
15. Logo (ver tarea de logo).

## Reglas de diseño
- Botones grandes, campos independientes, textos cortos, indicadores de estado, menos escritura manual, legible en móvil.
- Estados visibles: confirmado · provisional · observado.
- Una CTA primaria por pantalla, abajo.
- Sin párrafos largos en comprobantes ni tarjetas.
- Coherencia visual entre app, correo, WhatsApp y reportes.
- Sin gradientes decorativos, sin emoji, sin tarjetas con borde izquierdo de color.
- Telegram: sin especificación todavía. No diseñar botones de Telegram; solo WhatsApp y correo.

## Principios que el diseño debe reflejar
Foto = evidencia principal; hora original nunca se modifica; tolerancia solo afecta el cómputo; un trabajador puede estar en varias obras; especialidad y rango son independientes; el provisional registra sin detener el tareo; el registro completo habilita el pago (la app no paga); horas extra = ejecución, sin aprobación; disconformidad genera alerta sin modificar horas; correcciones con trazabilidad; IA asiste, la verificación humana decide.
