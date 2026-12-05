# Guion de demo y checklist de QA · Turno nocturno CT-131

Este guion cubre el [issue #15](https://github.com/AronJustoC/ct-131-lastteam/issues/15) para Android. Usa la [especificación](../spec-actualizacion-tareo.md), la [arquitectura offline](../arquitectura/architecture-tareo-app.html) y el [canvas](../canvas/canvas.json). La tabla define el resultado esperado de la demo. La ejecución en Android queda pendiente de la base del [issue #2](https://github.com/AronJustoC/ct-131-lastteam/issues/2).

## Preparar la demo

- Abrir la variante `demoDebug` en Waydroid (Android 13, API 33) o en un dispositivo Android compatible. Probar sin conexión. Anotar compilación, dispositivo y API. Si el dispositivo carece de cámara o reconocedor, registrar esa prueba física como pendiente y ejecutar las variantes de imagen de prueba o entrada manual.
- Usar la obra **Tai Loy**, modalidad B, del **05/12/2026 a las 23:00** al **06/12/2026 a las 07:00**, hora de Lima. Configurar tolerancia de ±5 min y jornada sin refrigerio programado. Los descuentos de la tabla corresponden a excepciones individuales confirmadas.
- Preparar seis identidades ficticias. Ana, Luis, César y Marco ya tienen ficha. Carla completa su ficha durante el guion. Rosa entra como provisional. Usar identificadores, contactos y fotos sintéticos de la variante demo y dejar desactivado el envío real.
- Preparar 30 h ordinarias previas para Ana dentro de la semana de referencia y 0 h previas para las demás personas. La base recién reiniciada debe estar lista para registrar el turno. Usar el reloj o las marcas de prueba de la variante demo para reproducir las fechas y horas de la tabla.
- Para Ana se toma el ejemplo de salida de la especificación y del [comprobante](../canvas/Comprobante-whatsapp.dc.html). El [resumen visual](../canvas/Resumen-turno.dc.html) muestra otro ejemplo para ella. Las otras cinco filas conservan las marcas y descuentos de ese resumen.

## Guion manual

| Paso | Acción | Qué debe verse |
| --- | --- | --- |
| 1 | Seleccionar Tai Loy. Abrir **Configuración de jornada**, elegir nocturna B y guardar. | Aparecen 23:00–07:00, sin refrigerio programado y tolerancia de 5 min. La salida pertenece al día siguiente. |
| 2 | Registrar a Carla con los datos ficticios. Continuar a **Información laboral** y guardar su ficha. | Nombres y apellidos son campos separados. La ficha guarda especialidad y rango. La obra se vincula al registrar asistencia. |
| 3 | A las 23:00, capturar ingreso de Carla, César, Marco y Rosa. Confirmar las tres identidades registradas. Usar **Registro provisional** para Rosa. A las 23:12, capturar ingreso de Ana y Luis y confirmar sus identidades. | La foto queda asociada a cada movimiento y persona. Ana y Luis conservan la hora real de las 23:12. Rosa acumula asistencia y figura como «Registro provisional — pendiente de completar». |
| 4 | Abrir **Verificación de EPP e indumentaria** y revisar el recorte individual. Dejar un elemento pendiente de verificación manual. | Se distinguen casco, prenda de manga larga y calzado. La detección pendiente conserva su estado y las horas de asistencia se mantienen. |
| 5 | Capturar las salidas del 06/12 a las 05:30 (Marco), 07:00 (Ana, Luis y Rosa) y 09:00 (Carla y César). Abrir una evidencia de ingreso y una de salida. | La foto final, de hasta 1 MB, lleva obra, fecha, hora real, movimiento, responsable e ID dentro de la imagen. La app muestra por separado hora programada, real y computable. Las salidas tienen fecha 06/12. |
| 6 | En **Registro de excepciones**, dictar o escribir «Luis tuvo solamente veinte minutos de refrigerio». Confirmar esa interpretación. Confirmar 45 min de refrigerio para Carla, César, Marco y Rosa y 2 h extra para Carla y César. | La app presenta cada propuesta por persona y conserva el texto original. Los descuentos y extras confirmados aparecen en el resumen. Ana mantiene refrigerio y extra en cero. |
| 7 | Abrir el **Comprobante de asistencia** de salida de Ana y revisar la vista previa del PNG al compartir por correo. Cancelar antes de enviar. Después abrir el comprobante de Luis, cuya ficha de demo no tiene WhatsApp verificado. | El comprobante muestra ingreso 05/12 a las 23:12, salida 06/12 a las 07:00, tardanza de 12 min, 7 h 48 min y recorte individual. La vista previa conserva el recorte individual. En la ficha de Luis, WhatsApp queda deshabilitado con su aviso. |
| 8 | Desde el comprobante, elegir **Reportar disconformidad**, seleccionar un motivo y enviar el reporte. Desde el rol encargado, filtrar por estado y pasar la alerta a **En revisión**. | Aparece una alerta vinculada al registro. El panel registra quién cambió el estado y cuándo. Las marcas y totales de Ana conservan sus valores. |
| 9 | Abrir **Cierre y consolidación de jornada**, revisar el resumen y cerrar. Abrir el consolidado y exportar Excel. | Las seis personas están incluidas y Rosa conserva su estado provisional. El archivo abre sin reparación en Excel y LibreOffice y coincide con la tabla de este guion. |
| 10 | Cerrar y volver a abrir la app sin conexión. Revisar las marcas, la alerta y el comprobante. | Continúan disponibles los registros locales y sus evidencias asociadas. |

## Excel esperado

La entrada programada para todas las filas es **05/12/2026 23:00** y la salida programada es **06/12/2026 07:00**. En la salida de Carla y César se conserva la marca real de las 09:00 y se computan las ordinarias hasta las 07:00. En las demás marcas, la hora real coincide con la computable. Los descuentos se imputan a la franja ordinaria. Las horas extra indicadas corresponden al tiempo ejecutado y confirmado para Carla y César.

| Persona | Entrada real 05/12 | Salida real 06/12 | Refrigerio min | Tardanza min | Ordinarias h | Extra h | Total min | Total h | Acumulado h | Estado de ficha |
| --- | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| Ana | 23:12 | 07:00 | 0 | 12 | 7.80 | 0.00 | 468 | 7.80 | 37.80 | Completo |
| Luis | 23:12 | 07:00 | 20 | 12 | 7.47 | 0.00 | 448 | 7.47 | 7.47 | Completo |
| Carla | 23:00 | 09:00 | 45 | 0 | 7.25 | 2.00 | 555 | 9.25 | 9.25 | Completo |
| César | 23:00 | 09:00 | 45 | 0 | 7.25 | 2.00 | 555 | 9.25 | 9.25 | Completo |
| Marco | 23:00 | 05:30 | 45 | 0 | 5.75 | 0.00 | 345 | 5.75 | 5.75 | Completo |
| Rosa | 23:00 | 07:00 | 45 | 0 | 7.25 | 0.00 | 435 | 7.25 | 7.25 | Provisional |

- Calcular con minutos y aplicar el formato de dos decimales al resultado final. Luis tiene 448 min, equivalentes a 7.4666… h, y se muestra como 7.47. Ana tiene 468 min, equivalentes a 7.80 h, y sus 30 h previas elevan el acumulado a 37.80 h. Las celdas de horas deben poder sumarse como números. `Total min` es un control de QA y no un requisito adicional del archivo.
- Revisar en el XLSX código, apellidos, nombres, documento de prueba, especialidad, rango, obra, fecha, entrada y salida programadas/reales/computables, refrigerio, tardanza, horas ordinarias, extra, total, acumulado semanal, estado del registro, origen de evidencia, observaciones e IDs de evidencia. Comparar los IDs con las fotos capturadas y las observaciones exportadas con el registro de origen. [Alcance del exportador](https://github.com/AronJustoC/ct-131-lastteam/issues/7)
- Verificar las marcas con fecha completa para evitar interpretar un cruce de medianoche como duración negativa. La fila del turno del sábado 05/12 conserva su salida del domingo 06/12 y el acumulado esperado de la semana de referencia.

## Checklist por pantalla

Verificar en todas las pantallas la paleta del canvas (navy `#12233A`, amarillo `#FFD050`, verde azulado `#0F6B63` y fondo `#F4F6F9`), tipografía Inter, textos legibles y una acción principal al pie. Registrar por fila **OK**, **Falla** o **Bloqueada**, con captura o evidencia cuando corresponda.

| Pantalla de referencia | Texto, estados y orden de acciones que deben revisarse |
| --- | --- |
| [Registro de personal](../canvas/Main.dc.html) | Apellidos y nombres separados, tipo y número de documento, casilla para copiar el celular a WhatsApp y tres vistas de foto. «Continuar a información laboral» al pie. |
| [Información laboral](../canvas/Informacion-laboral.dc.html) | Especialidad y rango se eligen por separado. «Guardar ficha» al pie. |
| [Configuración de jornada](../canvas/Configuracion-jornada.dc.html) | Modalidades A y B, refrigerio y tolerancia visibles. «Guardar configuración» al pie. |
| [Ingreso](../canvas/Capturar-ingreso.dc.html) y [salida](../canvas/Captura-salida.dc.html) | Movimiento correcto, evidencia visible y horas programada, real y computable diferenciadas. Acción de captura correspondiente al pie. |
| [Identificación del personal](../canvas/Confirmar-identidad.dc.html) | Sugerencia, búsqueda manual, WhatsApp enmascarado o aviso de falta de verificación, acceso al provisional y confirmación humana. |
| [Registro provisional](../canvas/Ingreso-excepcional.dc.html) | Estado pendiente visible junto con los campos mínimos. «Registrar y continuar tareo» al pie. |
| [EPP](../canvas/Verificacion-EPP.dc.html) | Estados Detectado, No detectado, Pendiente de verificación manual e Incumplimiento confirmado. Decisión individual y «Confirmar verificación». |
| [Registro de excepciones](../canvas/Dictado-turno.dc.html) | Texto editable, «Dictar», interpretación por trabajador y estado «Pendiente» ante ambigüedad. Confirmación visible al pie. |
| [Comprobante](../canvas/Comprobante-whatsapp.dc.html) | Encabezado con movimiento, recorte individual y cifras del registro. Correo y reporte visibles, WhatsApp como acción principal. |
| [Disconformidad](../canvas/Reporte-disconformidad.dc.html) | Los nueve motivos en el orden del canvas, comentario, aviso sobre la alerta y «Enviar reporte». |
| [Panel de alertas](../canvas/Panel-alertas.dc.html) | Sin observaciones, Disconformidad reportada, En revisión, Registro corregido y Observación atendida. Filtro, fecha descendente y «Revisar disconformidad». |
| [Revisión de incidencia](../canvas/Revision-incidencia.dc.html) | Valor previo, valor vigente, responsable, evidencia y motivo. Revisar las opciones «Confirmar corrección» y «Mantener registro» antes de «Guardar revisión». |
| [Cierre](../canvas/Cierre-jornada.dc.html) | Horas decimales por persona, pendientes visibles y «Cerrar y consolidar». |
| [Resumen](../canvas/Resumen-turno.dc.html) y [consolidado](../canvas/Consolidado-semanal.dc.html) | Fechas, totales y estado provisional visibles. «Descargar Excel» en resumen y «Exportar Excel» en consolidado. |

## Pruebas complementarias

Ejecutar estas variantes en una sesión de prueba separada del Excel de referencia.

- **Cámara y tolerancia.** Denegar permiso y verificar el mensaje. Concederlo, capturar en retrato y paisaje y abrir el JPEG definitivo para inspeccionar orientación, recorte y marca incrustada. En una entrada programada a las 23:00 y capturada a las 23:04, comprobar que JPEG y Room conservan 23:04 y que la pantalla muestra 23:00 como computable.
- **Dictado y ambigüedad.** Probar los enunciados de la especificación sobre Luis (30 min), Marco (15:00) y César y José (2 h extra). En una lista auxiliar con dos José ficticios, confirmar únicamente la interpretación de César. Comprobar que José queda pendiente y que una frase sin persona reconocible no genera una asistencia nueva. Comprobar el intento en es-PE y la alternativa es-ES si ese idioma no está disponible. Repetir por teclado si falla el micrófono o el reconocedor.
- **Disconformidad y cierre.** Probar comentarios de 300 y 301 caracteres, verificar orden descendente creando dos alertas en momentos distintos y comparar los totales antes y después de reportar. Dejar un ingreso abierto y verificar el mensaje de bloqueo del cierre. Registrar su salida y volver a intentar.
- **Reinicio.** Con el APK instalado, ejecutar `./scripts/reset-demo.sh` y medir dos ejecuciones independientes en `demoDebug` con la app ya instalada. Cronometrar desde la invocación hasta que el estado inicial pueda consultarse. Registrar duración, cantidad de fichas, horas previas y ausencia de las marcas y alertas de la corrida anterior. Cada ejecución debe tardar menos de 5 s y restaurar el mismo estado. Verificar que el reinicio de datos demo solo esté disponible en la variante de prueba.

## Evidencia de ejecución

Registrar compilación y commit, dispositivo y API, fecha, resultado de cada paso y enlace a su evidencia. Adjuntar capturas del turno, el JPEG y PNG de prueba, el XLSX exportado y ambas mediciones de reinicio. El guion y la tabla están listos para revisión. El reinicio de la variante demo restaura cuatro fichas iniciales y las 30 h previas de Ana. La ejecución del guion, las mediciones del reinicio y el cotejo del XLSX se hacen con un dispositivo Android y la exportación del issue #7.
