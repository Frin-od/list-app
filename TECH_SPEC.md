# 📐 技术规格文档 (TECH_SPEC.md)

> **维护规则**：每次开发完成新功能后，必须更新对应章节
> **最后更新**：2026-06-10
> **文档目标读者**：AI 工程助手（无上下文接手）

---

## 1. 技术架构

### 1.1 整体架构图

```mermaid
graph TB
    subgraph Frontend["前端 (Vue 3 + Vite)"]
        FE_Vue["Vue 3 SPA<br/>(Port 3001)"]
        FE_ElementPlus["Element Plus UI"]
        FE_ECharts["ECharts 图表"]
        FE_Pinia["Pinia 状态管理"]
    end

    subgraph Backend["后端 (Spring Boot)"]
        BE_Controller["Controller Layer<br/>/api/v1/*"]
        BE_Service["Service Layer"]
        BE_DAO["DAO Layer<br/>MyBatis Plus"]
        BE_Security["Security<br/>JWT + Spring Security"]
        BE_Async["Async Tasks<br/>@Async"]
    end

    subgraph External["外部服务"]
        AI_Provider["AI Provider<br/>OpenAI/DashScope"]
        WeChat["企业微信<br/>SDK 4.6.0"]
        MySQL["MySQL 8.0<br/>(Port 3306)"]
    end

    subgraph Agent["AI Agent 工具"]
        Browser["Hermes Browser<br/>mcp__hermes_*"]
        CodeGraph["CodeGraph<br/>mcp__codegraph_*"]
        MySQL_MCP["MySQL MCP<br/>mcp__MySQL__*"]
    end

    FE_Vue -->|"HTTP/HTTPS"| BE_Controller
    FE_Vue -->|"WebSocket"| WeChat
    BE_Controller --> BE_Service
    BE_Service --> BE_DAO
    BE_DAO --> MySQL
    BE_Service --> AI_Provider
    BE_Service --> WeChat
    BE_Async --> BE_Service
    Agent -->|"| FE_Vue
    Agent -->|"| Backend
    Agent -->|"| MySQL
```

### 1.2 技术栈详情

#### 后端技术栈

| 技术 | 版本 | 用途 | 配置文件 |
|------|------|------|----------|
| Java | 17 | 编程语言 | `pom.xml` |
| Spring Boot | 2.7.18 | 应用框架 | `application.yml` |
| Spring Security | - | 安全框架 | `SecurityConfig.java` |
| MyBatis Plus | 3.5.5 | ORM | `pom.xml` |
| JWT | 0.11.5 | 认证 | `JwtUtil.java` |
| Caffeine | - | 本地缓存 | `CacheConfig.java` |
| WeChat SDK | 4.6.0 | 企业微信 | `WeComConfig.java` |
| MySQL | 8.0 | 数据库 | `application.yml` |
| EasyExcel | 3.3.3 | Excel 导入导出 | `pom.xml` |

#### 前端技术栈

| 技术 | 版本 | 用途 |
|------|------|------|
| Vue | 3.4+ | 框架 |
| Vite | 5.2+ | 构建工具 |
| Element Plus | 2.6+ | UI 组件库 |
| Pinia | 2.1+ | 状态管理 |
| Tailwind CSS | 4.3+ | CSS 框架 |
| ECharts | 6.0+ | 图表库 |
| Axios | 1.6+ | HTTP 客户端 |
| marked | 18.0+ | Markdown 渲染 |

#### AI 服务配置

| 配置项 | 值 | 说明 |
|--------|-----|------|
| Provider | OpenAI | 实际使用 DashScope 兼容接口 |
| Base URL | `https://coding.dashscope.aliyuncs.com/v1` | 阿里云 DashScope |
| Model | `qwen3.6-27b` | 模型名称 |
| Timeout | 30s | 请求超时 |
| **API Key** | `sk-7b5ab856609447c6b855d0f63be684ee` | ⚠️ 安全敏感 |

---

## 2. 项目目录结构

### 2.1 后端目录结构

