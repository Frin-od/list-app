# FollowTask 跟进任务模块 — 改进要求表

> 版本：V2.4 | 日期：2026-06-10
>
> **V2.4 改进目标**: 修复跟进任务模块的 4 类问题 — 数据隔离、任务合并、选择式生成、历史脏数据清理。
>
> **目标读者**: 开发 agent / 接手维护者。读完即可上手改造，验收方式以文末测试用例为准。

---

## 一、现状问题（已核实，含证据）

### 问题 1: 数据隔离缺失 ❌ P0

`FollowTaskServiceImpl.generateTasks()` 第 60-65 行：

```java
List<Customer> allCustomers = customerMapper.selectList(
        new QueryWrapper<Customer>().eq("deleted", 0));
for (Customer customer : allCustomers) {
    totalCreated += generateTasksForCustomer(customer, now, pendingTaskMap);
}
```

**问题**: 遍历全表所有 `deleted=0` 的客户，**完全没按 `create_by` 过滤**。

**对比** — 客户接口已正确隔离：
- `CustomerServiceImpl.java:122-127` 列表：`create_by = #{currentUserId}` (非 admin)
- `SopController.java:56-62` 详情：`currentUserId.equals(customer.getCreateBy())` 校验

**数据库现状证据**:
- `customer` 表 30 条，跨 5 个 `create_by` (NULL, 1, 2, 9, 10)
- 其中 `create_by=NULL` 的 14 条早期导入数据，**任何用户视角下都隐形**
- 隔离后，实际可见客户数 ≈ 16 条

**已临时清空**:
```sql
UPDATE follow_task SET deleted=1, update_time=NOW() WHERE deleted=0;  -- 195 → 0
```

### 问题 2: 一客户多任务（99+） ❌ P0

`FollowTaskServiceImpl.generateTasksForCustomer` 第 88-108 行对每个 SOP step 都建一条 PENDING，**无任何去重**。

**数据库证据**:
- `customer_id=2` 持有 9 条 PENDING
- 12 个其他客户各 7 条 PENDING

**根因**: 没有"每客户每阶段主任务"的概念，5 步 SOP 步骤全暴露给用户。

### 问题 3: 老 taskType 与 title 不一致 ❌ P0

**数据库证据**:
- `PROSPECT:转入新客/熟络 SOP` = 32 条（含半角空格）
- `PROSPECT:转入新客/熟络SOP` = 27 条（全角连接）
- `LOW_INTIMACY` = 21 条（V2.1 老类型）
- `INTERVAL` = 19 条
- `FIRST_CONTACT` = 4 条

**根因**: `buildTaskType` 仅做 `STAGE:title` 拼接，title 字符串差异即视为新任务。

### 问题 4: 无选择式生成 ❌ P1

`POST /follow-task/generate` 当前不接任何 body，所有客户一次性生成 → 用户无控制权。

**前端证据**: `TaskDashboard.vue:228-241` `handleGenerate()` 直接 `await generateTasks()`，无选客户弹窗。

---

## 二、改进项清单

| 编号 | 主题 | 优先级 | 估时 |
|------|------|--------|------|
| 1 | FollowTask 数据隔离 | P0 | 0.5d |
| 2 | 任务合并 + 优先级 | P0 | 1d |
| 3 | 选择式生成 | P1 | 1d |
| 4 | 清理历史 taskType | P0 | 0.5d |
| 5 | FollowTask 实体改造 | P0 | 0.5d |
| 6 | 测试用例补充 | P1 | 0.5d |

---

## 三、详细设计

### 改进项 1: FollowTask 数据隔离

**目标**: 普通用户只能看到/操作自己 create 的客户的跟进任务；admin 看全量。

**后端改动**:

