# List-App 深度代码审阅与知识梳理

> 架构师: Claude Code | 日期: 2026-05-13 | 版本: V2.0

---

## 1. 宏观架构与目录解析

### Frontend（Vue3 + Element Plus + Pinia + Vite）

```
frontend/src/
├── api/          # API 封装层：统一 Axios 实例 + 按模块拆分的接口
├── views/        # 页面组件：每个路由对应一个 View
├── components/   # 可复用组件：Layout、AiTagModal 等
├── store/        # Pinia 全局状态：token、userInfo、isAdmin
├── router/       # Vue Router 路由配置 + 权限守卫
└── utils/        # 工具函数
```

**三层协作模型**：

```
Views ──调用──▶ api/tag.js ──调用──▶ request.js (Axios) ──HTTP──▶ Backend
  │                                      ▲
  │                                      │ 自动注入 Bearer token
  ▼                                      │ 自动解包 response.data
store/index.js ──提供──▶ userStore.isAdmin / userStore.token
```

- **`api/`** — 每个模块文件（`tag.js`、`customer.js`、`graph.js`）封装一组 REST 调用，全部共享同一个 Axios 实例（`request.js`）
- **`views/`** — 页面使用 `api/` 获取数据，使用 `store/` 获取用户身份，不直接操作 localStorage
- **`store/`** — Pinia 组合式 API。`token` 和 `userInfo` 持久化到 localStorage，`isAdmin` / `isManager` 是派生 computed

**路由守卫**（`router/index.js`）：
```js
router.beforeEach((to, from, next) => {
  if (!to.meta.public && !userStore.token) next('/login');
  else next();
});
```
只有 `/login` 标记为 `public: true`，其他路由全部要求 token。

**request.js Axios 拦截器**：
```js
// 请求拦截：自动注入 Bearer token
request.interceptors.request.use((config) => {
  if (userStore.token) config.headers.Authorization = `Bearer ${userStore.token}`;
  return config;
});

// 响应拦截：自动解包 data 字段；401 时清空登录态并跳转 /login
request.interceptors.response.use(
  (response) => {
    const { code, message, data } = response.data;
    if (code === 200) return data;       // 只返回 data，调用方无需解包
    else { ElMessage.error(message); return Promise.reject(new Error(message)); }
  },
  (error) => {
    if (error.response?.status === 401) { userStore.logout(); window.location.href = '/login'; }
    return Promise.reject(error);
  }
);
```

---

### Backend（Spring Boot 2.7 + MyBatis-Plus 3.5）

```
backend/src/main/java/com/example/crm/
├── controller/   # @RestController：接收 HTTP，返回 Result<T>
├── service/      # 业务接口 + impl：事务 + 权限逻辑
├── dao/          # @Mapper：MyBatis-Plus BaseMapper + 自定义 SQL
├── entity/       # @TableName：与 DB 表一一对应
├── config/       # SecurityConfig、JWT、MybatisPlus、GraphRuleEngine
├── common/       # Result<T>、UserContext、BaseEntity
├── dto/          # 请求/响应 DTO（如 ConfirmSuggestionRequest）
└── exception/    # GlobalExceptionHandler、BusinessException
```

**MVC 对应关系**：

```
HTTP Request
  │
  ▼
Controller        ← 薄层：参数校验 → 调 Service → 包装 Result
  │
  ▼
Service / Impl    ← 厚层：业务逻辑、权限判断、事务边界
  │
  ▼
Mapper (DAO)      ← 数据访问：BaseMapper<Entity> + @Select 自定义 SQL
  │
  ▼
Entity            ← ORM 映射：@TableName("tag") → tag 表
```

**特点**：没有 VO/BO 分层，Entity 直接对外暴露（`@RestController` 返回 `Tag` 实体）。优点是简洁，缺点是 DB schema 变更直接影响 API 契约。

**鉴权链路**：
```
[浏览器] ──login──▶ AuthController ──返回JWT──▶ localStorage
                         │
[每次请求] ──Bearer token──▶ JwtAuthenticationFilter
                              │ ① 解析 JWT → username + role
                              │ ② SecurityContextHolder.setAuthentication()
                              │ ③ SecurityConfig 检查 antMatchers
                              ▼
                         Controller 层
                              │
                         UserContext.getCurrentUsername()
                         UserContext.isAdmin()  → "manager" == "manager" ? true
```

---

## 2. 核心链路追踪 — "创建并保存一个私有标签"

### 完整 7 步调用链

