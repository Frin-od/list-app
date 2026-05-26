# List-App V2.1 深度代码审阅与知识梳理

> 首席架构师: Claude Code | 日期: 2026-05-20 | 版本: V2.1

---

## 1. 宏观架构与目录解析

### 1.1 Frontend（Vue3 + Element Plus + Pinia + Vite）

```
frontend/src/
├── api/          # API 封装层 —— 每个模块文件封装一组 REST 调用
│   ├── request.js    ← Axios 实例 + 请求/响应拦截器（JWT注入、统一解包）
│   ├── tag.js        ← 标签 CRUD
│   ├── customer.js   ← 客户管理 + Mock 开关
│   ├── auth.js       ← 登录/登出
│   ├── graph.js      ← 关系图谱
│   ├── ai.js         ← AI 建议确认
│   ├── guardian.js   ← 客户关怀检测
│   ├── simulation.js ← 营销推演
│   └── sop.js        ← SOP 标准操作
├── views/        # 页面组件 —— 每个路由对应一个 View
│   ├── Dashboard.vue       ← 仪表盘（四指标卡片）
│   ├── TagManage.vue       ← 标签管理（CRUD + 导入 + 批量删除）
│   ├── CustomerList.vue    ← 客户列表
│   ├── ChatRecordView.vue  ← 聊天记录 + AI 打标
│   ├── GraphView.vue       ← ECharts 关系图谱
│   ├── Login.vue           ← 登录页
│   └── SimulationView.vue  ← 营销推演
├── components/   # 可复用组件
│   ├── common/Layout.vue   ← 侧边栏 + 移动端导航
│   └── ai/AiTagModal.vue   ← AI 打标结果弹窗（双通道）
├── store/        # Pinia 全局状态
│   └── index.js  ← useUserStore: token, userInfo, isAdmin, isManager
├── router/       # Vue Router
│   └── index.js  ← 路由表 + beforeEach 权限守卫
└── composables/  # 可复用逻辑
    └── useAsync.js  ← 统一异步状态管理（loading/error）
```

**三层协作模型**：

```
┌──────────┐  调用   ┌─────────────┐  调用   ┌────────────────┐  HTTP  ┌─────────┐
│  Views   │ ──────▶ │ api/tag.js  │ ──────▶ │ request.js     │ ──────▶│ Backend │
│ 页面组件  │         │ 接口封装     │         │ Axios + 拦截器  │        │ Spring  │
└──────────┘         └─────────────┘         └────────────────┘        └─────────┘
     │                                               │
     │ 读取用户身份                                    │ 自动注入 Bearer token
     ▼                                               │ 自动解包 response.data
┌──────────┐                                         │ 401 → 自动跳转登录
│  store/  │◄────────────────────────────────────────┘
│ Pinia    │  token / userInfo 持久化到 localStorage
└──────────┘
```

**关键数据流**：
- `request.js` 的响应拦截器自动做 `code === 200 ? return data : reject`，所以各 API 函数的调用方拿到的就是纯净的业务数据，而非 `{code, message, data}` 包装
- `store/index.js` 把 `token` 和 `userInfo` 存入 `localStorage`，页面刷新后登录态不丢失
- 路由守卫 `beforeEach` 在每次导航前检查 token，未登录用户自动跳转 `/login`

---

### 1.2 Backend（Spring Boot 2.7 + MyBatis-Plus 3.5）

