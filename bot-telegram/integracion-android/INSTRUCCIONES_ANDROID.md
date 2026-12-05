# Guía rápida para el equipo Android — Conexión bidireccional con el Bot de Telegram

Con estos 4 pasos la app **Tareo en obra** envía automáticamente sus registros al bot de Telegram (para ver el resumen y editar por voz/texto con IA) y también puede descargar las ediciones hechas desde el bot. **No requiere agregar ninguna librería nueva a Gradle.**

---

## Paso 1: Permiso de internet en `AndroidManifest.xml`
En `app/src/main/AndroidManifest.xml`, dentro de `<manifest>` (arriba de `<application>`), agregar:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

*(Si van a probar contra `http://10.0.2.2:8000` en emulador sin HTTPS, agregar también `android:usesCleartextTraffic="true"` dentro de `<application ...>` solo para pruebas locales).*

---

## Paso 2: Copiar `SyncClient.kt` al módulo `:app`
Copiar el archivo `SyncClient.kt` de esta carpeta en:
```
app/src/main/java/dev/aron/tareo/data/SyncClient.kt
```

---

## Paso 3: Agregar botones en `CierreScreen.kt`
En `app/src/main/java/dev/aron/tareo/ui/pantallas/CierreScreen.kt`:

1. Agrega estos estados y alcance dentro de `CierreScreen`:
   ```kotlin
   val scope = rememberCoroutineScope()
   var mensajeSync by remember { mutableStateOf<String?>(null) }
   var estadoBot by remember { mutableStateOf<dev.aron.tareo.data.EstadoRemotoBot?>(null) }
   // Cambia esta URL por tu túnel público (Cloudflare/ngrok/Render) o 10.0.2.2:8000 en emulador:
   val syncBaseUrl = "http://10.0.2.2:8000"
   ```
2. Agrega un botón **"Sincronizar con Bot IA"** (envía `App -> Bot`):
   ```kotlin
   BotonSecundario(
       texto = "Sincronizar con Bot IA",
       habilitado = filas.isNotEmpty(),
       onClick = {
           scope.launch {
               mensajeSync = "Sincronizando..."
               val res = dev.aron.tareo.data.SyncClient.subirCierreAlBot(
                   baseUrl = syncBaseUrl,
                   fecha = vm.hoy.toString(),
                   filas = filas,
               )
               mensajeSync = res.fold(onSuccess = { it }, onFailure = { "Error: ${it.message}" })
           }
       },
   )
   ```
3. *(Opcional)* Agrega un botón **"Traer ediciones del Bot"** (lee `Bot -> App` para ver cambios dictados en Telegram):
   ```kotlin
   BotonSecundario(
       texto = "Traer ediciones del Bot",
       onClick = {
           scope.launch {
               val res = dev.aron.tareo.data.SyncClient.descargarEstadoDelBot(baseUrl = syncBaseUrl)
               res.onSuccess {
                   estadoBot = it
                   mensajeSync = "Bot R${it.revision} (${it.estadoCierre}) · ${it.incidenciasPendientes} incidencias pendientes"
               }.onFailure {
                   mensajeSync = "Error: ${it.message}"
               }
           }
       },
   )
   ```
4. Muestra `mensajeSync` en pantalla (por ejemplo con un `Text` debajo de los botones).

---

## Paso 4: Cómo levantar el puente en la PC o servidor
En la carpeta `bot-telegram/` (con el entorno virtual activado y `.env` configurado con `TELEGRAM_BOT_TOKEN`, `GEMINI_API_KEY` y `TELEGRAM_CHAT_ID`):

1. **Terminal 1 (Bot de Telegram):**
   ```powershell
   python telegram_bot.py
   ```
   *(Escribe `/chatid` en tu chat de Telegram para obtener el número y ponerlo en `TELEGRAM_CHAT_ID` dentro de `.env`).*

2. **Terminal 2 (API de sincronización):**
   ```powershell
   python api_sync.py
   ```
   - Verifica en el navegador: `http://localhost:8000/health`
   - Documentación interactiva automática: `http://localhost:8000/docs`

3. **Para conectar un celular físico por internet (sin estar en emulador):**
   Expón el puerto `8000` con un túnel gratuito (por ejemplo `cloudflared tunnel --url http://localhost:8000` o `ngrok http 8000`) y pega esa URL `https://...` en `syncBaseUrl`.
