#!/bin/zsh
set -euo pipefail

cd "$(dirname "$0")"
ROOT_DIR="$(pwd)"
MACMINI_HOST="${MACMINI_HOST:-imac@100.78.62.79}"
MACMINI_DIR="${MACMINI_DIR:-/Users/imac/servicios/witchery-server-1.20.1}"
RESTART_DELAY="${1:-15}"

echo "=================================================================="
echo " 1/3 Compilando última versión de Witchery Expansion 1.20.1..."
echo "=================================================================="
./publish-1.20.1.sh --no-push "Deploy directo a Mac mini"

echo ""
echo "=================================================================="
echo " 2/3 Subiendo nuevo JAR a Mac mini ($MACMINI_HOST)..."
echo "=================================================================="
ssh -o BatchMode=yes "$MACMINI_HOST" "mkdir -p '$MACMINI_DIR/mods/.witchery_expansion_staged'"
scp -q "$ROOT_DIR/release-1.20.1/witchery_expansion-1.20.1-latest.jar" \
  "$MACMINI_HOST:$MACMINI_DIR/mods/.witchery_expansion_staged/witchery_expansion-1.20.1-latest.jar"
scp -q "$ROOT_DIR/release-1.20.1/witchery_expansion.sha256" \
  "$MACMINI_HOST:$MACMINI_DIR/mods/.witchery_expansion_staged/witchery_expansion.sha256"

echo ""
echo "=================================================================="
echo " 3/3 Aplicando actualización en caliente en el Mac mini..."
echo "=================================================================="
ssh -o BatchMode=yes "$MACMINI_HOST" "export PATH='$MACMINI_DIR/.python3/python/bin:\$PATH'; python3 - '$MACMINI_DIR' '$RESTART_DELAY' <<'PY'
import sys, os
from pathlib import Path
sdir = Path(sys.argv[1])
delay = int(sys.argv[2])
sys.path.insert(0, str(sdir))
import importlib.util
spec = importlib.util.spec_from_file_location('wh', str(sdir / 'webhook-updater.py'))
wh = importlib.util.module_from_spec(spec)
spec.loader.exec_module(wh)
props = wh.read_server_properties()
pw = props.get('rcon.password', '')
port = int(props.get('rcon.port', '25575'))
try:
    resp = wh.send_rcon_command('127.0.0.1', port, pw, f'witcheryexp update restart {delay}')
    print(f'✔ Servidor notificado vía RCON (reinicio limpio con save-all en {delay}s): {resp}')
except Exception as e:
    # Si el servidor estaba apagado, mover directamente a mods/
    staged = sdir / 'mods' / '.witchery_expansion_staged' / 'witchery_expansion-1.20.1-latest.jar'
    if staged.is_file():
        staged.replace(sdir / 'mods' / 'witchery_expansion-1.20.1-latest.jar')
    print(f'✔ JAR actualizado directamente en mods/ ({e}).')
PY"

echo ""
echo "✅ ¡Witchery Expansion desplegado en tu Mac mini ($MACMINI_HOST)!"