```
backend/src/main/java/com/example/crm/
├── controller/   # @RestController —— 接收 HTTP 请求，调用 Service，包装 Result<T> 返回
│   ├── AuthController.java           ← 登录/登出
│   ├── TagController.java            ← 标签 CRUD + 批量删除
│   ├── TagImportController.java      ← Excel 导入 + 模板下载
│   ├── CustomerController.java       ← 客户管理 + 打标签
│   ├── DashboardController.java      ← 仪表盘四指标统计
│   ├── GraphController.java          ← 关系图谱边数据
│   ├── GraphMockDataController.java  ← 图谱演示数据注入
│   ├── AiSuggestionController.java   ← AI 打标建议
│   ├── ChatRecordController.java     ← 聊天记录导入
│   └── MockConfigController.java     ← Mock 模式切换
├── service/      # 业务接口 + 实现 —— 核心逻辑、权限判断、事务边界
│   ├── TagService.java / impl/TagServiceImpl.java            ← 公私标签分离
│   ├── TagImportService.java / impl/TagImportServiceImpl.java ← Excel 解析
│   ├── CustomerService.java / impl/CustomerServiceImpl.java   ← 客户 + 增量打标
│   ├── GraphRelationService.java / impl/GraphRelationServiceImpl.java ← 关系挖掘
│   ├── AiSuggestionService.java / impl/AiSuggestionServiceImpl.java   ← AI 打标
│   └── ...
├── dao/          # @Mapper —— MyBatis-Plus BaseMapper + 自定义 SQL 注解
│   ├── TagMapper.java       ← selectVisible(公私分离SQL)、selectByCustomerId
│   ├── CustomerMapper.java  ← countStats(合并查询)、countVipCustomers(VIP子查询)
│   ├── CustomerTagMapper.java ← 关联表CRUD + insertIgnoreBatch
│   └── UserMapper.java      ← selectByUsername
├── entity/       # @TableName —— 数据库表的一对一映射
│   ├── Tag.java         ← ownerId(NULL=公共, 非NULL=私有)
│   ├── Customer.java    ← createBy(数据隔离), lastContactTime, intimacyScore
│   ├── CustomerTag.java ← 多对多关联表
│   ├── AiSuggestion.java ← AI建议记录(JSON存储双通道标签)
│   └── User.java        ← 系统用户
├── config/       # Spring Bean 配置
│   ├── SecurityConfig.java           ← Spring Security: CORS, CSRF, 白名单, JWT过滤器
│   ├── JwtAuthenticationFilter.java   ← OncePerRequestFilter: 解析Bearer token
│   ├── JwtUtil.java                  ← JWT签发/校验/过期
│   ├── MybatisPlusConfig.java        ← 分页插件 + MetaObjectHandler(自动填充时间)
│   ├── GraphRuleEngine.java          ← 图谱规则引擎(节点分类 + 连线规则)
│   ├── DatabaseMigrationRunner.java  ← 启动时自动迁移(owner_id + sort)
│   └── AiConfig.java                 ← AI API 配置(provider, key, model)
├── common/        # 通用类
│   ├── Result.java      ← 统一响应包装 {code, message, data, timestamp}
│   ├── UserContext.java ← SecurityContext 读取工具(角色驱动 isAdmin)
│   └── BaseEntity.java  ← 公共字段基类(id, createTime, updateTime, deleted)
├── dto/           # 请求/响应 DTO
│   └── ConfirmSuggestionRequest.java ← AI 建议确认请求
└── exception/     # 异常处理
    ├── GlobalExceptionHandler.java ← @RestControllerAdvice 统一拦截
    └── BusinessException.java      ← 业务异常(可带自定义HTTP code)
```

**标准 MVC 链路**：

```
HTTP Request
  │
  ▼
JwtAuthenticationFilter  ← 解析 JWT → SecurityContextHolder
  │
  ▼
SecurityConfig           ← antMatchers 鉴权
  │
  ▼
Controller               ← 薄层: 参数校验 → 调 Service → 包装 Result<T>
  │
  ▼
Service / Impl           ← 厚层: 业务逻辑、权限判断、事务边界、DTO 转换
  │
  ▼
Mapper (DAO)             ← @Select / LambdaQueryWrapper → SQL
  │
  ▼
Entity                   ← @TableName → 表映射
  │
  ▼
MetaObjectHandler        ← INSERT 时自动填充 createTime/updateTime
```

---

## 2. 核心链路追踪 —— "创建并保存一个私有标签"

### 完整 7 步调用链

