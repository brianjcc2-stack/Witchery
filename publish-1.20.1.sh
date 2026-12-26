#!/bin/zsh
set -euo pipefail

cd "$(dirname "$0")"
ROOT_DIR="$(pwd)"
ADDON_DIR="$ROOT_DIR/witchery-expansion-1.20.1"
RELEASE_DIR="$ROOT_DIR/release-1.20.1"
SERVER_MODS_DIR="$ROOT_DIR/server-1.20.1/mods"

NO_PUSH=false
BUMP_PATCH=false
if [[ -f "$ROOT_DIR/.macmini-webhook.env" ]]; then
  set -a
  source "$ROOT_DIR/.macmini-webhook.env"
  set +a
fi
WEBHOOK_URL="${WITCHERY_WEBHOOK_URL:-}"
WEBHOOK_SECRET="${WITCHERY_WEBHOOK_SECRET:-}"
NOTES_MSG=""

while [[ $# -gt 0 ]]; do
  case "$1" in
    --no-push)
      NO_PUSH=true
      shift
      ;;
    --bump-patch)
      BUMP_PATCH=true
      shift
      ;;
    --webhook)
      WEBHOOK_URL="${2:-}"
      shift 2
      ;;
    --secret)
      WEBHOOK_SECRET="${2:-}"
      shift 2
      ;;
    *)
      NOTES_MSG="$1"
      shift
      ;;
  esac
done

# Locate Java 21 or 17 to run Gradle wrapper cleanly (Gradle toolchain uses JDK 17 for compilation)
if [[ -d "/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home" ]]; then
  export JAVA_HOME="/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home"
  export PATH="$JAVA_HOME/bin:$PATH"
fi

if [[ "$BUMP_PATCH" == "true" ]]; then
  python3 - "$ADDON_DIR/gradle.properties" <<'PY'
import re, sys
path = sys.argv[1]
text = open(path, encoding="utf-8").read()
m = re.search(r"^mod_version=(\d+)\.(\d+)\.(\d+)(.*)$", text, re.M)
if not m:
    raise SystemExit("Could not parse mod_version in gradle.properties")
major, minor, patch, suffix = m.group(1), m.group(2), int(m.group(3)) + 1, m.group(4)
new_ver = f"{major}.{minor}.{patch}{suffix}"
text = re.sub(r"^mod_version=.*$", f"mod_version={new_ver}", text, flags=re.M)
open(path, "w", encoding="utf-8").write(text)
print(f"🔼 Versión incrementada a: {new_ver}")
PY
fi

CURRENT_VER="$(grep '^mod_version=' "$ADDON_DIR/gradle.properties" | cut -d'=' -f2)"
export RELEASE_NOTES="${NOTES_MSG:-Actualización online Witchery Expansion v${CURRENT_VER}}"

echo "=================================================================="
echo " 1/4 Compilando Witchery Expansion 1.20.1 (v${CURRENT_VER})..."
echo "=================================================================="
(cd "$ADDON_DIR" && ./gradlew build --no-daemon)

echo ""
echo "=================================================================="
echo " 2/4 Verificando artefactos online en release-1.20.1/..."
echo "=================================================================="
cat "$RELEASE_DIR/witchery_expansion.sha256"
cat "$RELEASE_DIR/manifest.json"
ls -lh "$RELEASE_DIR/witchery_expansion-1.20.1-latest.jar"

# Sincronizar automáticamente con server-1.20.1/mods si existe localmente
if [[ -d "$SERVER_MODS_DIR" ]]; then
  echo ""
  echo "=================================================================="
  echo " 3/4 Sincronizando addon con server-1.20.1/mods/ local..."
  echo "=================================================================="
  find "$SERVER_MODS_DIR" -maxdepth 1 -name "witchery_expansion*.jar" ! -name "witchery_expansion-1.20.1-latest.jar" -delete
  cp -f "$RELEASE_DIR/witchery_expansion-1.20.1-latest.jar" "$SERVER_MODS_DIR/witchery_expansion-1.20.1-latest.jar"
  echo "✔ server-1.20.1/mods/witchery_expansion-1.20.1-latest.jar actualizado."
fi

if [[ "$NO_PUSH" == "true" ]]; then
  echo ""
  echo "✅ Compilación lista en release-1.20.1/ y server-1.20.1/mods/ (modo --no-push)."
  exit 0
fi

COMMIT_MSG="${NOTES_MSG:-chore(1.20.1): publish witchery_expansion v${CURRENT_VER} online update}"

echo ""
echo "=================================================================="
echo " 4/4 Publicando actualización online en GitHub..."
echo "=================================================================="
git add \
  "$RELEASE_DIR/witchery_expansion-1.20.1-latest.jar" \
  "$RELEASE_DIR/witchery_expansion.sha256" \
  "$RELEASE_DIR/manifest.json" \
  "$ADDON_DIR/gradle.properties"
git commit -m "$COMMIT_MSG" || echo "Sin cambios pendientes en release-1.20.1/"
git push

if [[ -n "$WEBHOOK_URL" ]]; then
  echo ""
  echo "🌐 Notificando webhook del servidor remoto: $WEBHOOK_URL"
  PAYLOAD="$(cat "$RELEASE_DIR/manifest.json")"
  if [[ -n "$WEBHOOK_SECRET" ]]; then
    SIG="sha256=$(printf '%s' "$PAYLOAD" | openssl dgst -sha256 -hmac "$WEBHOOK_SECRET" | awk '{print $NF}')"
    curl -fsSL -X POST "$WEBHOOK_URL" \
      -H "Content-Type: application/json" \
      -H "X-Witchery-Signature: $SIG" \
      -d "$PAYLOAD" && echo ""
  else
    curl -fsSL -X POST "$WEBHOOK_URL" \
      -H "Content-Type: application/json" \
      -d "$PAYLOAD" && echo ""
  fi
fi

echo ""
echo "✅ ¡Actualización online v${CURRENT_VER} publicada! El servidor y los clientes 1.20.1 la detectarán automáticamente."