```
backend/
├── src/main/java/com/example/crm/
│   ├── CrmApplication.java              # Spring Boot 启动类
│   │
│   ├── config/                          # 配置层
│   │   ├── SecurityConfig.java         # Spring Security 配置
│   │   ├── JwtAuthenticationFilter.java  # JWT 认证过滤器
│   │   ├── JwtUtil.java                 # JWT 工具类
│   │   ├── CorsConfig.java              # 跨域配置
│   │   ├── MybatisPlusConfig.java       # MyBatis Plus 配置
│   │   ├── CacheConfig.java             # Caffeine 缓存配置
│   │   ├── AsyncConfig.java            # 异步配置
│   │   ├── AiConfig.java               # AI 服务配置
│   │   ├── TrackAspect.java            # AOP 行为追踪
│   │   ├── FollowTaskScheduler.java    # 跟进任务调度器
│   │   ├── StartupScanScheduler.java    # 启动扫描调度器
│   │   ├── WeeklyProductScanScheduler.java  # 周度产品扫描
│   │   ├── GraphRuleEngine.java        # 关系图谱规则引擎
│   │   ├── DatabaseMigrationRunner.java # 数据库迁移运行器
│   │   └── RestTemplateConfig.java     # RestTemplate 配置
│   │
│   ├── controller/                      # 控制器层 (REST API)
│   │   ├── AuthController.java         # 认证 (/api/v1/auth/*)
│   │   ├── CustomerController.java     # 客户 (/api/v1/customers/*)
│   │   ├── TagController.java         # 标签 (/api/v1/tags/*)
│   │   ├── AiController.java          # AI 通用 (/api/v1/ai/*)
│   │   ├── AiRadarController.java     # 商机雷达 (/api/v1/radar/*)
│   │   ├── AiSuggestionController.java # AI 建议 (/api/v1/ai/suggestion/*)
│   │   ├── ChatRecordController.java   # 聊天记录
│   │   ├── GraphController.java       # 关系图谱
│   │   ├── MarketingController.java    # 营销
│   │   ├── SopController.java         # SOP 管理
│   │   ├── FollowTaskController.java  # 跟进任务
│   │   ├── DashboardController.java    # 仪表盘
│   │   ├── BehaviorController.java     # 行为追踪
│   │   ├── SimulationController.java   # 模拟推演
│   │   ├── WeComCallbackController.java # 企业微信回调
│   │   ├── MockPayController.java     # 模拟支付回调
│   │   ├── MockWeComController.java    # 模拟企业微信
│   │   ├── SyncController.java        # 同步控制器
│   │   ├── TagImportController.java   # 标签导入
│   │   ├── WeChatMessageController.java # 微信消息
│   │   ├── HealthController.java       # 健康检查
│   │   └── AiInsightController.java   # AI 洞察
│   │
│   ├── service/                         # 服务层接口
│   │   ├── CustomerService.java
│   │   ├── TagService.java
│   │   ├── AIService.java             # AI 通用服务
│   │   ├── AiAnalysisService.java     # AI 分析服务
│   │   ├── AiInsightService.java      # AI 洞察服务
│   │   ├── AiScriptService.java       # AI 话术服务
│   │   ├── AiSuggestionService.java    # AI 建议服务
│   │   ├── ChatRecordService.java
│   │   ├── CustomerTrackService.java
│   │   ├── DashboardService.java
│   │   ├── FollowTaskService.java
│   │   ├── GraphRelationService.java
│   │   ├── SopExecutionService.java
│   │   ├── SopService.java
│   │   └── impl/                      # 服务实现
│   │       ├── CustomerServiceImpl.java
│   │       ├── TagServiceImpl.java
│   │       ├── IntimacyCalculatorServiceImpl.java
│   │       ├── SopExecutionServiceImpl.java
│   │       ├── SopServiceImpl.java
│   │       ├── FollowTaskServiceImpl.java
│   │       ├── AiSuggestionServiceImpl.java
│   │       ├── ChatRecordServiceImpl.java
│   │       ├── CustomerTrackServiceImpl.java
│   │       ├── GraphRelationServiceImpl.java
│   │       ├── SimulationServiceImpl.java
│   │       ├── MockPayServiceImpl.java
│   │       └── WeChatMessageServiceImpl.java
│   │
│   ├── dao/                             # 数据访问层 (MyBatis Plus)
│   │   ├── CustomerMapper.java
│   │   ├── TagMapper.java
│   │   ├── CustomerTagMapper.java
│   │   ├── ChatRecordMapper.java
│   │   ├── CustomerTrackMapper.java
│   │   ├── FollowTaskMapper.java
│   │   ├── AiSuggestionMapper.java
│   │   ├── SopExecutionMapper.java
│   │   ├── SopMessageTemplateMapper.java
│   │   ├── SopStepTemplateMapper.java
│   │   └── UserMapper.java
│   │
│   ├── entity/                          # 实体类
│   │   ├── Customer.java
│   │   ├── Tag.java
│   │   ├── CustomerTag.java
│   │   ├── ChatRecord.java
│   │   ├── CustomerTrack.java
│   │   ├── FollowTask.java
│   │   ├── AiSuggestion.java
│   │   ├── SopExecution.java
│   │   ├── SopMessageTemplate.java
│   │   ├── SopStepTemplate.java
│   │   ├── User.java
│   │   ├── BaseEntity.java
│   │   └── enums/
│   │       └── RoleEnum.java
│   │
│   ├── dto/                             # 数据传输对象
│   │   ├── CustomerImportDTO.java
│   │   ├── CustomerExportDTO.java
│   │   ├── MarketingTaskDTO.java
│   │   ├── ConfirmSuggestionRequest.java
│   │   ├── ScriptGenerationDTO.java
│   │   ├── WeComCustomerDTO.java
│   │   └── MockPayNotifyDTO.java
│   │
│   ├── vo/                              # 视图对象
│   │   ├── CustomerVO.java
│   │   ├── TagVO.java
│   │   └── SopStepVO.java
│   │
│   ├── common/                          # 公共组件
│   │   ├── Result.java                # 统一响应封装
│   │   ├── UserContext.java           # 用户上下文
│   │   ├── BaseEntity.java            # 基础实体
│   │   └── TrackAction.java          # 追踪动作枚举
│   │
│   ├── exception/                       # 异常处理
│   │   ├── BusinessException.java
│   │   └── GlobalExceptionHandler.java
│   │
│   ├── async/                          # 异步任务
│   │   └── MessageTask.java
│   │
│   └── filter/                          # 过滤器
│       └── (JwtAuthenticationFilter 在 config/)
│
├── src/main/resources/
│   ├── application.yml                 # 主配置
│   ├── application-local.yml           # 本地配置
│   ├── application-dev.yml            # 开发配置
│   ├── application-prod.yml           # 生产配置
│   ├── application-ai.yml             # AI 配置 (安全敏感)
│   └── mapper/                        # MyBatis XML
│
├── pom.xml                            # Maven 配置
└── src/test/                          # 测试
```

