# List-App 防翻车演示环境清单

> 项目负责人: Claude Code | 日期: 2026-05-20 | 版本: V2.1 Demo

---

## 一、环境清单

### 1.1 基础设施

| 组件 | 要求 | 当前值 | 检查命令 |
|------|------|--------|----------|
| 操作系统 | Windows 10+ / macOS 12+ / Linux | Windows 11 | `ver` |
| JDK | 17+ | 17.0.18 | `java -version` |
| MySQL | 8.0+ | 8.0 | `mysql --version` |
| Redis | 6.0+ (可选，目前未使用) | 6.x | `redis-cli ping` |
| Node.js | 18+ | 22.16.0 | `node -v` |
| Maven | 3.8+ | 3.x | `mvn -v` |

### 1.2 端口与连接

| 服务 | 端口 | URL | 说明 |
|------|------|-----|------|
| 后端 API | **8081** | http://localhost:8081 | Spring Boot |
| 前端开发服务器 | **3000** | http://localhost:3000 | Vite dev server |
| MySQL | 3306 | localhost:3306 | 数据库 `crm_db` |
| Redis | 6379 | localhost:6379 | 当前未使用 |

### 1.3 数据库连接

```
Host:     localhost:3306
Database: crm_db
User:     root
Password: 123456
Charset:  utf8mb4
```

### 1.4 AI 模型配置

| 配置项 | 值 | 说明 |
|--------|-----|------|
| Provider | qwen (通义千问) | OpenAI 兼容格式 |
| Model | qwen3.5-flash-2026-02-23 | 快速推理模型 |
| Base URL | https://coding.dashscope.aliyuncs.com/v1 | 阿里云 DashScope |
| API Key | `sk-2782eaf659a74c6fa34f5bc0e8df2d5b` | **演示专用，勿泄露** |
| Timeout | 30 秒 | |

### 1.5 特殊依赖

| 依赖 | 是否必需 | 说明 |
|------|---------|------|
| Node.js | ✅ 必需 | 前端 Vite 构建 + npm 依赖 |
| Apache POI | ✅ 已内置 | Excel 解析（通过 pom.xml 引入） |
| LibreOffice | ❌ 不需要 | Excel 由 POI 直接解析 |
| ECharts | ✅ 已内置 | 前端依赖，关系图谱 |
| Element Plus | ✅ 已内置 | UI 组件库 |

---

## 二、初始化与演示数据

### 2.1 数据库初始化

```bash
# 步骤 1：创建数据库并导入表结构 + 种子数据
cd list-app
mysql -u root -p123456 < sql/init.sql

# 步骤 2：后端启动时自动执行迁移（添加 owner_id 列、删除 sort 列）
# 注意：DatabaseMigrationRunner 会在 Spring Boot 启动时自动运行
```

### 2.2 账号预置

`init.sql` 已自动创建以下用户（密码均为 bcrypt 加密，存储在 `sys_user` 表）：

| 用户名 | 密码 | 角色 | userId | 用途 |
|--------|------|------|--------|------|
| **manager** | `12345678` | manager (管理员) | 2 | 删除公共标签、看全量数据 |
| **specialist** | `admin123` 或 `123456` | specialist (普通) | 3 | 创建私有标签、越权验证 |
| admin | 待验证 | admin | 1 | 备选 |

> ⚠️ 如密码不对，运行 `java -cp backend/target/classes com.example.crm.TestPassword` 查看 bcrypt 加密结果。

### 2.3 演示数据注入脚本

在后端已启动的情况下，按顺序调用以下 API（需 Bearer token）：

#### Step A: 登录获取 Token

```bash
# Manager 登录
curl -s -X POST http://localhost:8081/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"manager","password":"12345678"}'

# 从响应中提取 token（假设为 $TOKEN_M）

# Specialist 登录
curl -s -X POST http://localhost:8081/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"specialist","password":"admin123"}'
```

#### Step B: 注入图谱演示数据

```bash
# Manager 登录后注入（创建 3 个夜猫子 + 2 个低效客户）
curl -s -X POST http://localhost:8081/api/v1/graph/mock/seed \
  -H "Authorization: Bearer $TOKEN_M"
```

#### Step C: Specialist 创建私有标签

```bash
# Specialist 登录后创建私有标签
curl -s -X POST http://localhost:8081/api/v1/tag \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN_S" \
  -d '{"name":"广州夜跑团","color":"#FF5733"}'

curl -s -X POST http://localhost:8081/api/v1/tag \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN_S" \
  -d '{"name":"露营爱好者","color":"#00AA55"}'
```

#### Step D: 准备 AI 打标聊天记录

在「聊天记录」页面导入以下 TXT 文件内容（模拟一个夜猫子高净值客户的对话）：

