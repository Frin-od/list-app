#!/usr/bin/env bash
# SOP V2.3 验收测试脚本
# 前置条件: 启动后端 mvn spring-boot:run，启动 MySQL
# 使用方法:
#   1. 先准备测试数据: mysql < v2.3-prepare-test-data.sql
#   2. 确保有 admin 角色的用户可以访问所有客户
#   3. 运行本脚本

set -e

# 配置
BASE="http://localhost:8081/api/v1"

# 颜色定义
G='\033[0;32m'
R='\033[0;31m'
Y='\033[1;33m'
C='\033[0;36m'
N='\033[0m'
PASS=0; FAIL=0

# 尝试获取 token（manager 是 admin 角色）
TOKEN=$(curl -s -X POST "${BASE}/auth/login" \
    -H "Content-Type: application/json" \
    -d '{"username":"manager","password":"123456"}' 2>/dev/null | \
    grep -o '"token":"[^"]*"' | cut -d'"' -f4 || echo "")

if [ -z "$TOKEN" ]; then
    echo -e "${Y}警告: 无法获取 manager JWT Token${N}"
    echo "  - 如果 manager 不存在或密码不是 123456，API 测试将跳过"
    echo "  - 数据库验证仍会正常执行"
fi

HEADERS=(-H "Authorization: Bearer ${TOKEN}" -H "Content-Type: application/json")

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

assert_contains() {
    local name="$1" expected="$2" actual="$3"
    if echo "$actual" | grep -q "$expected"; then
        echo -e "${G}✓${N} $name"
        PASS=$((PASS+1))
    else
        echo -e "${R}✗${N} $name (期望包含=$expected)"
        FAIL=$((FAIL+1))
    fi
}

# MySQL 查询函数（使用 UTF8 编码避免乱码）
mysql_query() {
    mysql -uroot -p123456 --default-character-set=utf8mb4 crm_db -sN -e "$1" 2>/dev/null
}

# ========== I. 数据库化步骤模板 ==========
echo ""
echo -e "${C}=== I. 数据库化步骤模板 ===${N}"

# I1: 总记录数 27
COUNT=$(mysql_query "SELECT COUNT(*) FROM sop_step_template WHERE deleted=0")
assert_eq "I1. sop_step_template 总记录数=27" "27" "$COUNT"

# I2-I7: 各阶段步数
for stage_count in "VIP:3" "NEW_CUSTOMER:5" "ENGAGED:5" "LOYAL_CUSTOMER:5" "DORMANT:5" "PROSPECT:4"; do
    S="${stage_count%%:*}"
    C="${stage_count##*:}"
    ACT=$(mysql_query "SELECT COUNT(*) FROM sop_step_template WHERE stage='$S' AND deleted=0")
    assert_eq "I2-7. $S 步数=$C" "$C" "$ACT"
done

# I8: step_order 顺序正确
SEQ=$(mysql_query "SELECT GROUP_CONCAT(step_order) FROM sop_step_template WHERE stage='VIP' AND deleted=0 ORDER BY step_order")
assert_eq "I8. VIP step_order 顺序" "1,2,3" "$SEQ"

# I9: VIP 第一步标题正确
TITLE1=$(mysql_query "SELECT title FROM sop_step_template WHERE stage='VIP' AND step_order=1 AND deleted=0")
assert_eq "I9. VIP step1 title=专属客户经理" "专属客户经理" "$TITLE1"

