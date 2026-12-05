<p align="center"><img src="https://raw.githubusercontent.com/AECODE-ConstruThon/correo-assets/main/encabezado-construthon.jpg" alt="ConstruThon: un edificio dibujado con letras y símbolos de código" width="100%"></p>

# Tareo en obra

> **ConstruThon 2026** · Equipo **CT-131**
> Aplicación Android para registrar y verificar la asistencia de personal en obra.

## Antes de entregar

- [ ] La solución abre y completa su caso de uso principal **sin errores** (bases, art. 6.5).
- [ ] Hay un enlace o canal para probarla (enlace, bot de Telegram o WhatsApp, formulario u otro) y **seguirá disponible hasta el final del Demo Day** (6.2 y 6.4).
- [ ] Agregué como miembro de este repositorio la cuenta de AECODE que indica el correo de habilitación (6.3).
- [ ] No hay claves, contraseñas ni datos personales en el repositorio **ni en su historial** (7.5).
- [ ] Usé solo datos de prueba o públicos (2.7).
- [ ] Declaré la IA que usé y los componentes reutilizados (secciones 3 y 5).
- [ ] Envié el formulario de entrega con el enlace de este repositorio.

## 1. Problema e impacto

El equipo de obra registra ingresos y salidas en campo. Los apuntes dispersos dificultan verificar una marca y pueden perder la diferencia entre la hora observada y la hora usada para calcular el turno. Tareo en obra vincula cada marca a su evidencia fotográfica y conserva su hora real cuando se aplica la tolerancia del turno. El personal puede reportar discrepancias y el encargado revisa las alertas con un historial de cambios.

## 2. Cómo probar la solución

1. Instala el APK de depuración en un dispositivo Android con cámara. Registra o selecciona un trabajador ficticio y abre la captura de ingreso.
2. Indica la obra, abre la cámara, concede el permiso y encuadra a una sola persona. Dispara y revisa las horas programada, real y computable. Prueba la previsualización en retrato y paisaje.
3. Guarda la marca y usa la misma ficha para registrar una salida. Comprueba que el registro aparece en el cierre. La aplicación conserva la evidencia dentro de su almacenamiento privado.

4. Abre **Registro de excepciones**, dicta o escribe una excepción y revisa la interpretación de cada trabajador antes de confirmar.
5. Desde el cierre abre **Reportar disconformidad** para una asistencia. Comprueba en **Panel de alertas y observaciones** que el estado y su historial se guardan junto con el registro original.

Compila con JDK 17 y Android SDK 37 mediante `./gradlew :app:assembleDemoDebug`. Instala el APK demo en un dispositivo Android y ejecuta `./scripts/reset-demo.sh` desde Bash con `adb` disponible. El [guion del turno nocturno](docs/qa/demo-turno-nocturno.md) contiene el checklist y los resultados esperados. Usa `./gradlew :app:connectedDemoDebugAndroidTest` para las pruebas instrumentadas con un dispositivo conectado.

## 3. Uso de IA

| Herramienta | Uso | Dónde corre |
|---|---|---|
| Codex con Sol | Orquestación, captura de evidencia, parser e integración | Apoyo al desarrollo |
| Codex con Luna | Pantallas de disconformidades y dictado, guion y QA | Apoyo al desarrollo |
| SpeechRecognizer de Android | Convierte voz en texto cuando el dispositivo ofrece el servicio | Proveedor de reconocimiento del dispositivo |

La persona selecciona al trabajador, revisa la foto y confirma la marca. Un parser local propone ajustes a partir del texto. El encargado confirma cada propuesta aplicable y puede revisar las ambigüedades antes de corregir el texto.

## 4. Viabilidad

La captura y el almacenamiento operan sin conexión ni costo por llamada. Se requiere cámara disponible y permiso de Android. El registro usa el reloj del dispositivo. La identificación del trabajador usa el flujo del #5. El operador encuadra a una sola persona e indica el responsable que se graba en la evidencia. El recorte automático queda disponible para cuando el flujo de identidad proporcione una región. El dictado depende del servicio del dispositivo y tiene entrada manual. El cierre disponible genera CSV. El XLSX del #7 y el comprobante del #8 están pendientes de integración. Un piloto necesita validar el reloj, los permisos y los flujos con su hardware.

## 5. Componentes reutilizados y licencias

| Componente | Origen y licencia | Existía antes del reto |
|---|---|---|
| AndroidX Compose, Room y Lifecycle | AndroidX, Apache 2.0 | Sí |
| AndroidX CameraX 1.4.2 | [AndroidX CameraX](https://developer.android.com/jetpack/androidx/releases/camera), Apache 2.0 | Sí |
| AndroidX Test y JUnit 4 | AndroidX Test, Apache 2.0. JUnit 4, EPL 1.0 | Sí |
| Hilt y Coroutines | Google y Kotlin, Apache 2.0 | Sí |

## 6. Equipo

| Nombre | Rol |
|---|---|
| _Nombre y apellido_ | _Qué hizo_ |

## 7. Demo (opcional)

_Enlace a un video de hasta 3 minutos._
