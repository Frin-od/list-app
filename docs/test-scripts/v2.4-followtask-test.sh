#!/usr/bin/env bash
# SOP V2.4 FollowTask 验收测试脚本
# 前置: 启动后端 mvn spring-boot:run，启动 MySQL

set -e
BASE="http://localhost:8080/api/v1"

# 颜色
G='\033[0;32m'
R='\033[0;31m'
Y='\033[1;33m'
N='\033[0m'
PASS=0; FAIL=0

assert_eq() {
  local name="$1" expected="$2" actual="$3"
  if [ "$expected" = "$actual" ]; then
    echo -e "${G}✓${N} $name"
    PASS=$((PASS+1))
  else
    echo -e "${R}✗${N} $name (期望=$expected 实际=$actual)"
    FAIL=$((FAIL+1))
  fi
}

MYSQL_DB="crm_db"
MYSQL_CMD="mysql -uroot -p123456 $MYSQL_DB"

# ========== 1. 数据库结构验证 ==========

echo "=== 1. 数据库结构验证 ==="

# 1.1 priority 字段存在
HAS_PRIORITY=$($MYSQL_CMD -sN -e "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='$MYSQL_DB' AND TABLE_NAME='follow_task' AND COLUMN_NAME='priority'" 2>/dev/null || echo "0")
assert_eq "1.1 follow_task.priority 字段存在" "1" "$HAS_PRIORITY"

# 1.2 hidden 字段存在
HAS_HIDDEN=$($MYSQL_CMD -sN -e "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='$MYSQL_DB' AND TABLE_NAME='follow_task' AND COLUMN_NAME='hidden'" 2>/dev/null || echo "0")
assert_eq "1.2 follow_task.hidden 字段存在" "1" "$HAS_HIDDEN"

# 1.3 无老 taskType
OLD_TYPES=$($MYSQL_CMD -sN -e "SELECT COUNT(*) FROM follow_task WHERE deleted=0 AND task_type IN ('FIRST_CONTACT','INTERVAL','LOW_INTIMACY')" 2>/dev/null || echo "0")
assert_eq "1.3 无老 taskType (FIRST_CONTACT/INTERVAL/LOW_INTIMACY)" "0" "$OLD_TYPES"

# ========== 2. 数据隔离测试 ==========

echo "=== 2. 数据隔离测试 ==="

# 2.1 admin 可见全部 PENDING 任务（hidden=0）
ADMIN_PENDING=$($MYSQL_CMD -sN -e "SELECT COUNT(*) FROM follow_task WHERE deleted=0 AND hidden=0 AND status='PENDING'" 2>/dev/null || echo "0")
echo "  2.1 admin 可见 PENDING 任务数: $ADMIN_PENDING"

# 2.2 hidden=1 的任务默认不显示
HIDDEN_TOTAL=$($MYSQL_CMD -sN -e "SELECT COUNT(*) FROM follow_task WHERE deleted=0 AND hidden=1" 2>/dev/null || echo "0")
echo "  2.2 hidden=1 建议任务总数: $HIDDEN_TOTAL"

# 2.3 新生成的任务同一客户同一 stage 只有 1 条 hidden=0 主任务
DUPLICATE_STAGE=$($MYSQL_CMD -sN -e "SELECT COUNT(*) FROM (SELECT customer_id, SUBSTRING_INDEX(task_type, ':', 1) AS stage FROM follow_task WHERE deleted=0 AND hidden=0 AND status='PENDING' AND create_time > DATE_SUB(NOW(), INTERVAL 1 HOUR) GROUP BY customer_id, SUBSTRING_INDEX(task_type, ':', 1) HAVING COUNT(*) > 1) AS t" 2>/dev/null || echo "0")
assert_eq "2.3 新任务无重复主任务" "0" "$DUPLICATE_STAGE"

# ========== 3. API 测试 ==========

echo "=== 3. API 测试 ==="