```
[Step 1] TagManage.vue handleSubmit()
         POST /api/v1/tag
         Body: {"name":"夜猫子","color":"#FF5733","description":"深夜活跃客户"}

[Step 2] api/tag.js → createTag(data)
         request.post('/tag', data)

[Step 3] request.js 请求拦截器
         自动注入 Header: Authorization: Bearer <token>
         代理转发 → http://localhost:8081/api/v1/tag

[Step 4] JwtAuthenticationFilter.doFilterInternal()
         解析 Bearer token → extractUsername/role
         → SecurityContextHolder.setAuthentication(username, ROLE_xxx)

[Step 5] TagController.save(@RequestBody Tag tag)
         调用 tagService.save(tag)

[Step 6] TagServiceImpl.save(Tag tag)        ← 核心业务逻辑
         if (tag.getOwnerId() == null) {
             currentUserId = getCurrentUserId()
                 → UserContext.getCurrentUsername()  // 从 SecurityContext 取
                 → userMapper.selectByUsername()      // 查 sys_user 表
             if (currentUserId == null && !isAdmin)
                 throw BusinessException(400, "用户信息缺失")
             tag.setOwnerId(currentUserId)   // ← 注入 owner，变成私有标签
         }
         super.save(tag)  // → MyBatis-Plus ServiceImpl.save()

[Step 7] MyBatis-Plus BaseMapper.insert(tag)
         → MetaObjectHandler.insertFill()  // 自动填 createTime/updateTime
         → INSERT INTO tag (name, color, description, owner_id, create_time, ...)
            VALUES ('夜猫子', '#FF5733', '深夜活跃客户', 3, NOW(), ...)
```

**关键权限节点**：
- Step 6 中的 `getCurrentUserId()` 是数据隔离的核心 — 从 JWT 中取出 username，查 DB 得到 userId，塞入 ownerId
- 管理员（username="manager"）可不设 ownerId（即创建公共标签）
- `MetaObjectHandler` 在 INSERT 时自动填充 create_time/update_time，无需代码手动 set

---

## 3. 核心模块职责说明

### 3.1 TagServiceImpl — 公私标签分离

**文件**: `service/impl/TagServiceImpl.java`

```
list()
  ├─ resolveUserIdForQuery()
  │    ├─ isAdmin → null（全量）
  │    └─ nonAdmin → getCurrentUserId()
  ├─ tagMapper.selectVisible(userId)
  └─ SQL: WHERE deleted=0 AND (owner_id IS NULL OR owner_id = :userId)

save(tag)
  ├─ getCurrentUserId() → 自动注入 ownerId
  └─ INSERT INTO tag ... owner_id = currentUserId

removeByIdWithAuth(id)
  ├─ 查 tag.getOwnerId()
  ├─ null（公共） → 仅 isAdmin 可删
  └─ non-null（私有） → 仅 owner 或 isAdmin 可删
```

**selectVisible SQL**（`dao/TagMapper.java`）：
```sql
SELECT * FROM tag WHERE deleted = 0
<if test='userId != null'>
  AND (owner_id IS NULL OR owner_id = #{userId})
</if>
ORDER BY create_time DESC
```

### 3.2 DashboardController — 数据隔离统计

**文件**: `controller/DashboardController.java`

四个指标全部加了 `createBy` / `ownerId` 双层过滤：

| 指标 | 过滤条件 |
|------|----------|
| 客户总数 | `WHERE create_by = :userId` |
| 本月新增 | `WHERE create_by = :userId AND create_time >= startOfMonth` |
| 标签数量 | `WHERE (owner_id IS NULL OR owner_id = :userId)` |
| VIP客户数 | `WHERE customer.create_by = :userId` |

管理员：所有 `currentUserId` 条件全部跳过。

### 3.3 GraphRelationServiceImpl — 客户隐性关系挖掘

**文件**: `service/impl/GraphRelationServiceImpl.java`

```
analyzeGraph()
  ├─ loadCustomersForCurrentUser()  ← 数据隔离
  │    └─ WHERE create_by = :ownerFilter（非admin）
  ├─ buildCustomerTagMap(visibleCustomerIds)  ← 仅可见客户的标签
  ├─ GraphRuleEngine.classifyNode(tagNames, lastContactTime, intimacyScore)
  │    ├─ 高净值 + hour > 22 → NIGHT_OWL（金色节点）
  │    └─ 比价 + intimacy < 30 → LOW_EFFICIENCY（灰色节点）
  ├─ 夜猫子节点两两连线 → NIGHT_OWL_GROUP（金色粗线）
  └─ 保留旧逻辑：同手机尾号 + 同"广州"标签 → SUSPECTED_COLLEAGUE
```

### 3.4 AiSuggestionServiceImpl — AI 双通道打标

**文件**: `service/impl/AiSuggestionServiceImpl.java`

```
suggestTagsForCustomer(customerId)
  ├─ 获取聊天记录 → 拼接 prompt
  ├─ tagMapper.selectVisible(userId)  ← 仅从可见标签中挑选
  ├─ 构建双通道 Prompt → 调用 AI API
  ├─ AI 返回: {"existing": [...], "new": [...], "reason": "..."}
  └─ 存入 ai_suggestion 表 (PENDING)

confirmSuggestion(request)
  ├─ 输入校验 + 语义去重检测
  ├─ 新标签 → Tag 表（自动 setOwnerId）
  ├─ customerService.tagCustomerIncremental()  ← 增量打标
  └─ 更新 suggestion → ACCEPTED
```

### 3.5 UserContext / SecurityConfig — 登录态与权限