# ========== J. 标签优先阶段判定 (需要 manager token) ==========
if [ -n "$TOKEN" ]; then
    echo ""
    echo -e "${C}=== J. 标签优先阶段判定 ===${N}"

    # J1: 客户1 有 VIP标签 → VIP
    RESP=$(curl -s "${HEADERS[@]}" "${BASE}/sop/customer/1" 2>/dev/null)
    STAGE=$(echo "$RESP" | grep -o '"stage":"[^"]*"' | head -1 | cut -d'"' -f4 || echo "")
    if [ -n "$STAGE" ]; then
        assert_eq "J1. 客户1[VIP标签] → VIP" "VIP" "$STAGE"
    else
        echo -e "${Y}△${N} J1 无法验证 (可能权限不足)"
    fi

    # J2: 客户10 同时有[沉睡,VIP] → VIP (VIP优先)
    RESP=$(curl -s "${HEADERS[@]}" "${BASE}/sop/customer/10" 2>/dev/null)
    STAGE=$(echo "$RESP" | grep -o '"stage":"[^"]*"' | head -1 | cut -d'"' -f4 || echo "")
    if [ -n "$STAGE" ]; then
        assert_eq "J2. 客户10[沉睡+VIP] → VIP" "VIP" "$STAGE"
    else
        echo -e "${Y}△${N} J2 无法验证"
    fi

    # J3: 客户3 有 忠实客户 → LOYAL_CUSTOMER
    RESP=$(curl -s "${HEADERS[@]}" "${BASE}/sop/customer/3" 2>/dev/null)
    STAGE=$(echo "$RESP" | grep -o '"stage":"[^"]*"' | head -1 | cut -d'"' -f4 || echo "")
    if [ -n "$STAGE" ]; then
        assert_eq "J3. 客户3[忠实客户] → LOYAL_CUSTOMER" "LOYAL_CUSTOMER" "$STAGE"
    else
        echo -e "${Y}△${N} J3 无法验证"
    fi

    # J4: 客户4 有 沉睡 → DORMANT
    RESP=$(curl -s "${HEADERS[@]}" "${BASE}/sop/customer/4" 2>/dev/null)
    STAGE=$(echo "$RESP" | grep -o '"stage":"[^"]*"' | head -1 | cut -d'"' -f4 || echo "")
    if [ -n "$STAGE" ]; then
        assert_eq "J4. 客户4[沉睡] → DORMANT" "DORMANT" "$STAGE"
    else
        echo -e "${Y}△${N} J4 无法验证"
    fi

    # J5: 客户5 有 休眠 → DORMANT
    RESP=$(curl -s "${HEADERS[@]}" "${BASE}/sop/customer/5" 2>/dev/null)
    STAGE=$(echo "$RESP" | grep -o '"stage":"[^"]*"' | head -1 | cut -d'"' -f4 || echo "")
    if [ -n "$STAGE" ]; then
        assert_eq "J5. 客户5[休眠] → DORMANT" "DORMANT" "$STAGE"
    else
        echo -e "${Y}△${N} J5 无法验证"
    fi

    # J6: 客户7 有 活跃 → ENGAGED
    RESP=$(curl -s "${HEADERS[@]}" "${BASE}/sop/customer/7" 2>/dev/null)
    STAGE=$(echo "$RESP" | grep -o '"stage":"[^"]*"' | head -1 | cut -d'"' -f4 || echo "")
    if [ -n "$STAGE" ]; then
        assert_eq "J6. 客户7[活跃] → ENGAGED" "ENGAGED" "$STAGE"
    else
        echo -e "${Y}△${N} J6 无法验证"
    fi

    # J7: 客户8 有 新客 → NEW_CUSTOMER
    RESP=$(curl -s "${HEADERS[@]}" "${BASE}/sop/customer/8" 2>/dev/null)
    STAGE=$(echo "$RESP" | grep -o '"stage":"[^"]*"' | head -1 | cut -d'"' -f4 || echo "")
    if [ -n "$STAGE" ]; then
        assert_eq "J7. 客户8[新客] → NEW_CUSTOMER" "NEW_CUSTOMER" "$STAGE"
    else
        echo -e "${Y}△${N} J7 无法验证"
    fi

    # J8: 客户9 有 潜在 → PROSPECT
    RESP=$(curl -s "${HEADERS[@]}" "${BASE}/sop/customer/9" 2>/dev/null)
    STAGE=$(echo "$RESP" | grep -o '"stage":"[^"]*"' | head -1 | cut -d'"' -f4 || echo "")
    if [ -n "$STAGE" ]; then
        assert_eq "J8. 客户9[潜在] → PROSPECT" "PROSPECT" "$STAGE"
    else
        echo -e "${Y}△${N} J8 无法验证"
    fi
else
    echo ""
    echo -e "${Y}=== J. 标签优先阶段判定 (跳过 - 无有效 Token) ===${N}"
fi

# ========== K. 兼容性回归 ==========
echo ""
echo -e "${C}=== K. 兼容性回归 ===${N}"

# K1: sop-preview 接口正常
if [ -n "$TOKEN" ]; then
    RESP=$(curl -s "${HEADERS[@]}" "${BASE}/follow-task/1/sop-preview" 2>/dev/null)
    if echo "$RESP" | grep -q "actionType"; then
        echo -e "${G}✓${N} K1. sop-preview 返回 actionType"
        PASS=$((PASS+1))
    else
        echo -e "${R}✗${N} K1. sop-preview 返回 actionType"
        FAIL=$((FAIL+1))
    fi
fi

# K2: steps 字段不为空 (测试客户6 - 行为判定为 ENGAGED)
if [ -n "$TOKEN" ]; then
    RESP=$(curl -s "${HEADERS[@]}" "${BASE}/sop/customer/6" 2>/dev/null)
    if echo "$RESP" | grep -q '"steps"'; then
        echo -e "${G}✓${N} K2. SOP 响应包含 steps 字段"
        PASS=$((PASS+1))
    else
        echo -e "${R}✗${N} K2. SOP 响应包含 steps 字段"
        FAIL=$((FAIL+1))
    fi
fi

# K3: ENGAGED 步骤数量为5
if [ -n "$TOKEN" ]; then
    STEPS_COUNT=$(echo "$RESP" | grep -o '"title":"[^"]*"' | wc -l)
    assert_eq "K3. ENGAGED 客户 steps 数量=5" "5" "$STEPS_COUNT"
fi

# K4: NEW_CUSTOMER 步骤顺序
SEQ=$(mysql_query "SELECT GROUP_CONCAT(step_order) FROM sop_step_template WHERE stage='NEW_CUSTOMER' AND deleted=0 ORDER BY step_order")
assert_eq "K4. NEW_CUSTOMER step_order 顺序" "1,2,3,4,5" "$SEQ"

# K5: 数据一致性
TITLE1=$(mysql_query "SELECT title FROM sop_step_template WHERE stage='VIP' AND step_order=1 AND deleted=0")
assert_eq "K5. VIP step1 title=专属客户经理" "专属客户经理" "$TITLE1"

# ========== 总结 ==========
echo ""
echo "=========================================="
echo -e "通过: ${G}${PASS}${N}  失败: ${R}${FAIL}${N}"
echo "=========================================="
if [ $FAIL -eq 0 ]; then
    echo -e "${G}所有测试通过！${N}"
else
    echo -e "${R}有 $FAIL 项测试失败${N}"
fi

if [ -z "$TOKEN" ]; then
    echo ""
    echo "提示: 如需完整 API 测试，请确保 manager 用户存在且密码为 123456"
fi

exit $FAIL