### 2.2 前端目录结构

```
frontend/
├── src/
│   ├── main.js                        # Vue 入口
│   ├── App.vue                        # 根组件
│   │
│   ├── api/                           # API 模块
│   │   ├── request.js                # Axios 实例 + 拦截器
│   │   ├── auth.js                    # 认证 API
│   │   ├── customer.js                # 客户 API
│   │   ├── tag.js                     # 标签 API
│   │   ├── ai.js                      # AI API
│   │   ├── radar.js                   # 雷达 API
│   │   ├── graph.js                   # 图谱 API
│   │   ├── sop.js                     # SOP API
│   │   ├── task.js                    # 任务 API
│   │   ├── marketing.js               # 营销 API
│   │   ├── simulation.js              # 模拟 API
│   │   ├── behavior.js                # 行为 API
│   │   ├── dashboard.js              # 仪表盘 API
│   │   └── guardian.js               # 守护 API
│   │
│   ├── components/                     # 组件
│   │   ├── ai/                       # AI 相关组件
│   │   │   ├── AiScriptAssistant.vue  # AI 话术助手
│   │   │   ├── AiTagModal.vue        # AI 标签弹窗
│   │   │   ├── CustomerInsightPanel.vue # 客户洞察面板
│   │   │   ├── OpportunityRadarPanel.vue # 商机雷达面板
│   │   │   └── TopOpportunities.vue  # 高意向客户
│   │   ├── charts/                   # 图表组件
│   │   │   ├── PieChart.vue         # 饼图
│   │   │   └── TrendChart.vue        # 趋势图
│   │   ├── common/                   # 公共组件
│   │   │   └── Layout.vue           # 布局组件
│   │   ├── customer/                 # 客户组件
│   │   │   ├── BehaviorTimeline.vue  # 行为时间线
│   │   │   └── CustomerSopModal.vue  # 客户 SOP 弹窗
│   │   └── sop/                      # SOP 组件
│   │       ├── GenerateTaskDialog.vue # 生成任务弹窗
│   │       ├── SopMessageDialog.vue  # SOP 消息弹窗
│   │       └── TaskSuggestedDrawer.vue # 任务建议抽屉
│   │
│   ├── composables/                    # 组合式函数
│   │   └── useAsync.js              # 异步组合式函数
│   │
│   ├── router/                        # 路由配置
│   │   └── index.js                  # Vue Router
│   │
│   ├── store/                         # 状态管理
│   │   ├── index.js                  # Pinia 入口
│   │   └── customerDrawer.js         # 客户抽屉状态
│   │
│   ├── utils/                         # 工具函数
│   │   ├── auth.js                   # 认证工具
│   │   └── behaviorTracker.js        # 行为追踪工具
│   │
│   └── views/                         # 页面组件
│       ├── Login.vue                 # 登录页
│       ├── Dashboard.vue             # 首页仪表盘
│       ├── CustomerList.vue          # 客户列表
│       ├── CustomerDetail.vue        # 客户详情
│       ├── CustomerManage.vue        # 客户管理
│       ├── TagManage.vue             # 标签管理
│       ├── ChatRecordView.vue        # 聊天记录
│       ├── GraphView.vue             # 关系图谱
│       ├── MarketingWorkspace.vue     # 营销工作台
│       ├── SimulationView.vue        # 模拟推演
│       └── TaskDashboard.vue         # 任务仪表盘
│
├── index.html                         # HTML 模板
├── vite.config.js                    # Vite 配置
├── tailwind.config.js                # Tailwind 配置
├── postcss.config.js                 # PostCSS 配置
└── package.json                      # 依赖配置
```

