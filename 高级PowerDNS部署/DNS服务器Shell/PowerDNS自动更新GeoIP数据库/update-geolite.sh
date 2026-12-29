#!/usr/bin/env bash
set -euo pipefail

# ========== 可配置项 ==========
TARGET_DIR="/data/PDNS-50/GeoIP"          # 本地 mmdb 存放目录
RECORD_FILE="${TARGET_DIR}/.geolite-version"  # 版本记录文件
SENDKEY="<Server酱Key>"           # 替换为你的 Server 酱 SendKey
REPO="P3TERX/GeoLite.mmdb"
PDNS_NAME="pdns-50" # PowerDNS 容器名
# ==============================

LOCK_FILE="/tmp/geolite-updater.lock"
TMP_DIR=""

log() { echo "[$(date '+%F %T')] $*"; }

cleanup() {
    [[ -n "$TMP_DIR" && -d "$TMP_DIR" ]] && rm -rf "$TMP_DIR"
}
trap cleanup EXIT

# ---------- 消息推送 ----------
notify() {
    local title="$1" desp="$2"
    curl -sS -X POST "https://sctapi.ftqq.com/${SENDKEY}.send" \
        --data-urlencode "title=${title}" \
        --data-urlencode "desp=${desp}" >/dev/null 2>&1 \
        || log "推送失败（不影响主流程）"
}

fail() {
    local msg="$1"
    log "错误：$msg"
    notify "GeoLite 更新失败" "仓库：${REPO}
时间：$(date '+%F %T')
错误：${msg}
主机：$(hostname)"
    exit 1
}

# ---------- 防止重叠执行 ----------
exec 200>"$LOCK_FILE"
flock -n 200 || { log "上一次任务仍在运行，跳过本次"; exit 0; }

mkdir -p "$TARGET_DIR"

# ---------- 1. 获取最新版本 tag（解析 HTTP 重定向）----------
LATEST_URL="https://github.com/${REPO}/releases/latest"
REDIRECT_URL=$(curl -fsSLI -o /dev/null -w '%{url_effective}' "$LATEST_URL" 2>/dev/null) \
    || fail "无法访问 ${LATEST_URL}（网络或 GitHub 不可达）"

LATEST_TAG=$(printf '%s' "$REDIRECT_URL" | sed -n 's|.*/releases/tag/||p')

if [[ -z "$LATEST_TAG" ]]; then
    fail "未能从重定向地址解析出版本 tag。重定向结果：${REDIRECT_URL}"
fi

log "最新版本 tag：${LATEST_TAG}"

# ---------- 2. 与本地记录比对 ----------
if [[ -f "$RECORD_FILE" ]]; then
    LOCAL_TAG=$(grep '^TAG=' "$RECORD_FILE" 2>/dev/null | cut -d= -f2- || true)
else
    LOCAL_TAG=""
fi

if [[ "$LOCAL_TAG" == "$LATEST_TAG" ]]; then
    log "本地已是 ${LATEST_TAG}，无需更新"
    exit 0
fi

log "本地版本：${LOCAL_TAG:-无}，开始更新到 ${LATEST_TAG}"

# ---------- 3. 下载到临时目录并校验 ----------
TMP_DIR=$(mktemp -d /tmp/geolite-update.XXXXXX) || fail "无法创建临时目录"

FILES=("GeoLite2-Country.mmdb" "GeoLite2-City.mmdb" "GeoLite2-ASN.mmdb")
declare -A FILE_HASH

for f in "${FILES[@]}"; do
    url="https://github.com/${REPO}/releases/download/${LATEST_TAG}/${f}"
    tmp_path="${TMP_DIR}/${f}"

    log "下载 ${f} ..."
    curl -fL --retry 3 --retry-delay 5 --connect-timeout 20 \
        -o "$tmp_path" "$url" \
        || fail "下载失败：${url}"

    # 基本有效性检查：文件存在且大小大于 1MB
    if [[ ! -s "$tmp_path" ]]; then
        fail "下载的文件为空：${f}"
    fi
    size=$(stat -c%s "$tmp_path")
    if (( size < 1048576 )); then
        fail "下载的文件过小（${size} 字节），疑似异常：${f}"
    fi

    FILE_HASH["$f"]=$(sha256sum "$tmp_path" | awk '{print $1}')
    log "${f} 下载完成（${size} 字节，SHA256: ${FILE_HASH[$f]:0:16}...）"
done

# ---------- 4. 原子替换 ----------
BACKUP_DIR="${TARGET_DIR}/.backup-${LOCAL_TAG:-none}"
mkdir -p "$BACKUP_DIR"

for f in "${FILES[@]}"; do
    if [[ -f "${TARGET_DIR}/${f}" ]]; then
        cp -a "${TARGET_DIR}/${f}" "${BACKUP_DIR}/${f}" \
            || fail "备份旧文件失败：${f}"
    fi
done

for f in "${FILES[@]}"; do
    mv -f "${TMP_DIR}/${f}" "${TARGET_DIR}/${f}" \
        || fail "替换文件失败：${f}"
done

# ---------- 5. 写入版本记录 ----------
{
    printf 'TAG=%s\n' "$LATEST_TAG"
    printf 'UPDATED_AT=%s\n' "$(date -Iseconds)"
    printf 'UPDATED_BY=%s\n' "$(hostname)"
    for f in "${FILES[@]}"; do
        printf 'SHA256_%s=%s\n' "$f" "${FILE_HASH[$f]}"
    done
} > "$RECORD_FILE.tmp" && mv -f "$RECORD_FILE.tmp" "$RECORD_FILE" \
    || fail "写入版本记录文件失败"

log "更新完成：${LOCAL_TAG:-无} → ${LATEST_TAG}"
docker exec "$PDNS_NAME" pdns_control reload

# 清理旧备份（保留最近 3 份）
ls -dt "${TARGET_DIR}"/.backup-* 2>/dev/null | tail -n +4 | xargs -r rm -rf