```
客户：你好，我想了解一下你们的理财产品
客服：您好！请问您主要关注哪方面的理财产品呢？
客户：我平时工作到凌晨，只有这个时间有空了解
客户：之前投过基金，收益还不错，想看看有没有更高端的方案
客服：明白了，我们有一款高净值专属产品，起投100万，年化8%
客户：起投没问题，我现在手头有大概200万闲钱
客户：主要想找一个可以半夜也能操作、赎回灵活的产品
客服：完全理解，您这样的高净值客户我们非常重视
客户：对了，最近动漫展有没有合作？我是个资深的二次元，每次漫展都会去
客服：哈哈这个真没有，不过我们可以记下您的兴趣偏好
客户：好的，那先把理财方案发我看看，我晚上仔细研究一下
```

这段对话会触发 AI 返回：`existing: ["高净值"]` + `new: ["二次元发烧友"]`

### 2.4 预置后的预期状态

| 数据 | 预期数量 | 验证方式 |
|------|---------|----------|
| 公共标签 | ≥ 8 个 | Manager 登录 → 标签管理 |
| Specialist 私有标签 | ≥ 2 个 | Specialist 登录 → 标签管理 |
| 夜猫子高潜客户 | 3 个 | Manager 登录 → 关系图谱 |
| 低效客户 | 2 个 | Manager 登录 → 关系图谱 |
| 金色连线 | ≥ 3 条 | 图谱中可见金色粗线连接 3 个夜猫子节点 |
| 灰色节点 | 2 个 | 图谱中可见灰色"低效客户"节点 |

---

## 三、演示兜底方案

### 3.1 Mock 模式切换

**后端 Mock**：`MockConfigController` 提供实时切换，无需重启。

```bash
# 开启 Mock 模式（跳过真实 AI 调用）
curl -X POST "http://localhost:8081/api/v1/mock/ai-toggle?enabled=true"

# 关闭 Mock 模式（使用真实 AI）
curl -X POST "http://localhost:8081/api/v1/mock/ai-toggle?enabled=false"

# 查看当前状态
curl http://localhost:8081/api/v1/mock/ai-status
```

**前端 Mock**：`ChatRecordView.vue` 中的 Mock 开关，用户可直接在页面上切换。

### 3.2 Mock 模式下的预设 AI 返回结果

当 Mock 开启时，`AiSuggestionServiceImpl.generateMockAiResponse()` 根据聊天内容中的关键词返回预设 JSON：

| 关键词 | 返回 existing | 返回 new |
|--------|--------------|----------|
| `投资/理财/基金` | `["高净值客户"]` | `["投资意向强烈"]` |
| `优惠/折扣/便宜` | `["价格敏感"]` | `["促销目标"]` |
| `贷款/借款/信用` | `["贷款需求"]` | `["信用良好"]` |
| `投诉/问题/不满` | `["需关注"]` | `["情绪敏感"]` |
| `咨询/了解/请问` | `["潜在客户"]` | `["意向待定"]` |
| 含"动漫/二次元" | `["活跃"]` | `["二次元发烧友"]` |
| 预设聊天脚本 | `["活跃"]` | `["二次元发烧友"]` |

### 3.3 演示时的 Mock 策略

| 环节 | Mock 建议 | 原因 |
|------|----------|------|
| AI 打标演示 | **提前开启 Mock** | 避免网络超时/API Key 过期/限额 |
| 关系图谱 | 使用 seed 数据 | 数据已预置，无需 AI |
| 仪表盘 | 正常模式 | 纯 SQL 查询，不依赖外部 |
| 标签 CRUD | 正常模式 | 本地数据库操作 |

### 3.4 紧急回滚命令

```bash
# 如果演示数据乱了，重新初始化：
mysql -u root -p123456 crm_db < sql/init.sql

# 然后重启后端重新执行迁移 + 注入演示数据
```

---

## 四、演示前检查清单

### 4.1 启动顺序

```
┌──────────┐    ┌──────────┐    ┌──────────┐    ┌──────────┐
│ 1.MySQL  │───▶│ 2.Redis  │───▶│ 3.Backend│───▶│ 4.Frontend│
│ 确保3306  │    │ 确保6379  │    │ :8081    │    │ :3000    │
└──────────┘    └──────────┘    └──────────┘    └──────────┘
```

```bash
# 1. 确保 MySQL 运行
mysqladmin -u root -p123456 ping 2>&1 && echo "MySQL OK" || echo "MySQL DOWN"

# 2. 确保 Redis 运行（可选）
redis-cli ping 2>&1 && echo "Redis OK" || echo "Redis DOWN (非致命)"

# 3. 启动后端
cd list-app/backend && mvn spring-boot:run
# 等待日志出现: Started CrmApplication in X seconds

# 4. 启动前端
cd list-app/frontend && npx vite --host 0.0.0.0 --port 3000
# 等待日志出现: Local: http://localhost:3000/
```

### 4.2 健康检查（Curl 命令）

在后端启动后，依次执行：