```
═══════════════════════════════════════════════════════════════
[Step 1]  TagManage.vue handleSubmit()
          用户在弹窗中填写标签名、颜色、描述，点击「确定」
          HTTP POST /api/v1/tag
          Body: {"name":"夜猫子","color":"#FF5733","description":"深夜活跃客户"}
          注意：前端没有传 ownerId —— 由后端自动注入

[Step 2]  api/tag.js → createTag(data)
          request.post('/tag', data)
          → axios 自动拼接 baseURL = /api/v1
          → 完整路径: POST /api/v1/tag

[Step 3]  request.js 请求拦截器
          ① 从 Pinia store 读取 userStore.token
          ② 注入 Header: Authorization: Bearer eyJhbG...
          ③ 发送 HTTP 请求到 Vite 代理 → localhost:8081

[Step 4]  JwtAuthenticationFilter
          ① 从 Authorization header 提取 Bearer token
          ② JwtUtil.validateToken() → 校验签名 + 过期
          ③ 解析: username="specialist", role="specialist"
          ④ SecurityContextHolder.setAuthentication(...)
          ⑤ SecurityConfig 检查: /api/v1/tag 需要认证 ✓

[Step 5]  TagController.save(@RequestBody Tag tag)
          return Result.success(tagService.save(tag));
          控制器只做一件事：调用 Service，包装 Result

[Step 6]  TagServiceImpl.save(Tag tag)          ← 核心业务逻辑
          ┌─────────────────────────────────────────────┐
          │ if (tag.getOwnerId() == null) {             │
          │     // 用户没传 ownerId → 自动设为私有标签   │
          │     Long currentUserId = getCurrentUserId()  │
          │         → UserContext.getCurrentUsername()   │
          │         → userMapper.selectByUsername()      │
          │         → 返回 userId=3 (specialist)         │
          │                                              │
          │     // 防御性校验                            │
          │     if (currentUserId == null && !isAdmin)   │
          │         throw BusinessException(400, "..." ) │
          │                                              │
          │     tag.setOwnerId(3)  // ← 核心：注入归属   │
          │ }                                            │
          │ return super.save(tag) // MyBatis-Plus 插入  │
          └─────────────────────────────────────────────┘

[Step 7]  MyBatis-Plus BaseMapper.insert(tag)
          MetaObjectHandler.insertFill()
            → createTime = LocalDateTime.now()
            → updateTime = LocalDateTime.now()
          SQL:
          INSERT INTO tag (name, color, description, owner_id,
                           create_time, update_time, deleted)
          VALUES ('夜猫子', '#FF5733', '深夜活跃客户', 3,
                  '2026-05-20T10:30:00', '2026-05-20T10:30:00', 0)
═══════════════════════════════════════════════════════════════
```

**关键权限节点**：
- `getCurrentUserId()` 是数据隔离的核心 —— 从 JWT 取 username → 查 sys_user 表 → 得到 userId → 写入 owner_id
- 管理员（username="manager" 或 role="admin"）可不设 ownerId（创建公共标签）
- `MetaObjectHandler` 自动填充时间字段，业务代码无需手动 set

---

## 3. 核心模块职责说明

### 3.1 UserContext / SecurityConfig —— 登录态与权限

```
用户登录 → AuthController → JwtUtil.generateToken(username, role) → 返回 JWT
     │
     ▼
浏览器存 localStorage → 每次请求 axios 自动带 Bearer token
     │
     ▼
JwtAuthenticationFilter (OncePerRequestFilter)
  ├─ 提取 Authorization header
  ├─ JwtUtil.validateToken() → 校验签名 + 过期
  ├─ 解析 username + role
  ├─ SecurityContextHolder.setAuthentication(username, "ROLE_" + role)
  └─ 放行 (不直接发 401, 留给 SecurityConfig 处理)

SecurityConfig.filterChain()
  ├─ 白名单: /auth/**, /health, /wecom/callback, /mock/**
  └─ 其余全部需要认证

UserContext (静态工具类)
  ├─ getCurrentUsername() → SecurityContext.getAuthentication().getPrincipal()
  ├─ getCurrentUserRole() → authorities 中提取 role (去掉 ROLE_ 前缀)
  └─ isAdmin() → role == "admin" || role == "manager" (角色驱动)
```

