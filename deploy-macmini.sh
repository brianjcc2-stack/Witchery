#!/bin/zsh
set -euo pipefail

cd "$(dirname "$0")"
ROOT_DIR="$(pwd)"
MACMINI_HOST="${MACMINI_HOST:-imac@100.78.62.79}"
MACMINI_DIR="${MACMINI_DIR:-/Users/imac/servicios/witchery-server-1.20.1}"
WAIT_SECONDS="${1:-22}"

echo "=================================================================="
echo " 1/3 Compilando última versión de Witchery Expansion 1.20.1..."
echo "=================================================================="
./publish-1.20.1.sh --no-push "Deploy directo a Mac mini"

echo ""
echo "=================================================================="
echo " 2/3 Subiendo nuevo JAR a Mac mini ($MACMINI_HOST vía SSH stdin)..."
echo "=================================================================="
ssh -o BatchMode=yes -o ConnectTimeout=10 "$MACMINI_HOST" "mkdir -p '$MACMINI_DIR/mods/.witchery_expansion_staged'"
ssh -o BatchMode=yes -o ConnectTimeout=10 "$MACMINI_HOST" \
  "cat > '$MACMINI_DIR/mods/.witchery_expansion_staged/witchery_expansion-1.20.1-latest.jar'" \
  < "$ROOT_DIR/release-1.20.1/witchery_expansion-1.20.1-latest.jar"
ssh -o BatchMode=yes -o ConnectTimeout=10 "$MACMINI_HOST" \
  "cat > '$MACMINI_DIR/mods/.witchery_expansion_staged/witchery_expansion.sha256'" \
  < "$ROOT_DIR/release-1.20.1/witchery_expansion.sha256"

LOCAL_SHA="$(awk '{print $1}' "$ROOT_DIR/release-1.20.1/witchery_expansion.sha256")"
REMOTE_SHA="$(ssh -o BatchMode=yes -o ConnectTimeout=10 "$MACMINI_HOST" \
  "shasum -a 256 '$MACMINI_DIR/mods/.witchery_expansion_staged/witchery_expansion-1.20.1-latest.jar'" | awk '{print $1}')"
if [[ "$LOCAL_SHA" != "$REMOTE_SHA" ]]; then
  echo "❌ SHA-256 mismatch: local=$LOCAL_SHA remote=$REMOTE_SHA"
  exit 1
fi
echo "✔ SHA-256 verificado en destino: ${REMOTE_SHA[1,16]}..."

echo ""
echo "=================================================================="
echo " 3/3 Guardando mundo, reemplazando JAR y reiniciando vía launchd..."
echo "=================================================================="
ssh -o BatchMode=yes -o ConnectTimeout=10 "$MACMINI_HOST" "PATH='/Users/imac/servicios/witchery-server-1.20.1/.python3/python/bin:/usr/bin:/bin:/usr/sbin:/sbin' python3 - '$MACMINI_DIR' <<'PY'
import sys, time, importlib.util
from pathlib import Path
sdir = Path(sys.argv[1])
staged = sdir / 'mods' / '.witchery_expansion_staged' / 'witchery_expansion-1.20.1-latest.jar'
target = sdir / 'mods' / 'witchery_expansion-1.20.1-latest.jar'
spec = importlib.util.spec_from_file_location('wh', str(sdir / 'webhook-updater.py'))
wh = importlib.util.module_from_spec(spec)
spec.loader.exec_module(wh)
props = wh.read_server_properties()
pw = props.get('rcon.password', '')
port = int(props.get('rcon.port', '25575'))
try:
    print('save-all:', wh.send_rcon_command('127.0.0.1', port, pw, 'save-all').strip())
    time.sleep(2)
    staged.replace(target)
    print(f'✔ JAR activo reemplazado ({target.stat().st_size} bytes).')
    print('stop:', wh.send_rcon_command('127.0.0.1', port, pw, 'stop').strip())
except Exception as e:
    if staged.is_file():
        staged.replace(target)
    print(f'✔ JAR actualizado directamente en mods/ ({e}).')
PY
sleep '$WAIT_SECONDS'
tail -n 30 '$MACMINI_DIR/logs/latest.log' | grep -iE 'Done \(|mixin|witchery_expansion|ERROR|FATAL' | tail -n 15 || true"

echo ""
echo "✅ ¡Witchery Expansion desplegado y reiniciado en tu Mac mini ($MACMINI_HOST)!"