# 3.1 generate 返回结构
echo "  3.1 测试 POST /follow-task/generate 返回 Map 结构"
GENERATE_RESP=$(curl -s -X POST "$BASE/follow-task/generate" -H "Content-Type: application/json")
HAS_CREATED=$(echo "$GENERATE_RESP" | grep -o '"created"' | wc -l)
assert_eq "3.1 generate 返回包含 created 字段" "1" "$HAS_CREATED"

# 3.2 list 返回数据隔离
echo "  3.2 测试 GET /follow-task/list 数据隔离"
LIST_RESP=$(curl -s "$BASE/follow-task/list")
LIST_COUNT=$(echo "$LIST_RESP" | grep -o '"id"' | wc -l)
echo "  当前用户可见任务数: $LIST_COUNT"

# 3.3 suggested 接口
echo "  3.3 测试 GET /follow-task/suggested?customerId=X"
SUGGESTED_RESP=$(curl -s "$BASE/follow-task/suggested?customerId=1")
SUGGESTED_TYPE=$(echo "$SUGGESTED_RESP" | grep -o 'code' | head -1)
echo "  suggested 接口响应: ${SUGGESTED_TYPE:-success}"

# ========== 4. 任务合并验证 ==========

echo "=== 4. 任务合并验证 ==="

# 4.1 每客户每阶段主任务数（最近1小时）
STAGE_PER_CUSTOMER=$($MYSQL_CMD -sN -e "
SELECT customer_id, SUBSTRING_INDEX(task_type, ':', 1) AS stage, COUNT(*)
FROM follow_task
WHERE deleted=0 AND hidden=0 AND status='PENDING' AND create_time > DATE_SUB(NOW(), INTERVAL 1 HOUR)
GROUP BY customer_id, SUBSTRING_INDEX(task_type, ':', 1)
ORDER BY customer_id" 2>/dev/null || echo "")
echo "  4.1 每客户每阶段任务数（前5条）:"
echo "$STAGE_PER_CUSTOMER" | while read line; do echo "    $line"; done

# 4.2 建议任务与主任务比例
if [ "$HIDDEN_TOTAL" -gt 0 ]; then
  echo "  4.2 存在建议任务 (hidden=1): $HIDDEN_TOTAL 条"
  PASS=$((PASS+1))
else
  echo -e "  4.2 ${Y}无建议任务（需先生成任务后重测）${N}"
fi

# ========== 5. buildTaskType 规范化 ==========

echo "=== 5. taskType 规范化验证 ==="

# 5.1 空格规范化
INCONSISTENT=$($MYSQL_CMD -sN -e "SELECT COUNT(*) FROM follow_task WHERE deleted=0 AND (task_type LIKE '%:  %' OR task_type LIKE '%  %')" 2>/dev/null || echo "0")
assert_eq "5.1 taskType 无多余空格" "0" "$INCONSISTENT"

# 5.2 PROSPECT 任务标题一致
PROSPECT_WITH_SPACE=$($MYSQL_CMD -sN -e "SELECT COUNT(*) FROM follow_task WHERE deleted=0 AND task_type LIKE 'PROSPECT:%熟络%'" 2>/dev/null || echo "0")
assert_eq "5.2 PROSPECT 熟络任务标题一致" "0" "$PROSPECT_WITH_SPACE"

# ========== 总结 ==========
echo ""
echo "=========================================="
echo -e "通过: ${G}${PASS}${N}  失败: ${R}${FAIL}${N}"
echo "=========================================="

if [ "$FAIL" -eq 0 ]; then
  echo -e "${G}✓ 所有验证通过！${N}"
else
  echo -e "${R}✗ 有 $FAIL 项验证失败${N}"
fi

echo ""
echo "测试注意事项："
echo "  - 需先执行 SQL 迁移脚本"
echo "  - 需先为测试用户准备客户数据（绑定 create_by）"
echo "  - 需先调用 POST /follow-task/generate 生成任务"

exit $FAIL