```bash
BASE="http://localhost:8081/api/v1"

# ① 健康检查
curl -s -o /dev/null -w "%{http_code}" $BASE/health
# 期望: 200

# ② 登录测试
TOKEN=$(curl -s -X POST $BASE/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"manager","password":"12345678"}' | grep -o '"token":"[^"]*"')
[ -n "$TOKEN" ] && echo "Login OK" || echo "Login FAILED"

# ③ 仪表盘
curl -s -o /dev/null -w "%{http_code}" $BASE/dashboard/stats \
  -H "Authorization: Bearer ${TOKEN#*:}"
# 期望: 200

# ④ 标签列表
curl -s -o /dev/null -w "%{http_code}" $BASE/tag/list \
  -H "Authorization: Bearer ${TOKEN#*:}"
# 期望: 200

# ⑤ Mock 状态
curl -s $BASE/mock/ai-status
# 确认 mockEnabled 状态

# ⑥ 前端可访问
curl -s -o /dev/null -w "%{http_code}" http://localhost:3000
# 期望: 200
```

### 4.3 快速验证脚本（一键跑）

```bash
#!/bin/bash
# 保存为 check-demo.sh, 演示前执行一次
echo "=== List-App 演示环境检查 ==="

# Check services
echo -n "MySQL: "; mysqladmin -u root -p123456 ping 2>/dev/null && echo "OK" || echo "DOWN"
echo -n "Backend: "; curl -s -o /dev/null -w "%{http_code}" http://localhost:8081/api/v1/health 2>/dev/null
echo ""
echo -n "Frontend: "; curl -s -o /dev/null -w "%{http_code}" http://localhost:3000 2>/dev/null
echo ""

# Login
TOKEN=$(curl -s -X POST http://localhost:8081/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"manager","password":"12345678"}' | grep -o '"token":"[^"]*"' | cut -d'"' -f4)

if [ -z "$TOKEN" ]; then
  echo "CRITICAL: Login failed!"
  exit 1
fi

# Check API
DASH=$(curl -s http://localhost:8081/api/v1/dashboard/stats -H "Authorization: Bearer $TOKEN")
echo "Dashboard: $DASH"

TAGS=$(curl -s http://localhost:8081/api/v1/tag/list -H "Authorization: Bearer $TOKEN")
TAG_COUNT=$(echo "$TAGS" | grep -o '"id"' | wc -l)
echo "Tags visible: $TAG_COUNT"

MOCK=$(curl -s http://localhost:8081/api/v1/mock/ai-status)
echo "Mock: $MOCK"

echo "=== All checks passed (or failed as shown above) ==="
```

### 4.4 自检页面

按以下顺序在浏览器中打开，确认全部正常显示：

| 序号 | URL | 检查项 |
|------|-----|--------|
| 1 | http://localhost:3000/login | 登录页正常渲染，可登录 |
| 2 | http://localhost:3000/dashboard | 4 个指标卡片有数字（非 0 即可） |
| 3 | http://localhost:3000/tags | 标签列表有数据，"归属"列有"公共"/"我的" |
| 4 | http://localhost:3000/graph | 图谱渲染：有节点 + 连线 + 图例 |
| 5 | http://localhost:3000/chat | 聊天记录页：可导入 TXT + AI 按钮可用 |

### 4.5 演示前 10 分钟终检表

- [ ] MySQL 已启动
- [ ] 后端已启动（`Started CrmApplication` 日志确认）
- [ ] 前端已启动（`Local: http://localhost:3000/` 日志确认）
- [ ] 登录页可访问
- [ ] **Mock 模式已按需设置**（AI 打标环节建议开启）
- [ ] 图谱演示数据已注入（`POST /graph/mock/seed`）
- [ ] 浏览器已打开目标页面（提前加载好首页，减少等待）
- [ ] 浏览器控制台无红色错误（F12 → Console）
- [ ] 网络稳定，无 VPN 干扰
- [ ] Chrome DevTools Network 面板显示请求正常（200）

---

## 五、演示失败恢复预案

| 故障 | 表现 | 恢复操作 | 恢复时间 |
|------|------|----------|----------|
| 后端启动失败 | 端口占用 `Port 8081 already in use` | `taskkill /F /PID <pid>` 然后重新启动 | 30s |
| 前端白屏 | 页面空白 | 检查 F12 Console → 通常是后端 500 → 查看后端日志 | 1min |
| AI 调用超时 | AI 打标一直转圈 | 开启 Mock 模式，使用预设数据 | 10s |
| 图谱不显示 | 图谱区域空白 | 点击"注入演示数据"→ 刷新 | 30s |
| 数据库连接失败 | 所有 API 500 | 检查 MySQL 服务 → 重启 | 2min |
| 标签列表为空 | 无标签显示 | 确认 `init.sql` 已执行 | 1min |
| 浏览器缓存问题 | 旧版 JS 加载 | 硬刷新 `Ctrl+Shift+R` | 5s |