### 3.2 TagServiceImpl —— 公私标签分离

**三个核心方法**：

| 方法 | 逻辑 |
|------|------|
| `list()` | `isAdmin → null(全量)` 否则 `userId → selectVisible(userId)` |
| `save(tag)` | `tag.ownerId == null` 时自动注入 `currentUserId`，管理员也可显式传 null 创公共标签 |
| `removeByIdWithAuth(id)` | 查 `tag.getOwnerId()`: null → 仅管理员可删；非null → 仅创建者或管理员可删 |

**selectVisible SQL**（`TagMapper.java`）：
```sql
SELECT * FROM tag WHERE deleted = 0
<if test='userId != null'>
  AND (owner_id IS NULL OR owner_id = #{userId})
</if>
ORDER BY create_time DESC
```

### 3.3 DashboardController —— 数据隔离统计

四个指标，3 次 DB 查询（已从原始 5 次优化）：

| 指标 | 查询方法 | 过滤条件 |
|------|---------|----------|
| 客户总数 + 本月新增 | `customerMapper.countStats(userId, startOfMonth)` | `WHERE create_by = :userId` + `SUM(CASE WHEN...)` |
| 标签数量 | `tagMapper.selectCount(tagQuery)` | `WHERE (owner_id IS NULL OR owner_id = :userId)` |
| VIP 客户数 | `customerMapper.countVipCustomers(userId)` | 三表 JOIN 子查询，`WHERE c.create_by = :userId` |

`filterUserId = (isAdmin) ? null : currentUserId` — 管理员 null 时所有 WHERE 跳过。

### 3.4 GraphRelationServiceImpl —— 客户隐性关系挖掘

```
analyzeGraph()
  ├─ loadCustomersForCurrentUser()  ← 数据隔离 (WHERE create_by = ?)
  ├─ buildCustomerTagMap()          ← 仅加载可见客户的标签
  ├─ GraphRuleEngine.classifyNode() ← 规则引擎分类
  │    ├─ 高净值 + lastContactTime.hour >= 22 → NIGHT_OWL (金色)
  │    └─ 比价 + intimacyScore < 30             → LOW_EFFICIENCY (灰色)
  ├─ 夜猫子节点两两连线 → NIGHT_OWL_GROUP (金色粗线 width=4)
  └─ 旧逻辑: 同手机尾号 + 同"广州"标签 → SUSPECTED_COLLEAGUE (绿色)
```

---

## 4. 代码注释与优化建议

### 4.1 TagServiceImpl.java —— 逐段注释

```java
/**
 * 标签服务实现 —— 公私标签分离的核心
 *
 * 三条核心规则:
 *   list()                   → 管理员看全量, 普通用户看公共+自己的
 *   save(tag)                → 自动注入 ownerId = 当前用户 (私有标签)
 *   removeByIdWithAuth(id)   → 公共标签仅管理员可删, 私有标签仅创建者可删
 */
@Service
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    // ===== 列表查询: 公私分离 =====
    @Override
    public List<Tag> list() {
        // resolveUserIdForQuery():
        //   isAdmin → null (SQL 中不附加 AND 条件, 全量返回)
        //   nonAdmin → getCurrentUserId() (WHERE owner_id IS NULL OR owner_id = ?)
        Long userId = resolveUserIdForQuery();
        return tagMapper.selectVisible(userId);  // 动态 SQL: 管理员跳过 WHERE
    }

    // ===== 创建: 自动注入 owner =====
    @Override
    public boolean save(Tag tag) {
        if (tag.getOwnerId() == null) {                     // 前端未传 ownerId
            Long currentUserId = getCurrentUserId();          // JWT → username → DB userId
            if (currentUserId == null && !UserContext.isAdmin()) {
                throw new BusinessException(400, "用户信息缺失..."); // 防御性校验
            }
            tag.setOwnerId(currentUserId);                   // ← 核心: 绑定归属
        }
        return super.save(tag);                              // MyBatis-Plus INSERT
    }

    // ===== 删除: 权限校验 =====
    public boolean removeByIdWithAuth(Long id) {
        Tag tag = this.getById(id);
        if (tag.getOwnerId() == null) {                      // 公共标签
            if (!isAdmin) throw new RuntimeException("仅管理员可删除");
        } else {                                             // 私有标签
            if (!isAdmin && !tag.getOwnerId().equals(currentUserId))
                throw new RuntimeException("仅创建者可删除");
        }
        return super.removeById(id);                         // MyBatis-Plus DELETE
    }

    // ===== 用户 ID 解析 (JWT → username → sys_user → userId) =====
    private Long getCurrentUserId() {
        String username = UserContext.getCurrentUsername().orElse(null);
        if (username == null) return null;
        User user = userMapper.selectByUsername(username);   // SQL: SELECT * FROM sys_user WHERE username=?
        return user != null ? user.getId() : null;
    }
}
```

