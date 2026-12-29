#!/bin/bash
###############################################################################
# MySQL 主从复制监控 + 自动重配 + Server酱推送
# 适用: Debian 12 + Docker + cron
###############################################################################

# ============================ 配置区（按需修改）============================
# 从库容器
CONTAINER_NAME="mysql-slave"
MYSQL_USER="root"
MYSQL_PASSWORD="<MySQL从机root密码>"

# 主库连接参数（自动重配时使用）
MASTER_HOST="<MySQL主机IP>"
MASTER_PORT="3306"
MASTER_USER="repl"
MASTER_PASSWORD="<MySQL主从复制密码>"
MASTER_AUTO_POSITION="1"        # 使用 GTID 时必须为 1

# Server酱
SENDKEY="<Server酱Key>"
ENABLE_NOTIFY="1"               # 1=开启推送, 0=关闭

# 行为参数
WAIT_SECONDS="10"               # START SLAVE 后等待再复查的秒数
LOG_FILE="/Shell/mysql_repl_monitor.log"
LOCK_FILE="/Shell/mysql_repl_monitor.lock"

# 保证 cron 环境下能找到命令
export PATH="/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
# ==========================================================================

# ---------------------------- 工具函数 ------------------------------------
log() { echo "$(date '+%Y-%m-%d %H:%M:%S') - $*" >> "$LOG_FILE"; }

# 从 SHOW SLAVE STATUS\G 的输出中提取字段
get_field() {
    echo "$1" | sed -n "s/^[[:space:]]*$2:[[:space:]]*//p" | head -1 | sed 's/[[:space:]]*$//'
}

# 获取从库复制状态（整体输出）
get_status() {
    docker exec "$CONTAINER_NAME" \
        mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" -e "SHOW SLAVE STATUS\G" 2>/dev/null
}

# 健康判断: IO 与 SQL 线程都为 Yes 视为正常
is_healthy() {
    local status="$1"
    local io sql
    io=$(get_field "$status" "Slave_IO_Running")
    sql=$(get_field "$status" "Slave_SQL_Running")
    [[ "$io" == "Yes" && "$sql" == "Yes" ]]
}

# 执行自动重配
do_repair() {
    local sql="STOP SLAVE;
CHANGE MASTER TO
    MASTER_HOST='${MASTER_HOST}',
    MASTER_PORT=${MASTER_PORT},
    MASTER_USER='${MASTER_USER}',
    MASTER_PASSWORD='${MASTER_PASSWORD}',
    MASTER_AUTO_POSITION=${MASTER_AUTO_POSITION};
START SLAVE;"
    docker exec "$CONTAINER_NAME" \
        mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" -e "$sql" 2>&1
}

# Server酱推送（POST + --data-urlencode 自动 URL Encode 中文）
notify() {
    local title="$1"
    local desp="$2"
    [ "$ENABLE_NOTIFY" != "1" ] && { log "推送已关闭，跳过"; return 0; }
    local resp
    resp=$(curl -sS -X POST "https://sctapi.ftqq.com/${SENDKEY}.send" \
        --data-urlencode "title=${title}" \
        --data-urlencode "desp=${desp}" 2>&1)
    log "NOTIFY 响应: ${resp}"
}

# ---------------------------- 主流程 --------------------------------------
# 防并发锁
exec 9>"$LOCK_FILE"
if ! flock -n 9; then
    log "上一次监控仍在运行，本次退出"
    exit 0
fi

log "===== 开始检查 ====="

STATUS=$(get_status)