---

## 3. 数据模型

### 3.1 核心实体

#### Customer (客户)

```java
@TableName("customer")
public class Customer extends BaseEntity {
    Long id;                    // 主键
    String name;                // 姓名
    String phone;               // 手机号
    String email;               // 邮箱
    String source;              // 来源
    Integer status;             // 状态：0-无效，1-有效
    Long ownerId;              // 归属人 ID
    String remark;              // 备注
    String customerProfile;      // AI 客户画像
    String wechatId;            // 微信唯一 ID
    String wechatNickname;      // 微信昵称
    String unionId;             // 企业微信 union_id
    String avatarUrl;           // 头像 URL
    LocalDateTime lastContactTime;    // 最后互动时间
    LocalDateTime lastAiAnalysisTime; // AI 最后分析时间
    Integer closingProbability;         // 成交概率 (0-100)
    String aiInsightSummary;            // AI 洞察摘要
    String recommendedProduct;           // 推荐产品
    String personalizedReminder;         // 个性化提醒
    Integer intimacyScore;              // 亲密度评分
    BigDecimal dealAmount;              // 累计成交金额
    Integer rebuyCount;                // 复购次数
    LocalDateTime lastDealTime;         // 最近成交时间
    Integer analysisTier;                // 分析层级 (1/2/3)
}
```

#### Tag (标签)

```java
@TableName("tag")
public class Tag {
    Long id;                    // 主键
    String name;                // 标签名 (唯一)
    String color;               // 颜色
    String description;          // 描述
    Long groupId;               // 分组 ID
    Long ownerId;               // 所有者 ID (NULL=公共)
    LocalDateTime createTime;
    LocalDateTime updateTime;
    Integer deleted;             // 软删除
}
```

#### FollowTask (跟进任务)

```java
@TableName("follow_task")
public class FollowTask extends BaseEntity {
    Long id;                    // 主键
    Long customerId;            // 客户 ID
    String taskType;            // 任务类型 "STAGE:title"
    LocalDateTime triggerTime;  // 触发时间
    String status;              // 状态 (PENDING/DONE)
    String priority;             // 优先级 HIGH/MEDIUM/LOW
    Integer hidden;              // 隐藏标记 0=主 1=隐藏
    Long sopTemplateId;         // SOP 模板 ID

    // 非持久化字段
    String customerName;
    String customerPhone;
    LocalDateTime customerLastContactTime;
    Integer customerIntimacyScore;
    String actionType;          // MESSAGE/CALL/MEETING/MILESTONE
}
```

#### SopStepTemplate (SOP 步骤模板)

```java
@TableName("sop_step_template")
public class SopStepTemplate {
    Long id;                    // 主键
    String stage;               // 阶段 VIP/DORMANT/LOYAL/ENGAGED/NEW/PROSPECT
    Integer stepOrder;          // 步骤序号
    String title;               // 步骤标题
    String description;          // 详细说明
    String actionType;          // 动作类型 MESSAGE/CALL/MEETING/MILESTONE
    String actionTypeLabel;     // 动作类型中文
    String priority;             // 优先级 HIGH/MEDIUM/LOW
    String priorityLabel;        // 优先级中文
    Integer dueDays;            // 距今 N 天执行
    Integer enabled;            // 是否启用
}
```

#### SopExecution (SOP 执行记录)

