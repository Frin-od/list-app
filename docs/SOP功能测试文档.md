# SOP 智能跟进功能 — 功能说明与测试清单

> 版本：V2.3 | 日期：2026-06-10
>
> **V2.3 新增**：步骤模板从硬编码迁移到 `sop_step_template` 表（27 条数据可后台管理）；新增"标签优先"阶段判定；引入内存缓存（Caffeine）提升步骤加载性能。

---

## 一、功能概述

SOP（Standard Operating Procedure）智能跟进功能替代了旧的"基于标签"的任务分配机制。系统根据客户的行为数据（最后联系时间、成交金额、复购次数、成交概率等）自动将客户归类到 6 个运营阶段，每个阶段包含 3-5 个标准化操作步骤，每个步骤有明确的**动作类型**：

| actionType | 中文 | 含义 |
|---|---|---|
| `MESSAGE` | 消息 | 向客户发送一条企业微信消息 |
| `CALL` | 电话 | 电话联系客户 |
| `MEETING` | 会议 | 安排与客户的会议 |
| `MILESTONE` | 里程碑 | 确认客户达成阶段条件、推进到下一阶段 |

**核心设计原则**：弹窗中"指导方针"（步骤标题 + 说明 → 给销售看）与"话术"（textarea 填的发送内容 → 发给客户）完全分离，textarea 默认空白，不会误把内部指令发给客户。

---

## 二、数据库表

### 2.1 `sop_step_template` — 步骤模板表 (V2.3 新增)

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT | 主键 |
| stage | VARCHAR(50) | 阶段代码 |
| step_order | INT | 步骤序号（从 1 开始） |
| title | VARCHAR(100) | 步骤标题 |
| description | TEXT | 步骤详细说明 |
| action_type | VARCHAR(50) | 动作类型 |
| action_type_label | VARCHAR(20) | 动作类型中文标签 |
| priority | VARCHAR(20) | 优先级 |
| priority_label | VARCHAR(20) | 优先级中文标签 |
| due_days | INT | 距今 N 天执行 |
| enabled | TINYINT | 是否启用 |
| deleted | TINYINT | 删除标记 |

- 启动时通过 `sql/migrations/013_create_sop_step_template.sql` 初始化 27 条记录
- 步骤加载走 Caffeine 内存缓存（key=stage，命中后不再查 DB）

### 2.2 `sop_message_template` — 话术模板表

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT | 主键 |
| stage | VARCHAR | 阶段代码 |
| step_title | VARCHAR | 步骤标题 |
| template_content | TEXT | 话术模板（含 {name} 占位符） |
| enabled | INT | 是否启用 |

- MESSAGE 步骤记录有真实话术（如"亲爱的 {name}，欢迎咨询！…"）
- CALL/MEETING/MILESTONE 步骤 template_content 为空字符串（不需要话术）
- 共 27 条种子数据，应用启动时自动创建/修复

### 2.3 `sop_execution` — SOP 节点执行记录表

| 字段 | 类型 | 说明 |
|---|---|---|
| id | BIGINT | 主键 |
| follow_task_id | BIGINT | 关联的跟进任务 ID |
| customer_id | BIGINT | 客户 ID |
| stage | VARCHAR | 阶段代码 |
| step_title | VARCHAR | 步骤标题 |
| action_type | VARCHAR | 动作类型 |
| action_detail | VARCHAR | 行为详情（CALL/MEETING/MILESTONE 的备注） |
| message_content | VARCHAR(2000) | 发送的消息内容 |
| wecom_msgid | VARCHAR | 企业微信 msgid（mock 格式：mock_YYYYMMDD_N） |
| status | VARCHAR | SENT / FAILED |
| verification_status | VARCHAR | PENDING / VERIFIED / UNVERIFIED / SKIPPED |

---

## 三、SOP 阶段体系

| 阶段代码 | 中文标签 | 进入条件 | 步骤数 |
|---|---|---|---|
| VIP | VIP 客户 | 成交概率 ≥ 90 | 3 步 |
| LOYAL_CUSTOMER | 老客户 | 亲密分 ≥ 70 + 复购 ≥ 3 + 成交 ≥ 1000 元 | 5 步 |
| ENGAGED | 熟络客户 | 亲密分 ≥ 30 + 近 30 天消息 ≥ 3 条 | 5 步 |
| NEW_CUSTOMER | 新客户 | 创建 ≤ 7 天且从未联系 | 5 步 |
| DORMANT | 沉睡客户 | > 90 天未联系 | 5 步 |
| PROSPECT | 潜在客户 | 默认阶段（不满足以上任一条件） | 4 步 |