# 情况1: 拿不到状态（容器未运行 / MySQL 连不上 / 未配置复制）
if [ -z "$STATUS" ]; then
    log "无法获取复制状态（容器未运行、MySQL 连接失败或未配置主从）"
    desp=$(cat <<EOF
## ⚠️ MySQL 主从监控异常

- 时间: $(date '+%F %T')
- 容器: ${CONTAINER_NAME}

**无法获取 \`SHOW SLAVE STATUS\` 输出**，请检查：
1. 容器是否运行
2. MySQL 账号密码是否正确
3. 从库是否已配置主从
EOF
)
    notify "MySQL主从监控: 无法获取状态" "$desp"
    exit 1
fi

# 情况2: 健康，静默退出
if is_healthy "$STATUS"; then
    log "复制状态正常 (IO=Yes, SQL=Yes)"
    exit 0
fi

# 情况3: 异常 → 收集信息 → 自动修复 → 复查 → 推送
IO=$(get_field "$STATUS" "Slave_IO_Running")
SQL=$(get_field "$STATUS" "Slave_SQL_Running")
IO_ERR=$(get_field "$STATUS" "Last_IO_Error")
SQL_ERR=$(get_field "$STATUS" "Last_SQL_Error")
BEHIND=$(get_field "$STATUS" "Seconds_Behind_Master")

log "检测到异常: IO=${IO}, SQL=${SQL}, IO_Err=${IO_ERR}, SQL_Err=${SQL_ERR}"

# 参数校验：主库信息缺失则不执行修复
if [ -z "$MASTER_HOST" ] || [ -z "$MASTER_USER" ] || [ -z "$MASTER_PASSWORD" ]; then
    log "主库参数未配置完整，跳过自动修复"
    desp=$(cat <<EOF
## ⚠️ MySQL 主从异常（未自动修复）

- 时间: $(date '+%F %T')
- 容器: ${CONTAINER_NAME}

### 异常状态
- Slave_IO_Running: ${IO}
- Slave_SQL_Running: ${SQL}
- Seconds_Behind_Master: ${BEHIND}
- Last_IO_Error: ${IO_ERR}
- Last_SQL_Error: ${SQL_ERR}

**脚本中主库参数(MASTER_HOST/USER/PASSWORD)未配置，未执行自动修复，请人工介入。**
EOF
)
    notify "MySQL主从异常: 需人工处理" "$desp"
    exit 2
fi

# 执行修复
log "开始自动重配: STOP SLAVE; CHANGE MASTER TO host=${MASTER_HOST}:${MASTER_PORT}; START SLAVE;"
REPAIR_OUT=$(do_repair)
REPAIR_RC=$?
log "修复命令返回码=${REPAIR_RC}, 输出=${REPAIR_OUT}"

# 等待复制启动后复查
log "等待 ${WAIT_SECONDS}s 后复查..."
sleep "$WAIT_SECONDS"

NEW_STATUS=$(get_status)
if is_healthy "$NEW_STATUS"; then
    NEW_IO="Yes"; NEW_SQL="Yes"
    RESULT="✅ 已恢复正常"
    TITLE="MySQL主从异常: 已自动恢复"
else
    NEW_IO=$(get_field "$NEW_STATUS" "Slave_IO_Running")
    NEW_SQL=$(get_field "$NEW_STATUS" "Slave_SQL_Running")
    NEW_IO_ERR=$(get_field "$NEW_STATUS" "Last_IO_Error")
    NEW_SQL_ERR=$(get_field "$NEW_STATUS" "Last_SQL_Error")
    RESULT="❌ 修复后仍异常，请人工介入"
    TITLE="MySQL主从异常: 自动修复失败"
fi
log "复查结果: ${RESULT} (IO=${NEW_IO}, SQL=${NEW_SQL})"

# 组装并推送报告
desp=$(cat <<EOF
## MySQL 主从复制异常报告

- 时间: $(date '+%F %T')
- 容器: ${CONTAINER_NAME}

### 异常状态
- Slave_IO_Running: ${IO}
- Slave_SQL_Running: ${SQL}
- Seconds_Behind_Master: ${BEHIND}
- Last_IO_Error: ${IO_ERR}
- Last_SQL_Error: ${SQL_ERR}

### 自动修复动作
执行 SQL:
STOP SLAVE;
CHANGE MASTER TO MASTER_HOST='${MASTER_HOST}', MASTER_PORT=${MASTER_PORT}, MASTER_USER='${MASTER_USER}', MASTER_AUTO_POSITION=${MASTER_AUTO_POSITION};
START SLAVE;

- 返回码: ${REPAIR_RC}
- 输出: ${REPAIR_OUT:-（无输出）}

### 修复后状态（等待 ${WAIT_SECONDS}s）
- Slave_IO_Running: ${NEW_IO:-空}
- Slave_SQL_Running: ${NEW_SQL:-空}
$( [ -n "${NEW_IO_ERR:-}" ] && echo "- Last_IO_Error: ${NEW_IO_ERR}" )
$( [ -n "${NEW_SQL_ERR:-}" ] && echo "- Last_SQL_Error: ${NEW_SQL_ERR}" )

### 结论
**${RESULT}**
EOF
)

notify "$TITLE" "$desp"
log "===== 检查结束 ====="

if [[ "$RESULT" == ✅* ]]; then
    exit 0
else
    exit 3
fi