```java
@TableName("sop_execution")
public class SopExecution {
    Long id;
    Long followTaskId;          // 关联跟进任务
    Long customerId;            // 客户 ID
    String stage;               // 阶段
    String stepTitle;           // 步骤标题
    String actionType;          // 动作类型
    String messageContent;      // 消息内容
    String actionDetail;        // 动作详情
    String wecomMsgid;          // 企微消息 ID
    Integer wecomResponseCode;  // 企微响应码
    String wecomResponseMsg;     // 企微响应消息
    String status;              // SENT/FAILED
    String verificationStatus;   // PENDING/VERIFIED/UNVERIFIED/SKIPPED
    Long verificationMatchId;    // 核验匹配 ID
    LocalDateTime executedAt;   // 执行时间
    Long executedBy;            // 执行人
    LocalDateTime verificationCheckedAt; // 核验时间
}
```

#### CustomerTrack (行为追踪)

```java
@TableName("customer_track")
public class CustomerTrack {
    Long id;
    Long customerId;
    String actionType;          // 动作类型
    String actionDetail;        // 动作详情
    Long operatorId;            // 操作人
    LocalDateTime createdAt;
}
```

### 3.2 实体关系图

```mermaid
erDiagram
    Customer ||--o{ CustomerTag : has
    Customer ||--o{ FollowTask : has
    Customer ||--o{ CustomerTrack : has
    Customer ||--o{ ChatRecord : has
    Customer ||--o{ SopExecution : has
    Customer ||--o| Tag : tagged_with

    Tag ||--o{ CustomerTag : applied_to

    FollowTask ||--o| SopStepTemplate : based_on
    FollowTask ||--o{ SopExecution : generates

    Customer {
        bigint id PK
        string name
        string phone
        string wechat_id
        bigint owner_id FK
        int closing_probability
        string ai_insight_summary
        int intimacy_score
    }

    Tag {
        bigint id PK
        string name UK
        string color
        bigint owner_id
    }

    FollowTask {
        bigint id PK
        bigint customer_id FK
        string task_type
        datetime trigger_time
        string status
        string priority
    }

    SopStepTemplate {
        bigint id PK
        string stage
        int step_order
        string title
        string action_type
        string priority
        int due_days
    }

    SopExecution {
        bigint id PK
        bigint follow_task_id FK
        bigint customer_id FK
        string status
        string verification_status
    }
```

---

## 4. 核心业务流程

### 4.1 新客户进入流程

```mermaid
flowchart TD
    A[企业微信新客户] --> B[同步到系统]
    B --> C{客户已存在?}
    C -->|是| D[更新客户信息]
    C -->|否| E[创建新客户]
    E --> F[分配归属人]
    F --> G[设置生命周期阶段]
    G --> H[生成跟进任务]
    H --> I[SOP 触发]
    D --> J[更新最后联系时间]
    J --> K[记录行为轨迹]
    I --> K
    K --> L[AI 分析入口]
    L --> M[商机雷达分析]
```

### 4.2 SOP 执行流程

```mermaid
flowchart TD
    A[SOP 触发条件满足] --> B[生成 FollowTask]
    B --> C[定时任务到期]
    C --> D{actionType?}
    D -->|MESSAGE| E[获取话术内容]
    D -->|CALL| F[标记完成-电话]
    D -->|MEETING| G[标记完成-会议]
    D -->|MILESTONE| H[标记完成-里程碑]
    E --> I[调用企微发送]
    I --> J{发送成功?}
    J -->|是| K[状态=SENT]
    J -->|否| L[状态=FAILED]
    K --> M[记录 SopExecution]
    L --> M
    M --> N[更新 FollowTask DONE]
    N --> O[核验: 关键字匹配]
    O --> P{匹配成功?}
    P -->|是| Q[verification=VERIFIED]
    P -->|否| R[verification=UNVERIFIED]
```

### 4.3 客户生命周期流转

```mermaid
stateDiagram-v2
    [*] --> NEW_CUSTOMER: 新建客户
    NEW_CUSTOMER --> ENGAGED: 持续互动
    ENGAGED --> LOYAL_CUSTOMER: 首次成交
    ENGAGED --> PROSPECT: 需求不明
    PROSPECT --> ENGAGED: 需求明确
    ENGAGED --> DORMANT: 14天无互动
    LOYAL_CUSTOMER --> DORMANT: 30天无互动
    DORMANT --> ENGAGED: 激活成功
    DORMANT --> [*]: 流失归档
    LOYAL_CUSTOMER --> VIP: 高价值标记
    VIP --> LOYAL_CUSTOMER: 降级
```

