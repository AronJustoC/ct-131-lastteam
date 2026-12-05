#!/usr/bin/env bash
set -euo pipefail

adb_bin="${ADB:-adb}"
paquete=dev.aron.tareo.demo
receptor=dev.aron.tareo.demo.ReinicioDemoReceiver

if ! "$adb_bin" shell pm path "$paquete" | grep -q '^package:'; then
    echo 'Instala la variante demoDebug antes de ejecutar el reinicio.' >&2
    exit 1
fi

resultado=$("$adb_bin" shell am broadcast --receiver-foreground \
    -n "$paquete/$receptor" -a dev.aron.tareo.demo.REINICIAR)
if ! grep -q 'Broadcast completed: result=-1' <<< "$resultado"; then
    printf '%s\n' "$resultado" >&2
    echo 'No se pudo restaurar la base de la demo.' >&2
    exit 1
fi
echo 'Datos de la demo restaurados.'