### 4.2 DashboardController.java —— 逐段注释

```java
@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        // ① 解析当前用户身份
        Long currentUserId = getCurrentUserId();    // JWT → DB userId
        boolean isAdmin = UserContext.isAdmin();    // role == "admin" || "manager"

        // ② 构造过滤参数（管理员传 null = 不限制）
        Long filterUserId = (!isAdmin && currentUserId != null) ? currentUserId : null;

        // ③ 统计 A: 客户总数 + 本月新增 —— 1 次 SQL (SUM + CASE WHEN)
        LocalDateTime startOfMonth = LocalDateTime.now()
            .with(TemporalAdjusters.firstDayOfMonth()).toLocalDate().atStartOfDay();
        Map<String, Object> cs = customerMapper.countStats(filterUserId, startOfMonth);
        stats.put("customerCount", cs.getOrDefault("total", 0L));
        stats.put("thisMonthNew", cs.getOrDefault("monthNew", 0L));

        // ④ 统计 B: 标签数量 —— 公私分离 (owner_id IS NULL OR owner_id = ?)
        LambdaQueryWrapper<Tag> tagQuery = new LambdaQueryWrapper<>();
        tagQuery.eq(Tag::getDeleted, 0);
        if (!isAdmin && currentUserId != null) {
            tagQuery.and(w -> w.isNull(Tag::getOwnerId).or().eq(Tag::getOwnerId, currentUserId));
        }
        stats.put("tagCount", tagMapper.selectCount(tagQuery));

        // ⑤ 统计 C: VIP 客户数 —— 1 次 SQL (三表 JOIN)
        stats.put("vipCount", customerMapper.countVipCustomers(filterUserId));

        return Result.success(stats);
    }
}
```

### 4.3 TagManage.vue —— 逐段注释

```vue
<script setup>
// ===== 删除权限判断 =====
// 公共标签 (ownerId == null) → 仅管理员可删 → 前端禁用删除按钮
// 私有标签 (ownerId != null) → 创建者可删 → 前端显示删除按钮
const canDelete = (row) => {
  if (row.ownerId != null) return true      // 私有标签: 创建者总可删
  return userStore.isAdmin                  // 公共标签: 只有管理员
}

// ===== 创建/编辑提交 (核心链路起点) =====
const handleSubmit = async () => {
  // ① Element Plus 表单验证
  await formRef.value.validate()
  submitLoading.value = true
  if (isEdit.value) {
    await updateTag(form.id, form)           // PUT /api/v1/tag/:id
  } else {
    await createTag(form)                    // POST /api/v1/tag → TagServiceImpl.save()
  }
  // ② 保存后自动退出编辑模式 + 刷新列表
  dialogVisible.value = false
  if (batchMode.value) batchMode.value = false
  fetchTags()
}

// ===== 批量删除 =====
const handleBatchDelete = async () => {
  const ids = tableRef.value?.getSelectionRows().map(r => r.id)
  await ElMessageBox.confirm(...)
  const result = await request.post('/tag/batch-delete', ids)
  // 后端逐条校验权限: 成功 successCount 个, 跳过 failCount 个
  ElMessage.success(result.message)
  batchMode.value = false
  fetchTags()
}

// ===== Excel 导入 =====
const handleImport = async (file) => {
  const formData = new FormData()
  formData.append('file', file.raw)          // 原始 File 对象
  const result = await fetch('/api/v1/tag/import', {
    method: 'POST',
    headers: { 'Authorization': `Bearer ${localStorage.getItem('token')}` },
    body: formData                           // multipart/form-data
  }).then(r => r.json())
  // 后端: ownerId = 当前用户, 色号可选, 标签名必填
  ElMessage.success(`导入完成: 成功 ${result.data.successCount} 个`)
}
</script>
```