### 4.4 AI 分析流程

```mermaid
flowchart TD
    A[触发 AI 分析] --> B{冷却检查}
    B -->|不足6小时| C[返回冷却提示]
    B -->|超过6小时| D[分层判定]
    D --> E{最近联系?}
    E -->|当天| F[Tier 1: 2000字]
    E -->|1-3天| G[Tier 2: 1000字]
    E -->|3天以上| H[Tier 3: 500字]
    F --> I[加载聊天记录]
    G --> I
    H --> I
    I --> J[构建 Prompt A: 成交概率]
    J --> K[调用 AI]
    K --> L[解析 closingProbability]
    L --> M[构建 Prompt B: 产品推荐]
    M --> N[调用 AI]
    N --> O[解析推荐产品+提醒]
    O --> P[更新客户字段]
    P --> Q[返回分析结果]
```

### 4.5 企业微信消息同步流程

```mermaid
sequenceDiagram
    participant WX as 企业微信
    participant BE as Backend
    participant DB as MySQL

    WX->>BE: 消息回调 /api/v1/wecom/callback
    BE->>BE: 验证签名
    BE->>DB: 存储 ChatRecord
    DB-->>BE: 成功
    BE-->>WX: 回调响应
    WX-->>BE: 回调响应确认

    Note over BE,DB: 同时触发亲密度计算
    BE->>BE: IntimacyCalculatorService
    BE->>DB: 更新 intimacy_score
```

---

## 5. API 与服务模块

### 5.1 Controller 一览

| Controller | 路径前缀 | 主要职责 |
|------------|----------|----------|
| `AuthController` | `/api/v1/auth` | 登录、注册、Token 刷新 |
| `CustomerController` | `/api/v1/customers` | 客户 CRUD、导入导出 |
| `TagController` | `/api/v1/tags` | 标签管理 |
| `AiController` | `/api/v1/ai` | AI 通用接口 |
| `AiRadarController` | `/api/v1/radar` | 商机雷达分析 |
| `AiSuggestionController` | `/api/v1/ai/suggestion` | AI 建议管理 |
| `ChatRecordController` | `/api/v1/chat-records` | 聊天记录 |
| `GraphController` | `/api/v1/graph` | 关系图谱 |
| `MarketingController` | `/api/v1/marketing` | 批量营销 |
| `SopController` | `/api/v1/sop` | SOP 管理 |
| `FollowTaskController` | `/api/v1/follow-tasks` | 跟进任务 |
| `DashboardController` | `/api/v1/dashboard` | 仪表盘数据 |
| `BehaviorController` | `/api/v1/behavior` | 行为追踪 |
| `SimulationController` | `/api/v1/simulation` | 营销推演 |
| `WeComCallbackController` | `/api/v1/wecom/callback` | 企微回调 |

### 5.2 Service 一览

| Service | 职责 |
|---------|------|
| `CustomerService` | 客户 CRUD、导入导出、标签关联 |
| `TagService` | 标签 CRUD、公开/私有分离 |
| `AIService` | AI 通用调用（DeepSeek/DashScope） |
| `AiAnalysisService` | 商机雷达分析、成交预测、产品推荐 |
| `AiInsightService` | AI 洞察生成 |
| `AiScriptService` | AI 话术生成 |
| `AiSuggestionService` | AI 建议（标签推荐） |
| `ChatRecordService` | 聊天记录管理 |
| `CustomerTrackService` | 行为追踪记录 |
| `IntimacyCalculatorService` | 亲密度评分计算 |
| `DashboardService` | 仪表盘数据聚合 |
| `FollowTaskService` | 跟进任务生成、状态管理 |
| `SopService` | SOP 模板管理 |
| `SopExecutionService` | SOP 执行、核验 |
| `GraphRelationService` | 关系图谱数据 |
| `GraphRuleEngine` | 图谱规则判定 |
| `SimulationService` | 营销推演 |

### 5.3 Scheduler 一览

| Scheduler | 触发时间 | 职责 |
|-----------|----------|------|
| `FollowTaskScheduler` | 启动后 5 分钟 + 每日 02:00 | 生成跟进任务 |
| `StartupScanScheduler` | 启动时 | 启动扫描 |
| `WeeklyProductScanScheduler` | 每周 | 周度产品扫描 |

---

## 6. AI 功能清单

### 6.1 客户画像