| 文件 | 改动 |
|---|---|
| `FollowTaskServiceImpl.java` `generateTasks` | 接受新参数 `operatorId: Long`（必填）、`isAdmin: boolean`、`customerIds: List<Long>`（可空）。重写 `customerMapper.selectList` 谓词：<br/>- admin + customerIds 空 → `deleted=0`<br/>- admin + customerIds 非空 → `selectBatchIds` 后 admin 通过<br/>- 普通用户 + customerIds 空 → `deleted=0 AND create_by=#{operatorId}`<br/>- 普通用户 + customerIds 非空 → `selectBatchIds` 再在内存里按 createBy 过滤（越权 ID 静默跳过，不报错避免泄露存在性） |
| `FollowTaskServiceImpl.java` `getTasksByStatus` / `getAllTasks` | 增加 `operatorId` 与 `isAdmin` 参数 |
| `FollowTaskMapper.java` | 新增 `selectByStatusWithCustomerAndOwner(status, ownerUserId)` 与 `selectAllWithCustomerAndOwner(ownerUserId)`；原 `selectByStatusWithCustomer` 保留供 admin 路径。SQL 末尾追加 `AND c.create_by = #{ownerUserId}`（admin 调用时传 -1L 跳过此条件，用 `Choose` 或 `if` 标签实现）|
| `FollowTaskController.java:62-66` `generate()` | 接收 `@RequestBody(required=false) Map<String,Object> body`，从 body 取 `customerIds`（List<Long>），从 `UserContext` 取 userId 与 role，传给 service |
| `FollowTaskController.java:68-74` `list` | 同样按当前用户 role 决定调用哪条 SQL |

**复用现成模式**:
- `SopController.java:56-62` "先按 ID 查实体，再校验 createBy" — 适用于单 ID 接口
- `CustomerServiceImpl.java:122-127` QueryWrapper 加 `eq("create_by", currentUserId)` — 适用于列表查询

**新增 Service 方法签名**:
```java
int generateTasks(Long operatorId, boolean isAdmin, List<Long> customerIds);
List<FollowTask> getTasksByStatus(String status, Long operatorId, boolean isAdmin);
List<FollowTask> getAllTasks(Long operatorId, boolean isAdmin);
```

**Controller 注入 userId 工具方法**: 复用 `SopController.java:70-77` 私有 `getCurrentUserId()`，可抽取到 `UserContext` 中为 `getCurrentUserId(UserMapper)` 静态工具以避免三处重复（**这是可选重构，不阻塞本次**）。

---

### 改进项 2: 任务合并 + 优先级

**目标**: 同一客户同一阶段的多个 SOP 步骤任务，**每阶段只保留 1 条 PENDING 主任务**（最高优先级），其余转入"建议任务"隐藏态（DB 落表，UI 默认不显示，可 promote）。

**表结构变更** — 新建 `sql/migrations/015_followtask_priority_hidden.sql`:

```sql
ALTER TABLE follow_task
  ADD COLUMN priority VARCHAR(10) NOT NULL DEFAULT 'MEDIUM'
    COMMENT 'HIGH/MEDIUM/LOW 来自 SopStepVO.priority' AFTER status,
  ADD COLUMN hidden TINYINT NOT NULL DEFAULT 0
    COMMENT '建议任务隐藏态: 0=主任务 1=被合并隐藏' AFTER priority,
  ADD INDEX idx_customer_hidden (customer_id, hidden, status);
```

**FollowTask 实体** — `FollowTask.java` 增加:

```java
private String priority;   // HIGH / MEDIUM / LOW
private Integer hidden;    // 0 = 主任务, 1 = 建议任务
// getter / setter
```

**后端改动**:

| 文件 | 改动 |
|---|---|
| `FollowTaskServiceImpl.java` `generateTasksForCustomer` | 改写：遍历 steps → 按 `customerId + stage` 分组（`Map<String, List<SopStepVO>>`），每组内按优先级排序（`HIGH > MEDIUM > LOW`，同优先级按 `stepOrder` 升序）。**只 insert 第 1 条**为 `PENDING + hidden=0 + priority=该 step 的 priority`，**其余 insert**为 `PENDING + hidden=1 + priority=对应 step` 且 `triggerTime` 为主任务 triggerTime + 1 天（避免同日堆积）。返回时记录 `suggestedHidden` 计数 |
| `FollowTaskServiceImpl.java` `getTasksByStatus` / `getAllTasks` 默认 SQL | 末尾加 `AND hidden = 0` |
| 新增 `FollowTaskService.getSuggestedTasks(customerId, operatorId, isAdmin)` | 返回某客户 `hidden=1` 的建议任务列表（按 priority + triggerTime 排序），带数据隔离 |
| 新增 `FollowTaskService.promoteSuggestedTask(taskId, operatorId, isAdmin)` | promote 一条建议任务为该客户同 stage 的主任务：<br/>1. 查 task 拿 customerId + stage（解析 taskType 头）<br/>2. 校验：operatorId 是否能访问该 customer（越权返回 403）<br/>3. 找当前主任务（同 customerId + stage 解析 + hidden=0）→ hidden=1<br/>4. 当前建议任务 hidden=0 + priority 替换为 HIGH（因为是用户主动选的）<br/>事务保证原子性 |
| `FollowTaskController.java` | 新增 `GET /follow-task/suggested?customerId=X` 与 `POST /follow-task/{taskId}/promote` |

**前端改动**:

- `TaskDashboard.vue` 顶栏 action-bar 加角标:
  ```html
  <el-badge :value="suggestedCount" v-if="suggestedCount > 0">
    <el-button @click="suggestedDrawerVisible = true">💡 建议任务</el-button>
  </el-badge>
  ```
- 抽屉组件 `TaskSuggestedDrawer.vue`:
  - 列出所有 `hidden=1` 的建议任务（按客户分组）
  - 每行 "采用" 按钮调 promote API
- 任务列表底部加 "显示建议任务" 开关（默认关，开后任务表显示 hidden=1 灰色行）

---

### 改进项 3: 选择式生成

**目标**: `POST /follow-task/generate` 接受 `customerIds: List<Long>`（可空）。空 = 按改进项 1 走默认隔离全量；非空 = 仅对指定客户生成。

**后端改动**:

| 改动点 | 细节 |
|---|---|
| `FollowTaskController.java:62-66` `generate()` | body 改为 `Map<String,Object>`，取 `customerIds`（List<Long>），取当前 userId/role，传给 service |
| `FollowTaskServiceImpl.java:46` `generateTasks` | 新签名 `generateTasks(Long operatorId, boolean isAdmin, List<Long> customerIds)` |
| 返回结构变更 | 不再返回 `Integer`，改 `Map<String,Object>`:<br/>`{ "created": N, "skipped": M, "suggestedHidden": K, "processedCustomerIds": [1,2,3] }` |

**前端改动**:

`TaskDashboard.vue:11-14` "手动生成任务" 按钮 → 改成打开 `GenerateTaskDialog.vue`:

- 默认勾选全部"我的客户"（从 `getCustomerList()` 拉，自动带隔离）
- 支持搜索（按 name/phone）、多选、全不选
- 底部 "为选中 N 个客户生成任务" 按钮
- 提交后弹"本次结果"对话框，列出 `created / skipped / suggestedHidden` 与涉及的客户
- 空状态页 `:94-96` 同样走此弹窗

**新建** `frontend/src/components/sop/GenerateTaskDialog.vue`:
- 用 `el-dialog` + `el-transfer` 或 `el-select multiple`（推荐后者，UX 更直观）
- 客户数据来源: `getCustomerList()`（`frontend/src/api/customer.js:28`），已带权限隔离
- 提交 API: `generateTasks({ customerIds: [...] })`（需在 `frontend/src/api/task.js:3-5` 改为接受参数）

---

### 改进项 4: 清理历史 taskType 数据

**新建** `sql/migrations/014_cleanup_legacy_task_types.sql`:

```sql
-- 1) 软删老 taskType（V2.1 之前的）
UPDATE follow_task SET deleted=1, update_time=NOW()
WHERE deleted=0 AND task_type IN ('FIRST_CONTACT','INTERVAL','LOW_INTIMACY');

-- 2) 修复空格不一致的重复 taskType
-- 把 "PROSPECT:转入新客/熟络SOP" 合并到 "PROSPECT:转入新客/熟络 SOP"
UPDATE follow_task SET task_type='PROSPECT:转入新客/熟络 SOP',
    update_time=NOW()
WHERE deleted=0 AND task_type='PROSPECT:转入新客/熟络SOP';

-- 3) （可选）类似修复其他 title: 跑完后查
-- SELECT task_type, COUNT(*) FROM follow_task WHERE deleted=0
-- GROUP BY task_type HAVING COUNT(*) > 1
-- 人工判断哪些是 title 差异导致的"伪重复"
```

**代码层** — `FollowTaskServiceImpl.buildTaskType` 增加 normalize:

```java
private String buildTaskType(String stage, String title) {
    String normalizedTitle = title == null ? "" : title.replaceAll("\\s+", " ").trim();
    String combined = (stage == null ? "SOP" : stage) + ":" + normalizedTitle;
    if (combined.length() > TASK_TYPE_MAX_LEN) {
        combined = combined.substring(0, TASK_TYPE_MAX_LEN);
    }
    return combined;
}
```

并加日志（任务生成时记录 `stage=XX, title=YY` 用于排查后续新发现的重复）。

---

### 改进项 5: FollowTask 实体改造

**文件**: `backend/src/main/java/com/example/crm/entity/FollowTask.java`

按 git status 显示这个文件已被修改（diff 状态），但当前磁盘内容未含 `priority`/`hidden` 字段。

**操作步骤**:
1. `git diff HEAD -- backend/src/main/java/com/example/crm/entity/FollowTask.java` 查看当前未提交变更
2. 在现有字段末尾（`deleted` 之后）追加:

```java
/** 优先级 HIGH/MEDIUM/LOW 来自 SopStepVO.priority */
private String priority;

/** 建议任务隐藏态: 0=主任务 1=被合并隐藏 */
private Integer hidden;

public String getPriority() { return priority; }
public void setPriority(String priority) { this.priority = priority; }
public Integer getHidden() { return hidden; }
public void setHidden(Integer hidden) { this.hidden = hidden; }
```

3. **不动** `taskType` 字段的 VARCHAR(32) 长度（已能容纳 `PROSPECT:一周一次轻触达` 21 字符）

---

### 改进项 6: 测试用例补充

**新建** `docs/test-scripts/v2.4-followtask-test.sh`（参照 V2.3 脚本风格），覆盖:

| 编号 | 场景 | 预期 |
|------|------|------|
| T1 | admin 调 `POST /follow-task/generate` 不带 body | 200, `created = admin 可见客户数 × 6 阶段` 中实际非 0 的客户数（按合并后每客户每阶段 1 条主任务）|
| T2 | testuser 调 `POST /follow-task/generate` 不带 body | 200, `created` 只包含 testuser 自己 create 的客户的（`create_by=9`），**不包含** admin / manager 创建的客户 |
| T3 | testuser 越权传 `customerIds=[1,2,3]`（其中 id=2 是 manager 创建的）| 200, `processedCustomerIds` 中**不含 2**，静默跳过 |
| T4 | 同一 admin 连续点 2 次生成 | 第二次 `created=0, skipped>=第一次 created` |
| T5 | 弹窗勾选 2 个客户 → 生成 | 200, `created=2`, `suggestedHidden=8`（每客户 5 步 - 1 主任务 = 4 隐藏；如勾的是 VIP 客户则 `created=2, suggestedHidden=4`）|
| T6 | promote 一条建议任务 | 该任务 `hidden=0, priority='HIGH'`，原主任务 `hidden=1`；`GET /follow-task/list?status=PENDING` 自动反映 |
| T7 | 老 taskType（FIRST_CONTACT 等）已全部软删 | DB 查 `deleted=0` 中**无**这些 taskType |
| T8 | 任务列表隐藏任务默认不显示 | `GET /follow-task/list?status=PENDING` 返回的每条 `hidden=0` |
| T9 | 跨用户看不到对方任务 | admin 登录查 `GET /follow-task/list` 见全量；testuser 登录查同接口**只看到**自己 create_by 客户的；调 `GET /follow-task/{id}` 越权 ID 返回 403 |
| T10 | promote 越权任务 | testuser promote manager 客户的 hidden=1 任务 → 403 |