---

## 四、任务生成流程

1. 用户点击"手动生成任务"按钮 → 调用 `POST /api/v1/follow-task/generate`
2. 后端遍历所有未删除客户，调用 `SopService.generateSop()` 做阶段判定（纯本地计算 + 可选 AI 复核）
3. 每个客户的每个 SOP 步骤生成一条 `FollowTask` 记录，`taskType` 格式为 `STAGE:步骤标题`（如 `ENGAGED:每周一次价值触达`）
4. 去重逻辑：同一个客户 + 同一个 taskType 的 PENDING/OVERDUE 任务已存在则跳过
5. 返回本次新创建的任务数量

---

## 五、任务看板 (`TaskDashboard.vue`)

### 5.1 列表展示

- 4 个 Tab：全部 / 待办 / 逾期 / 已完成
- 每行显示：客户名称、任务类型（仅显示步骤标题，隐藏阶段前缀）、触发时间、状态
- 逾期行左侧红色标识条
- 待办行可直接点"标记完成"（兜底按钮）

### 5.2 详情弹窗

点击行 → 显示客户名称、电话、任务类型、触发时间、最近联系、亲密度评分、状态。

Footer 按钮根据 actionType 动态变化：
- 加载中：前端先拉 `GET /follow-task/{taskId}/sop-preview` 取 `actionType`
- **MESSAGE** → 显示绿色"生成消息"按钮
- **CALL/MEETING/MILESTONE** → 显示"标记完成（电话/会议/里程碑）"按钮
- 加载失败则显示兜底"标记完成"按钮

---

## 六、SOP 节点执行弹窗 (`SopMessageDialog.vue`)

### 6.1 通用展示（所有 actionType）

顶部信息卡（指导方针）：
- 阶段标签（如"熟络客户"） + 动作类型标签（如"电话"） + 优先级标签（高/中/低）
- 步骤标题
- 步骤说明
- 客户名称 + 电话
- actionHint（动态提示语）

### 6.2 MESSAGE 步骤

- 显示 textarea（默认空白，max 4000 字节）+ 字数计数器
- "使用系统话术"按钮（仅当 systemMessageTemplate 非空时显示）→ 点击后将系统话术填入 textarea
- 发送说明 alert
- 确认按钮：
  - textarea 有内容 → **"确认发送"**（调企业微信 mock 接口）
  - textarea 无内容 → **"不发送消息，仅标记完成"**（直接标 done，不调 WeCom）

### 6.3 CALL / MEETING / MILESTONE 步骤

- 只显示备注框（可选） + 执行要点 placeholder
- 确认按钮：**"标记完成"**（不调 WeCom，直接写 sop_execution）

---

## 七、后端 API 清单

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/v1/follow-task/generate` | 基于 SOP 全量生成跟进任务 |
| GET | `/api/v1/follow-task/list?status=` | 任务列表（可选状态筛选） |
| GET | `/api/v1/follow-task/{taskId}` | 任务详情 |
| PUT | `/api/v1/follow-task/{taskId}/done` | 兜底标记完成（旧接口） |
| GET | `/api/v1/follow-task/{taskId}/sop-preview` | 获取 SOP 节点执行预览 |
| POST | `/api/v1/follow-task/{taskId}/send-message` | MESSAGE 步骤：发消息 |
| POST | `/api/v1/follow-task/{taskId}/mark-action-done` | CALL/MEETING/MILESTONE：标记完成 |
| POST | `/api/v1/follow-task/execution/{executionId}/verify` | 核验 SOP 执行（KPI 证据链） |
| POST | `/api/v1/mock-wecom/add-msg-template` | Mock 企业微信群发接口 |
| GET | `/api/v1/mock-wecom/task-status/{msgid}` | Mock 群发进度查询 |

### 7.1 sop-preview 响应结构（SopPreviewVO）

```json
{
  "task": { ... },
  "customer": { "id": 1, "name": "张三", ... },
  "stage": "ENGAGED",
  "stageLabel": "熟络客户",
  "stepTitle": "每周一次价值触达",
  "stepDescription": "推送行业洞察 / 解决方案 / 客户成功故事。",
  "actionType": "MESSAGE",
  "actionTypeLabel": "消息",
  "priority": "MEDIUM",
  "priorityLabel": "中",
  "systemMessageTemplate": "张三 您好，本周行业有一则……",
  "actionHint": "建议向客户发送一条关怀消息（可使用系统话术或自行编辑）",
  "externalUserid": "wmxxxxxxxxxxxxxx",
  "now": "2026-06-09T12:00:00"
}
```

- `systemMessageTemplate` 仅 MESSAGE 步骤有值，其他为 null
- `actionHint` 按 actionType 动态生成
- 前端 textarea **默认空白**，不预填任何内容

### 7.2 send-message 请求/响应

```json
// 请求 POST /api/v1/follow-task/42/send-message
{ "messageContent": "张三 您好，本周行业有一则……" }