| 项目 | 说明 |
|------|------|
| 输入 | 客户基本信息 + 聊天记录 + 标签 |
| 算法 | 基于 LLM 的文本分析，提取关键特征 |
| 输出 | `customer_profile` 字段存储 |
| 完成度 | 90% |

### 6.2 成交概率预测

| 项目 | 说明 |
|------|------|
| 输入 | 亲密度、成交历史、互动轨迹、聊天记录 |
| 算法 | LLM Prompt 工程，分层分析 |
| 输出 | `closing_probability` (0-100) |
| 完成度 | 90% |

### 6.3 产品推荐

| 项目 | 说明 |
|------|------|
| 输入 | 客户画像、成交历史、聊天记录 |
| 算法 | LLM 基于客户特征推荐 |
| 输出 | `recommended_product` + `personalized_reminder` |
| 完成度 | 85% |

### 6.4 亲密度评分

| 项目 | 说明 |
|------|------|
| 输入 | 聊天记录列表 |
| 算法 | `分数 = 聊天条数 × 10 + 感谢次数 × 50`，上限 100 |
| 输出 | `intimacy_score` |
| 完成度 | 100% |

### 6.5 生命周期判断

| 项目 | 说明 |
|------|------|
| 输入 | 客户行为数据 |
| 算法 | 规则判断（基于 last_contact_time、成交历史） |
| 输出 | 生命周期阶段枚举 |
| 完成度 | 70%（阶段有，流转规则待完善） |

### 6.6 AI 下一步建议

| 项目 | 说明 |
|------|------|
| 输入 | 客户全量数据 |
| 算法 | LLM 综合分析 |
| 输出 | 文字建议（`ai_insight_summary`） |
| 完成度 | 85% |

---

## 7. MCP 与自动化能力

### 7.1 当前 MCP Server 配置

| Server | 工具前缀 | 用途 |
|--------|----------|------|
| **Hermes** | `mcp__hermes_*` | 浏览器自动化、消息发送、网页提取 |
| **CodeGraph** | `mcp__codegraph_*` | 代码智能搜索、符号定位 |
| **MySQL** | `mcp__MySQL_*` | 数据库直接查询 |

### 7.2 Hermes Agent 工具

```javascript
// 浏览器控制
browser_navigate(url)           // 导航到 URL
browser_snapshot(full)          // 获取页面快照
browser_click(ref)              // 点击元素
browser_type(ref, text)         // 输入文本
browser_press(key)              // 按键
browser_scroll(direction)       // 滚动
browser_vision(question)         // 截图 + AI 分析
browser_console(expression)      // 执行 JS

// 消息发送
send_message(message, target)   // 发送消息到微信

// 网页提取
web_extract(urls)               // 提取网页内容
web_search(query)               // 网页搜索
```

### 7.3 CodeGraph 工具

```javascript
codegraph_explore(query)        // 探索代码（主要工具）
codegraph_search(query)          // 搜索符号
codegraph_files(pattern)        // 文件树
codegraph_node(symbol)          // 符号详情
codegraph_callers(symbol)       // 调用者
codegraph_callees(symbol)      // 被调用者
codegraph_impact(symbol)        // 影响分析
```

### 7.4 MySQL MCP 工具

```javascript
execute_sql(query)              // 执行 SQL 查询
```

### 7.5 验证 MCP 正常工作

```bash
# 1. 浏览器测试
browser_navigate(url="http://localhost:3001")
browser_snapshot()

# 2. 代码查询
codegraph_explore(query="CustomerService CRUD")

# 3. 数据库查询
mcp__MySQL__execute_sql(query="SELECT COUNT(*) FROM customer")
```

---

## 8. 开发规范与约定

### 8.1 代码风格

**Java**
- 类名：大驼峰 (`CustomerService`)
- 方法名：小驼峰 (`getCustomerById`)
- 常量：全大写下划线 (`MAX_PAGE_SIZE`)
- 包名：全小写 (`com.example.crm.service.impl`)

**Vue/JS**
- 组件名：大驼峰 (`CustomerList.vue`)
- 变量：小驼峰 (`customerName`)
- 事件：kebab-case (`@customer-updated`)

### 8.2 数据库规范

- 表名：小写下划线
- 字段名：小写下划线
- 主键：`id BIGINT AUTO_INCREMENT`
- 外键：`xxx_id BIGINT`
- 索引：`idx_表名_字段名`
- 软删除：`deleted TINYINT DEFAULT 0`

### 8.3 Git 工作流

```
main (生产)
  ↑
feature/* (功能分支)
  ↑
develop (开发集成)
```

