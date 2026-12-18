#!/usr/bin/env bash
# 免 root 路径：用 LSPatch CLI 把 NoHome 嵌进目标桌面 APK（合并包 / 注入模式）
set -euo pipefail

ROOT=$(cd "$(dirname "$0")" && pwd)
TARGET=${1:?用法: ./patch.sh <目标桌面.apk> [输出目录]}
OUT=${2:-$ROOT/dist/patched}
PKG="io.github.elegantgeek.nohome"

fail() { echo "FAIL: $*" >&2; exit 1; }

if [[ -n "${MODULE_APK:-}" ]]; then
  MODULE=$MODULE_APK
else
  VERSION_NAME=$(sed -n 's/^versionName=//p' "$ROOT/version.properties" | tr -d '\r')
  MODULE=$ROOT/dist/nohome-$VERSION_NAME.apk
fi
JAR=${LSPATCH_JAR:-$ROOT/tools/lspatch.jar}

# LSPatch v0.6 的 class 文件是 Java 17（major 61），Java 11 会直接 UnsupportedClassVersionError
pick_java() {
  local c v
  for c in "${JAVA_HOME:+$JAVA_HOME/bin/java}" \
           "/home/user/jdk-17.0.13+11/bin/java" \
           "$(command -v java 2>/dev/null || true)"; do
    [[ -n "$c" && -x "$c" ]] || continue
    v=$("$c" -version 2>&1 | awk -F'"' '/version/ {print $2}' | cut -d. -f1 || true)
    if [[ "$v" =~ ^[0-9]+$ ]] && (( v >= 17 )); then
      printf '%s\n' "$c"
      return 0
    fi
  done
  return 1
}

JAVA=$(pick_java) || fail "LSPatch CLI 需要 Java 17；请设置 JAVA_HOME 或安装 JDK 17"

# 下载源固定到单个 Release 资产，并逐字节校验：该 JAR 会在目标桌面进程内执行，
# 不做校验等于把供应链口子交给任何能改写下载链路的人。
LSPATCH_URL="https://github.com/LSPosed/LSPatch/releases/download/v0.6/jar-v0.6-398-release.jar"
LSPATCH_SHA256="c179d884cb5dda151d6066320a2cf3658b4c15160306a0af2bd4c71faf6c3540"

if [[ ! -f $JAR ]]; then
  mkdir -p "$(dirname "$JAR")"
  echo "下载 LSPatch CLI..."
  curl -L --fail --retry 3 -o "$JAR" "$LSPATCH_URL"
fi

[[ -f $JAR ]] || fail "LSPatch JAR 不存在: $JAR"
ACTUAL_SHA256=$(sha256sum "$JAR" | awk '{print $1}')
if [[ "$ACTUAL_SHA256" != "$LSPATCH_SHA256" ]]; then
  rm -f "$JAR"
  fail "LSPatch JAR 校验失败（期望 $LSPATCH_SHA256，实际 $ACTUAL_SHA256），已删除，请重试或手动放到 $JAR"
fi
echo "OK: LSPatch JAR SHA-256 校验通过"
[[ -f $MODULE ]] || fail "缺少模块 APK: $MODULE"
[[ -f $TARGET ]] || fail "缺少目标 APK: $TARGET"
mkdir -p "$OUT"

"$JAVA" -jar "$JAR" "$TARGET" -m "$MODULE" -o "$OUT" -f

PATCHED=$(ls -t "$OUT"/*-lspatched.apk 2>/dev/null | head -1 || true)
[[ -n $PATCHED ]] || fail "未找到 LSPatch 输出 *-lspatched.apk"

# 注入后的模块必须与源 APK 字节一致，否则就是打补丁时嵌错了文件
EMBED=$(mktemp)
trap 'rm -f "$EMBED"' EXIT
unzip -p "$PATCHED" "assets/lspatch/modules/$PKG.apk" > "$EMBED" || fail "补丁包内缺少模块 $PKG.apk"
cmp -s "$MODULE" "$EMBED" || fail "补丁包内模块与源 APK 不一致: $MODULE"
echo "OK: 嵌入模块与源 APK 字节一致"
echo "输出: $PATCHED"