- `SecurityConfig`：白名单 `/auth/**`、`/health`、`/mock/**`，其余全部需要认证
- `JwtAuthenticationFilter`：兜底 — token 无效不抛 403，而是不设 Authentication，让 Spring Security 自己拒绝
- `UserContext.isAdmin()`：**硬编码** — 仅 username="manager" 为管理员。复杂度低但扩展性差

### 3.6 GlobalExceptionHandler — 统一异常处理

| 异常类型 | HTTP Code | 用户提示 |
|----------|-----------|----------|
| `BusinessException` | e.getCode() (默认 500) | e.getMessage() |
| `Exception`（兜底） | 500 | "系统繁忙，请稍后重试" |

---

## 4. 改进建议 — 最需要优化的 3 个地方

### 建议 1：`UserContext.isAdmin()` 硬编码 → 改为角色驱动

**现状**（`UserContext.java:37-41`）：
```java
public static boolean isAdmin() {
    return getCurrentUsername()
            .map(username -> SUPER_ADMIN_USERNAME.equals(username))
            .orElse(false);
}
```
只判断 username == "manager"。如果以后新增管理员账号，必须改代码。

**改进方案**：从 JWT 中读取 role 字段（JWT 中有 `role` claim），改为角色驱动：
```java
public static boolean isAdmin() {
    return "admin".equals(getCurrentUserRole().orElse(null));
}
```
JWT 已经携带了 `role` 字段，在 `JwtAuthenticationFilter` 中已设为 `SimpleGrantedAuthority("ROLE_" + role)`，可以直接从 SecurityContext 取 role 判断。这样 `admin` 角色也有管理员权限，而不是只有 `manager`。

### 建议 2：DashboardController 四次独立 DB 查询 → 改为单次批量查询

**现状**：`getStats()` 依次执行 5 次独立 DB 往返（4 次 selectCount + 1 次 selectList）。

**改进方案**：合并为更少的查询。

```java
// 单条 SQL 同时返回客户总数和本月新增
@Select("SELECT COUNT(*) AS total, " +
        "SUM(CASE WHEN create_time >= #{startOfMonth} THEN 1 ELSE 0 END) AS monthNew " +
        "FROM customer WHERE deleted = 0 AND create_by = #{userId}")
Map<String, Long> countCustomers(@Param("userId") Long userId,
                                  @Param("startOfMonth") LocalDateTime startOfMonth);

// VIP 客户数一条子查询搞定
@Select("SELECT COUNT(DISTINCT ct.customer_id) FROM customer_tag ct " +
        "INNER JOIN tag t ON ct.tag_id = t.id " +
        "INNER JOIN customer c ON ct.customer_id = c.id " +
        "WHERE t.name LIKE CONCAT('%', 'VIP', '%') AND t.deleted = 0 " +
        "AND c.deleted = 0 AND c.create_by = #{userId}")
long countVipCustomers(@Param("userId") Long userId);
```
从 5 次 DB 查询减少到 3 次，仪表盘加载明显更快。

### 建议 3：前端缺少全局错误处理 → 封装 useAsync composable

**现状**：每个 Vue 组件都有独立的 try/catch，错误处理代码高度重复。

**改进方案**：封装一个 `useAsync` composable：
```js
// composables/useAsync.js
import { ref } from 'vue';
export function useAsync(fn) {
  const loading = ref(false);
  const error = ref(null);
  async function execute(...args) {
    loading.value = true;
    error.value = null;
    try { return await fn(...args); }
    catch (e) { error.value = e; throw e; }
    finally { loading.value = false; }
  }
  return { loading, error, execute };
}

// 使用：
const { loading, execute: fetchTags } = useAsync(getTagList);
tagList.value = await fetchTags();
```
`loading.value` 自动管理，`error.value` 自动捕获，所有组件统一模式。

---

## 5. 项目总结

| 项 | 评分 | 说明 |
|----|------|------|
| 架构清晰度 | ★★★★ | MVC 分层明确，前/后端通过 JWT + Axios 互通 |
| 数据隔离 | ★★★★ | 标签公私分离、仪表盘/图谱权限过滤全覆盖 |
| 错误处理 | ★★★ | GlobalExceptionHandler 兜底，但前端缺乏统一错误处理 |
| 性能 | ★★★ | 仪表盘多次 DB 查询，可合并优化 |
| 可扩展性 | ★★★ | 管理员判断硬编码；无 Flyway 版本迁移 |

### 数据库表关系

```
tag ────< customer_tag >──── customer
 │                              │
 └─ owner_id（公私分离）         └─ create_by（数据隔离）

ai_suggestion ──── customer
 │
 └─ suggested_tags (JSON: {existing, new})
```

### API 矩阵

| 模块 | GET | POST | PUT | DELETE |
|------|-----|------|-----|--------|
| `/api/v1/tag` | list, customer/{id} | save, batch-delete, import | update | delete |
| `/api/v1/customer` | customers, search, tags/{id} | tag, batch-tag | update | delete |
| `/api/v1/graph` | relations, analyze | mock/seed | - | - |
| `/api/v1/dashboard` | stats | - | - | - |
| `/api/v1/ai` | suggestion | suggest-tags, confirm, action | - | - |
