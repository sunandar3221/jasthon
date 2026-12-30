#!/usr/bin/env bash
set -euo pipefail

REPO="sunandar3221/jasthon"
VERSION="${JASTHON_VERSION:-latest}"

echo "=== Jasthon Installer ==="

# Detect platform
IS_TERMUX=0
if [ -n "${PREFIX:-}" ] && [[ "$PREFIX" == *"com.termux"* ]]; then
    PLATFORM="android-termux"
    IS_TERMUX=1
    INSTALL_LIB="$PREFIX/lib/jasthon"
    INSTALL_BIN="$PREFIX/bin"
elif [ "$(uname -s)" = "Darwin" ]; then
    PLATFORM="macos"
    INSTALL_LIB="${JASTHON_HOME:-$HOME/.jasthon}/lib"
    INSTALL_BIN="/usr/local/bin"
    if [ ! -w "$INSTALL_BIN" ]; then
        INSTALL_BIN="$HOME/.local/bin"
    fi
else
    PLATFORM="linux"
    INSTALL_LIB="${JASTHON_HOME:-$HOME/.jasthon}/lib"
    INSTALL_BIN="/usr/local/bin"
    if [ ! -w "$INSTALL_BIN" ]; then
        INSTALL_BIN="$HOME/.local/bin"
    fi
fi

echo "Platform terdeteksi: $PLATFORM"

# Check Java 21+
if ! command -v java >/dev/null 2>&1; then
    echo "ERROR: Java tidak ditemukan!"
    if [ "$IS_TERMUX" -eq 1 ]; then
        echo "Install di Termux: pkg update && pkg install openjdk-21 -y"
    elif [ "$PLATFORM" = "macos" ]; then
        echo "Install di macOS: brew install openjdk@21"
    else
        echo "Install di Ubuntu/Debian: sudo apt update && sudo apt install openjdk-21-jre -y"
    fi
    exit 1
fi

ARCHIVE="jasthon-${PLATFORM}.tar.gz"
if [ "$VERSION" = "latest" ]; then
    URL="https://github.com/${REPO}/releases/latest/download/${ARCHIVE}"
else
    URL="https://github.com/${REPO}/releases/download/${VERSION}/${ARCHIVE}"
fi

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

build_from_source() {
    if ! command -v javac >/dev/null 2>&1 || ! command -v jar >/dev/null 2>&1; then
        echo "ERROR: 'javac'/'jar' tidak ditemukan untuk build dari source."
        if [ "$PLATFORM" = "macos" ]; then
            echo "Install JDK 21 di macOS: brew install openjdk@21"
        elif [ "$IS_TERMUX" -eq 1 ]; then
            echo "Install JDK 21 di Termux: pkg update && pkg install openjdk-21 -y"
        else
            echo "Install JDK 21 di Ubuntu/Debian: sudo apt update && sudo apt install openjdk-21-jdk -y"
        fi
        exit 1
    fi
    echo "Membangun Jasthon langsung dari source code (${REPO}) ..."
    SRC_URL="https://github.com/${REPO}/archive/refs/heads/main.tar.gz"
    if [ "$VERSION" != "latest" ]; then
        SRC_URL="https://github.com/${REPO}/archive/refs/tags/${VERSION}.tar.gz"
    fi
    curl -fSL "$SRC_URL" -o "$TMP/src.tar.gz"
    mkdir -p "$TMP/src"
    tar -xzf "$TMP/src.tar.gz" -C "$TMP/src" --strip-components=1
    bash "$TMP/src/build.sh"
    cp "$TMP/src/build/jasthon.jar" "$INSTALL_LIB/jasthon.jar"
}

mkdir -p "$INSTALL_LIB" "$INSTALL_BIN"

if [ "$PLATFORM" = "macos" ]; then
    echo "macOS terdeteksi: membangun Jasthon secara otomatis dari source..."
    build_from_source
else
    echo "Mengunduh ${URL} ..."
    if curl -fSL "$URL" -o "$TMP/$ARCHIVE" 2>/dev/null; then
        tar -xzf "$TMP/$ARCHIVE" -C "$TMP"
        cp "$TMP/jasthon.jar" "$INSTALL_LIB/jasthon.jar"
    else
        echo "Release asset belum tersedia (mungkin masih proses build di GitHub Actions)."
        build_from_source
    fi
fi

cat > "$INSTALL_BIN/jasthon" <<EOF
#!/usr/bin/env bash
exec java -jar "${INSTALL_LIB}/jasthon.jar" "\$@"
EOF
chmod +x "$INSTALL_BIN/jasthon"

echo ""
echo "Berhasil memasang Jasthon ke: $INSTALL_BIN/jasthon"
"$INSTALL_BIN/jasthon" --version

if ! echo ":$PATH:" | grep -q ":$INSTALL_BIN:"; then
    echo ""
    echo "Catatan: Tambahkan baris ini ke ~/.bashrc atau ~/.zshrc Anda:"
    echo "  export PATH=\"$INSTALL_BIN:\$PATH\""
fi