**测试前置**:
- 启动后端
- 准备至少 3 个客户 (1 个 admin 创建, 1 个 testuser 创建, 1 个 create_by=NULL 的种子数据)
- 用 admin / testuser 两个 token 跑

---

## 四、关键文件清单

| 操作 | 路径 |
|------|------|
| **改** | `backend/src/main/java/com/example/crm/service/impl/FollowTaskServiceImpl.java` |
| **改** | `backend/src/main/java/com/example/crm/controller/FollowTaskController.java` |
| **改** | `backend/src/main/java/com/example/crm/dao/FollowTaskMapper.java` |
| **改** | `backend/src/main/java/com/example/crm/entity/FollowTask.java` |
| **改** | `frontend/src/views/TaskDashboard.vue` |
| **改** | `frontend/src/api/task.js` (generateTasks 接受 body) |
| **新建** | `frontend/src/components/sop/GenerateTaskDialog.vue` |
| **新建** | `frontend/src/components/sop/TaskSuggestedDrawer.vue` |
| **新建** | `sql/migrations/014_cleanup_legacy_task_types.sql` |
| **新建** | `sql/migrations/015_followtask_priority_hidden.sql` |
| **新建** | `docs/test-scripts/v2.4-followtask-test.sh` |

---

## 五、复用的现有模式

| 用途 | 文件:行 | 代码片段 |
|---|---|---|
| 客户隔离 QueryWrapper | `CustomerServiceImpl.java:122-127` | `new QueryWrapper<Customer>().eq("deleted", 0).eq("create_by", currentUserId)` |
| 客户隔离单 ID 校验 | `SopController.java:56-62` | 查实体 → `currentUserId.equals(customer.getCreateBy())` 校验 |
| 取当前 userId 工具 | `SopController.java:70-77` | `UserContext.getCurrentUsername() → userMapper.selectByUsername` |
| isAdmin 判定 | `UserContext.java:45-49` | 基于 `role` claim（不基于 username）|
| 我的客户列表 API | `frontend/src/api/customer.js:28` | `getCustomerList()` 已带隔离 |
| 任务进度展示 | `TaskDashboard.vue:228-241` | handleGenerate 现有 loading + toast 模式 |
| 数据库迁移脚手架 | `DatabaseMigrationRunner.java` | `CommandLineRunner` 自动建表模式 |

---

## 六、验收标准

全部通过则视为 V2.4 完成：

- [ ] T1-T10 测试用例全部通过
- [ ] 前端选择客户弹窗可用，支持搜索 + 多选
- [ ] "建议任务"角标显示正确（按当前用户隔离）
- [ ] 任务详情弹窗仍能正常显示（V2.2 / V2.3 现有功能不回归）
- [ ] 数据库 follow_task 中**无**老 taskType 残留
- [ ] 同一客户同一阶段只有 1 条 hidden=0 的 PENDING 任务

---

## 七、交付回执模板

开发 agent 完成后回：

```
【V2.4 改进完成报告】

✅ 已完成:
- 改进项 X / Y / Z
- 新建文件: list...

📊 测试结果 (v2.4-followtask-test.sh):
- 通过: X / 10
- 失败: Y
- 失败详情: ...

📝 关键日志:
- generateTasks 启动行（含 created/suggestedHidden 计数）
- 隔离过滤后处理的客户数

⚠️ 未完成 (含原因):
...

🔄 数据库迁移已执行: yes/no
   - 014_cleanup_legacy_task_types.sql: yes/no
   - 015_followtask_priority_hidden.sql: yes/no
```

收到后我会执行回归测试，输出最终验收报告。