提交规范：
```
feat: 新功能
fix: 修复 bug
docs: 文档更新
refactor: 重构
test: 测试
chore: 构建/工具
```

### 8.4 AI Agent 工作流

| Agent | 用途 | 配置文件 |
|-------|------|----------|
| `@developer` | 代码实现 | `.claude/agents/developer.md` |
| `@tester` | 测试验证 | `.claude/agents/tester.md` |
| `@auditor` | 业务审计 | `.claude/agents/auditor.md` |

---

## 9. AI 接手指南

### 9.1 必须先阅读的文件

| 优先级 | 文件 | 说明 |
|--------|------|------|
| P0 | `CLAUDE.md` | 项目整体配置和约束 |
| P0 | `PROJECT_STATUS.md` | 当前项目状态 |
| P0 | `sql/init.sql` | 数据库表结构 |
| P1 | `backend/src/main/resources/application.yml` | 后端配置 |
| P1 | `docs/项目阶段评审_私域运营视角.md` | 产品视角评审 |
| P1 | `docs/客户生命周期激活引擎.md` | 生命周期设计文档 |

### 9.2 最复杂的模块

| 模块 | 复杂度 | 原因 |
|------|--------|------|
| `SopExecutionServiceImpl` | 高 | taskType 编解码、SOP 状态机、核验逻辑 |
| `AiAnalysisService` | 高 | Prompt 模板分层、冷却机制、AI 调用 |
| `FollowTaskServiceImpl` | 中 | 任务生成逻辑、优先级计算 |
| `GraphRelationService` | 中 | 图谱数据聚合、规则引擎 |

### 9.3 不要轻易修改的设计决策

| 决策 | 原因 |
|------|------|
| 端口 3001/8081 固定 | 前端代理配置依赖 |
| JWT 无状态认证 | SecurityConfig 固定排除路径 |
| MyBatis Plus 软删除 | 全局逻辑删除配置 |
| SOP taskType 编码格式 `"STAGE:title"` | 前后端约定，修改需同步 |

### 9.4 容易踩坑的地方

| 坑点 | 说明 | 规避方式 |
|------|------|----------|
| AI API Key 硬编码 | `application-ai.yml` 含明文 Key | 不提交此文件到 Git |
| 启动延迟 5 分钟 | `FollowTaskScheduler` 写死 | 启动后首次生成需等待 |
| 冷却机制 | AI 分析 6 小时冷却 | 手动触发可绕过 (`forceManual=true`) |
| 企微 Mock | 部分功能使用 Mock | 生产需切换真实企微配置 |

### 9.5 当前开发重点

根据 Git 状态，当前在 `feature/ui-enhancements` 分支进行 **UI 增强**（实验室风格重构）。

---

## 10. AI 项目接管摘要

### 项目定位

**CLEAR-CRM** — 私域运营智能管理系统，基于 Vue 3 + Spring Boot 2.7 的全栈应用，核心解决企业微信客户统一管理和私域运营自动化。

### 技术栈

- **前端**：Vue 3 + Vite + Element Plus + Tailwind CSS + ECharts
- **后端**：Spring Boot 2.7 + MyBatis Plus + JWT + Caffeine
- **数据库**：MySQL 8.0
- **AI**：DashScope (qwen3.6-27b) 兼容 OpenAI API
- **集成**：企业微信 SDK 4.6.0

### 核心能力（已完成 90%+）

1. **客户管理**：CRUD、导入导出、标签关联、行为追踪
2. **SOP 体系**：6 阶段 27 步骤模板、执行记录、核验机制
3. **AI 雷达**：成交概率预测、产品推荐、亲密度评分
4. **跟进任务**：定时生成、优先级、隐藏合并机制
5. **企业微信**：通讯录同步、消息回调、群发

### 待完善领域

1. **复购激活规则引擎**（P0）
2. **生命周期自动流转**（P0）
3. **合规风控体系**（P1）
4. **运营漏斗 Dashboard**（P1）

### 关键代码路径

```
启动类：CrmApplication.java
配置：application.yml / application-ai.yml
核心表：customer, follow_task, sop_step_template, sop_execution
核心服务：AiAnalysisService, SopExecutionService, FollowTaskService
```

### 立即开始的方式

```bash
# 1. 启动后端
cd backend && mvn spring-boot:run

# 2. 启动前端
cd frontend && npm run dev

# 3. 访问
http://localhost:3001
# 默认账号：admin / 123456
```

---

*最后更新：2026-06-10*
*文档版本：v2.0*