---

## 5. 改进建议

三条建议中前两条已在 V2.1 实现，第三条仍待日后处理。

### ✅ 建议 1: `UserContext.isAdmin()` — 已改为角色驱动

**已实现**: `isAdmin()` 从 `username == "manager"` 改为 `role == "admin" || role == "manager"`，支持多管理员账号。

### ✅ 建议 2: Dashboard SQL 合并 — 已优化到 3 次查询

**已实现**: `countStats()` 合并客户总数+本月新增为 1 条 SQL；`countVipCustomers()` 合并 VIP 统计为 1 条三表 JOIN SQL。

### ⏳ 建议 3: 缺少集成测试

**问题**: 项目无任何自动化测试。核心链路如"创建私有标签"、"批量删除权限"、"Excel 导入"全靠手动验证。

**建议**: 为下列关键模块补测试（优先级从高到低）:

```
① CustomerMapper.countVipCustomers()     ← SQL 正确性 (JOIN + 子查询)
② TagServiceImpl.save()                  ← 私有标签 ownerId 注入
③ TagServiceImpl.removeByIdWithAuth()    ← 权限边界 (公共/私有/管理员)
④ DashboardController.getStats()         ← 4 指标数据隔离一致性
⑤ TagImportServiceImpl.importExcel()     ← 去重 + 随机颜色 + 多行解析
```

测试框架建议: `@SpringBootTest` + H2 内存数据库，可在 CI 中直接运行。

---

## 6. 数据库表关系

```
sys_user ────< customer (create_by)
                 │
                 │    ┌── owner_id (NULL=公共, 非NULL=私有)
                 │    │
tag ──────< customer_tag >──── customer
              │                    │
              └── UNIQUE(customer_id, tag_id)
```

---

## 7. API 矩阵

| 模块 | GET | POST | PUT | DELETE |
|------|-----|------|-----|--------|
| `/api/v1/tag` | list, customer/{id}, import/template | save, batch-delete, import | update/{id} | delete/{id} |
| `/api/v1/customer` | customers, search, tags/{id}, check-action | tag, batch-tag, sop/coupon | update | delete/{id} |
| `/api/v1/graph` | relations, analyze | mock/seed | - | - |
| `/api/v1/dashboard` | stats | - | - | - |
| `/api/v1/ai` | suggestion | suggest-tags, suggestion/confirm, suggestion/action | - | - |
| `/api/v1/auth` | info | login, logout | - | - |
| `/api/v1/mock` | ai-status | ai-toggle | - | - |
| `/api/v1/simulate` | - | send | - | - |

---

## 8. 总结评分

| 维度 | 评分 | 说明 |
|------|------|------|
| 架构清晰度 | ★★★★ | MVC 分层明确，前/后端通过 JWT + Axios 互通 |
| 数据隔离 | ★★★★ | 标签公私分离、仪表盘/图谱权限过滤全覆盖 |
| SQL 性能 | ★★★★ | 仪表盘从 5 次查询优化到 3 次 |
| 错误处理 | ★★★ | GlobalExceptionHandler 兜底，前端缺乏统一错误处理 |
| 测试覆盖 | ★★ | 无自动化测试 |
| 可扩展性 | ★★★ | 角色驱动已改进，无 Flyway 版本迁移 |