// 响应
{
  "code": 200,
  "data": {
    "id": 1,
    "followTaskId": 42,
    "customerId": 1,
    "stage": "ENGAGED",
    "stepTitle": "每周一次价值触达",
    "actionType": "MESSAGE",
    "messageContent": "张三 您好，……",
    "wecomMsgid": "mock_20260609_1",
    "wecomResponseCode": 0,
    "status": "SENT",
    "verificationStatus": "PENDING"
  }
}
```

### 7.3 mark-action-done 请求/响应

```json
// 请求 POST /api/v1/follow-task/42/mark-action-done
{ "actionType": "CALL", "note": "已电话沟通，客户对X产品感兴趣" }

// 响应
{
  "code": 200,
  "data": {
    "id": 2,
    "actionType": "CALL",
    "actionDetail": "已电话沟通，客户对X产品感兴趣",
    "status": "SENT",
    "verificationStatus": "SKIPPED"
  }
}
```

### 7.4 verify 请求/响应

```json
// POST /api/v1/follow-task/execution/1/verify
{
  "code": 200,
  "data": {
    "id": 1,
    "verificationStatus": "VERIFIED",
    "matchedChatRecordId": 100,
    "checkedAt": "2026-06-09T12:05:00",
    "note": "已匹配到客户回复，可作为 KPI 完成证据"
  }
}
```

---

## 八、企业微信 Mock 模式

- 配置：`wecom.mock.enabled=true`（默认）
- Mock 接口创建群发任务后存在内存（`ConcurrentHashMap`），不真正调企业微信
- msgid 格式：`mock_YYYYMMDD_序号`
- 支持进度查询：`GET /mock-wecom/task-status/{msgid}` 返回 total/pending_confirm/sent_success/sent_fail
- 校验：external_userid 非空、text.content ≤ 4000 字节

---

## 九、核验（KPI 验证）流程

1. MESSAGE 步骤执行后生成 `sop_execution` 记录，状态为 `verificationStatus=PENDING`
2. 调用 `POST /execution/{id}/verify` 触发核验
3. 后端取 `messageContent` 前 20 字符作为关键字
4. 在 `chat_record` 表中检索执行时间之后、同客户的、内容匹配该关键字的记录
5. 匹配到 → `VERIFIED` + 记录 matchedChatRecordId
6. 未匹配 → `UNVERIFIED`
7. CALL/MEETING/MILESTONE 步骤的 verificationStatus 直接为 `SKIPPED`（不需要核验）

---

## 十、前端交互速查

| 场景 | 操作路径 |
|---|---|
| 生成任务 | 任务看板 → 点击"手动生成任务" |
| 查看详情 | 点击任务行 → 弹窗显示客户/任务信息 |
| MESSAGE：发消息 | 详情弹窗 → "生成消息" → SOP 弹窗 → 点"使用系统话术"或手动编辑 → "确认发送" |
| MESSAGE：不发消息 | SOP 弹窗 → textarea 留空 → "不发送消息，仅标记完成" |
| CALL：标记完成 | 详情弹窗 → "标记完成（电话）" → 填备注 → "标记完成" |
| MEETING：标记完成 | 详情弹窗 → "标记完成（会议）" → 填备注 → "标记完成" |
| MILESTONE：标记完成 | 详情弹窗 → "标记完成（里程碑）" → 填备注 → "标记完成" |
| 兜底标记 | 详情弹窗 → "标记完成"（仅 PENDING/OVERDUE，当 actionType 获取失败时显示） |
| 核验执行 | 后端接口，前端暂未对接 UI |

---

## 十一、测试清单

### A. 任务生成

- [ ] A1. 首次点击"手动生成任务"：所有客户按阶段生成任务，数量 > 0
- [ ] A2. 再次点击"手动生成任务"：无重复生成（已有 PENDING/OVERDUE 的跳过）
- [ ] A3. 不同阶段的客户看到不同任务（VIP 客户 3 步、PROSPECT 客户 4 步等）
- [ ] A4. 任务列表按 Tab（全部/待办/逾期/已完成）筛选正确
- [ ] A5. taskType 在列表中仅显示步骤标题，不显示阶段前缀

### B. 详情弹窗

- [ ] B1. 点击 PENDING 任务行 → 详情弹窗正确显示客户名称、电话、任务类型、状态等
- [ ] B2. MESSAGE 任务详情弹窗 footer：显示绿色"生成消息"按钮
- [ ] B3. CALL 任务详情弹窗 footer：显示"标记完成（电话）"按钮
- [ ] B4. MEETING 任务详情弹窗 footer：显示"标记完成（会议）"按钮
- [ ] B5. MILESTONE 任务详情弹窗 footer：显示"标记完成（里程碑）"按钮
- [ ] B6. 已完成(DONE)任务详情弹窗 footer：无操作按钮，只有"关闭"
- [ ] B7. actionType 加载失败时显示兜底"标记完成"按钮

### C. SOP 执行弹窗 — MESSAGE

- [ ] C1. 点击"生成消息" → 打开 SOP 弹窗，顶部显示指导方针（阶段标签 + 步骤标题 + 步骤说明 + actionHint）
- [ ] C2. textarea **默认空白**（没有任何预填内容）
- [ ] C3. "使用系统话术"按钮存在且可用 → 点击后 textarea 填充系统话术
- [ ] C4. textarea 支持手动编辑，字节计数器正确
- [ ] C5. 话术有内容时 → 确认按钮文案为"确认发送"
- [ ] C6. textarea 为空时 → 确认按钮文案为"不发送消息，仅标记完成"
- [ ] C7. "确认发送"：调用 send-message 接口成功 → 任务从待办中消失 → 成功提示含 msgid
- [ ] C8. "不发送消息，仅标记完成"：调用 mark-action-done 接口 → 任务标记完成
- [ ] C9. 客户无 external_userid 时 → 无法发送，显示警告 + 弹错误提示
- [ ] C10. 取消按钮：关闭弹窗，任务状态不变

### D. SOP 执行弹窗 — CALL / MEETING / MILESTONE

- [ ] D1. CALL 任务 → SOP 弹窗不显示 textarea，显示备注框
- [ ] D2. MEETING 任务 → 同上
- [ ] D3. MILESTONE 任务 → 同上
- [ ] D4. 备注框 placeholder 按类型不同（电话→"通话结果"，会议→"会议时间地点"，里程碑→"阶段备注"）
- [ ] D5. 确认按钮文案统一为"标记完成"
- [ ] D6. 点击"标记完成" → 调用 mark-action-done → 任务标记为 DONE → 成功提示

### E. 企业微信 Mock

- [ ] E1. `POST /mock-wecom/add-msg-template` 参数正确时返回 errcode=0 + msgid
- [ ] E2. external_userid 为空返回 40003
- [ ] E3. text.content 为空返回 40004
- [ ] E4. text.content 超 4000 字节返回 40005
- [ ] E5. `GET /mock-wecom/task-status/{msgid}` 返回任务进度

### F. 话术模板

- [ ] F1. sop_message_template 表共 27 条记录（6 个阶段的全部步骤）
- [ ] F2. MESSAGE 步骤的 template_content 为真实对外话术（如"亲爱的 {name}，欢迎咨询！…"）
- [ ] F3. CALL/MEETING/MILESTONE 步骤的 template_content 为空字符串
- [ ] F4. 旧版 `[内部动作] ...` 格式数据不存在于表中（启动时自动检测并清理）

### G. 核验（KPI 验证）

- [ ] G1. MESSAGE 执行后 sop_execution.verificationStatus = PENDING
- [ ] G2. 调用 verify 接口 → 无匹配聊天记录 → UNVERIFIED
- [ ] G3. 注入一条匹配聊天记录后再调用 → VERIFIED + matchedChatRecordId 已填充
- [ ] G4. CALL/MEETING/MILESTONE 执行后 verificationStatus = SKIPPED

### H. 边界 & 回归

- [ ] H1. 前后端重启后任务数据不丢失
- [ ] H2. 旧 `PUT /follow-task/{taskId}/done` 兜底仍可用
- [ ] H3. 页面刷新后任务列表重新加载正确
- [ ] H4. SOP 弹窗打开→关闭→再打开时 textarea 恢复空白（不残留上次内容）
- [ ] H5. 弹窗间切换时不嵌套（详情弹窗先关，SOP 弹窗再开）
- [ ] H6. 非 MESSAGE 任务调用 send-message 接口应返回合理错误
- [ ] H7. MESSAGE 任务调 mark-action-done 应被拒绝（后端校验，前端不触发此路径）

---

## 十二、V2.3 新增测试项（数据库化模板 + 标签优先判定）

### I. 数据库化步骤模板

- [ ] I1. `sop_step_template` 表存在且 6 个阶段（NEW_CUSTOMER, ENGAGED, LOYAL_CUSTOMER, DORMANT, PROSPECT, VIP）共 27 条记录
- [ ] I2. 启动日志输出 "已加载阶段 X 的 N 个步骤模板到缓存" 6 次（每阶段一次）
- [ ] I3. 修改数据库中某条模板的 title（后台直接改），调用 `GET /sop/customer/{id}` 验证仍返回**旧的**步骤（命中缓存，1 小时内生效）
- [ ] I4. 数据库中删除某条模板（`deleted=1`），调用 API 验证该步骤不再返回（下次缓存失效后）
- [ ] I5. 数据库中给某阶段新增一条 `enabled=1` 的步骤，调用 API 验证该阶段步骤数 +1
- [ ] I6. VIP 阶段返回 3 步、PROSPECT 返回 4 步、其他 4 个阶段返回 5 步
- [ ] I7. 启动日志中"缓存未命中"+"缓存命中"交替出现，重复调用同一客户 API 时**第二次起无 DB 查询日志**

### J. 标签优先阶段判定

> 阶段判定顺序：先看标签（最高优先级），再看行为。任一标签匹配后立即返回对应阶段，不再走行为分支。

- [ ] J1. 客户有 "VIP" 标签（任意名称含 VIP 字符串），无论其他行为指标（亲密分、成交概率、复购次数等），调用 `GET /sop/customer/{id}` 返回 `stage=VIP`、`stageLabel="VIP 客户"`
- [ ] J2. 客户有 "老客" 标签 → 返回 `stage=LOYAL_CUSTOMER`
- [ ] J3. 客户有 "忠实" 标签 → 返回 `stage=LOYAL_CUSTOMER`
- [ ] J4. 客户有 "沉睡" 或 "休眠" 标签 → 返回 `stage=DORMANT`
- [ ] J5. 客户有 "熟络" 或 "活跃" 标签 → 返回 `stage=ENGAGED`
- [ ] J6. 客户有 "新客" 标签 → 返回 `stage=NEW_CUSTOMER`
- [ ] J7. 客户有 "潜在" 标签 → 返回 `stage=PROSPECT`
- [ ] J8. 客户有多个标签，VIP 标签优先于其他标签（"VIP" + "沉睡" → VIP）
- [ ] J9. 客户没有任何匹配标签，90 天无联系 → 走行为判定，返回 `stage=DORMANT`（回归测试）
- [ ] J10. 客户没有任何匹配标签，亲密分≥70 + 复购≥3 + 成交≥1000 → 走行为判定，返回 `stage=LOYAL_CUSTOMER`（回归测试）
- [ ] J11. 客户没有任何标签且无聊天记录 → 走行为判定，返回 `stage=PROSPECT`（默认阶段）
- [ ] J12. 客户标签中存在不匹配关键词的普通标签（如"重要"、"待跟进"）→ 走行为判定，不应被错误归类
- [ ] J13. 标签查询 SQL 异常时（如临时表缺失），降级到行为判定（`assessStageByTag` 异常被 catch，日志输出"标签查询失败，降级到行为判定"）

### K. 兼容性回归（数据库化模板后旧功能仍正常）

- [ ] K1. 调用 `GET /follow-task/{taskId}/sop-preview` 仍能正确返回 `actionType`、`actionTypeLabel`、`priority`、`systemMessageTemplate`
- [ ] K2. 调用 `POST /follow-task/{taskId}/send-message` 仍能成功（验证 `findStepTemplate(stage, stepTitle)` 在模板改为 DB 后仍能查到）
- [ ] K3. `POST /follow-task/generate` 生成的 `FollowTask.taskType` 格式仍为 `STAGE:title`（依赖 `findStepTemplate` 找步骤）
- [ ] K4. 6 阶段步骤顺序与 V2.2 一致（`stepOrder` 升序）
- [ ] K5. 步骤标题、说明、actionType、priority、dueDays 与 V2.2 硬编码数据一致（仅存储位置变化，行为不变）
