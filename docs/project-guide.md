# CLEAR CRM 系统项目指南

> 最后更新：2026-06-10

---

## 目录

1. [项目概述](#1-项目概述)
2. [技术栈](#2-技术栈)
3. [项目架构](#3-项目架构)
4. [数据库设计](#4-数据库设计)
5. [API 接口清单](#5-api-接口清单)
6. [功能模块详解](#6-功能模块详解)
7. [配置说明](#7-配置说明)
8. [开发与部署](#8-开发与部署)

---

## 1. 项目概述

CLEAR CRM 是一个面向私域运营场景的客户关系管理系统，核心目标是帮助销售人员管理客户生命周期、自动化跟进流程、借助 AI 提升运营效率。

**核心能力：**

- 客户信息管理（CRUD、标签、搜索、导入导出）
- AI 智能辅助（智能打标、话术生成、商机雷达、洞察分析）
- SOP 自动化跟进（6 阶段生命周期 × 5 步标准动作）
- 企业微信集成（客户同步、群发消息、回调验证）
- 营销推演与批量群发
- 关系图谱可视化
- 亲密评分与红绿灯风控

---

## 2. 技术栈

### 2.1 后端

| 类别 | 技术 | 版本 |
|------|------|------|
| 核心框架 | Spring Boot | 2.7.18 |
| 语言 | Java | 17 |
| ORM | MyBatis-Plus | 3.5.5 |
| 安全 | Spring Security + JWT (jjwt) | 0.11.5 |
| 数据库 | MySQL | 5.7 |
| 缓存 | Redis (Lettuce) | — |
| 企业微信 SDK | weixin-java-cp | 4.6.0 |
| Excel 读写 | Apache POI 5.2.3 / EasyExcel 3.3.3 | — |
| 构建工具 | Maven | — |
| AI 服务 | 阿里云 DashScope（通义千问） | — |

### 2.2 前端

| 类别 | 技术 | 版本 |
|------|------|------|
| 核心框架 | Vue 3 (Composition API) | 3.4.21 |
| UI 组件库 | Element Plus | 2.6.3 |
| 状态管理 | Pinia | 2.1.7 |
| 路由 | Vue Router | 4.3.0 |
| HTTP 客户端 | Axios | 1.6.8 |
| 图表 | ECharts | 6.0.0 |
| CSS 工具 | Tailwind CSS | 4.3.0 |
| Markdown 渲染 | marked | 18.0.4 |
| 构建工具 | Vite | 5.2.8 |

### 2.3 基础设施

| 类别 | 说明 |
|------|------|
| 内网穿透 | cpolar（开发环境，企微回调用） |
| 反向代理 | Vite devServer proxy → `localhost:8081` |
| 部署方式 | 前端 build 产物直接输出到 `backend/src/main/resources/static` |

---

## 3. 项目架构

### 3.1 目录结构

```
list-app/
├── backend/                          # Spring Boot 后端
│   ├── src/main/java/com/example/crm/
│   │   ├── common/                   # 通用类（Result、BaseEntity、UserContext、枚举）
│   │   ├── config/                   # 配置类（Security、JWT、CORS、调度器等）
│   │   ├── controller/               # REST 控制器（16个）
│   │   ├── dao/                      # MyBatis-Plus Mapper 接口
│   │   ├── dto/                      # 数据传输对象
│   │   ├── entity/                   # 数据库实体
│   │   ├── exception/                # 全局异常处理
│   │   ├── service/                  # 业务接口
│   │   │   └── impl/                 # 业务实现
│   │   ├── vo/                       # 视图对象
│   │   └── async/                    # 异步任务
│   └── src/main/resources/
│       ├── application.yml           # 主配置
│       ├── application-local.yml     # 本地环境
│       ├── application-dev.yml       # 开发环境
│       ├── application-prod.yml      # 生产环境
│       ├── application-ai.yml        # AI 服务配置（.gitignore）
│       └── static/                   # 前端构建产物
├── frontend/                         # Vue 3 前端
│   └── src/
│       ├── api/                      # API 请求封装（14个模块）
│       ├── components/               # 可复用组件
│       │   ├── ai/                   # AI 相关组件
│       │   ├── charts/               # 图表组件
│       │   ├── common/               # 通用布局
│       │   ├── customer/             # 客户相关组件
│       │   └── sop/                  # SOP 相关组件
│       ├── composables/              # 组合式函数
│       ├── router/                   # 路由配置
│       ├── store/                    # Pinia Store
│       ├── utils/                    # 工具函数
│       └── views/                    # 页面视图（10个）
└── docs/                             # 项目文档
```

### 3.2 分层架构

**后端（严格 MVC 分层）：**

```
Controller → Service → Mapper(DAO)
    ↓          ↓          ↓
  接收请求    业务逻辑    数据访问
```

- **Controller**：只做参数接收、权限校验、调用 Service、返回 `Result<T>`
- **Service**：所有业务逻辑，包括 AI 调用、数据计算、事务管理
- **Mapper**：MyBatis-Plus 接口 + `LambdaQueryWrapper` 构建查询

**前端（views → api → request）：**

```
View (页面) → api/ (请求封装) → request.js (Axios 实例)
```

- 禁止在 View 中直接写 Axios 调用
- 每个 API 模块对应一个后端 Controller

### 3.3 鉴权流程

```
用户登录 → AuthController.login()
         → BCrypt 校验密码
         → JwtUtil.generateToken(username, role)
         → 前端存入 Pinia Store + localStorage

后续请求 → 前端 request.js 拦截器自动附加 Header:
         → Authorization: Bearer <token>
         → 后端 JwtAuthenticationFilter 解析验证
         → SecurityContext 写入认证信息
         → UserContext 静态方法获取当前用户
```

**权限模型：**

- `admin`：管理员，可查看所有数据
- `manager`：管理层，可查看所有数据
- `user`：普通用户，只能查看自己 `createBy` 的数据
- 权限判断统一使用 `UserContext.isAdmin()`，禁止硬编码用户名比对

---

## 4. 数据库设计

### 4.1 核心表

| 表名 | 说明 | 核心字段 |
|------|------|---------|
| `sys_user` | 用户表 | id, username, password(BCrypt), realName, role, status |
| `customer` | 客户表 | id, name, phone, email, source, status, ownerId, intimacyScore, dealAmount, rebuyCount, closingProbability, aiInsightSummary, recommendedProduct, personalizedReminder, analysisTier |
| `tag` | 标签表 | id, name, color, description, groupId, ownerId(null=公共, 非null=私有) |
| `customer_tag` | 客户-标签关联表 | id, customerId, tagId |
| `chat_record` | 聊天记录表 | id, customerId, wechatId, content |
| `customer_track` | 客户行为轨迹表 | id, customerId, actionType(TAG_CHANGE/IMPORT_TRANSACTION/CONTACT/FOLLOW_UP), actionDetail(JSON), operatorId |
| `follow_task` | 跟进任务表 | id, customerId, taskType, triggerTime, status(PENDING/OVERDUE/DONE), sopTemplateId |
| `sop_message_template` | SOP话术模板表 | id, stage, stepTitle, templateContent, enabled |
| `sop_execution` | SOP执行记录表 | id, followTaskId, customerId, stage, stepTitle, actionType, messageContent, actionDetail, wecomMsgid, status, verificationStatus |
| `ai_suggestion` | AI建议表 | id, customerId, suggestedTags, reason, status |

### 4.2 客户生命周期阶段

| 阶段代码 | 中文名 | 说明 |
|----------|--------|------|
| `NEW_CUSTOMER` | 新客户 | 刚进来的客户 |
| `ENGAGED` | 熟络客户 | 有互动但未成交 |
| `LOYAL_CUSTOMER` | 老客户 | 已成交的忠实客户 |
| `DORMANT` | 沉睡客户 | 长时间无互动 |
| `PROSPECT` | 潜在客户 | 有意向但未接触 |
| `VIP` | VIP客户 | 高价值客户 |

### 4.3 数据库迁移

项目使用 `DatabaseMigrationRunner`（CommandLineRunner）在启动时自动执行增量迁移，包括：
- `tag` 表添加 `owner_id` 列、删除 `sort` 列
- 创建 `follow_task` 表
- `customer` 表添加交易字段和 AI 雷达字段
- 创建 `customer_track` 表
- 创建 `sop_message_template` 表并填充默认话术（27条）
- 创建 `sop_execution` 表

所有迁移采用幂等设计（先检查列/表是否存在再执行），无需手动跑 SQL。

---

## 5. API 接口清单

所有接口前缀：`/api/v1`

### 5.1 认证 `/api/v1/auth`

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| POST | `/auth/login` | 用户登录（返回 JWT token） | 否 |
| POST | `/auth/register` | 用户注册（默认 role=user） | 否 |
| POST | `/auth/change-password` | 修改密码 | 是 |

### 5.2 仪表盘 `/api/v1/dashboard`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/dashboard/stats` | 统计概览（客户数、本月新增、标签数、VIP数） |
| GET | `/dashboard/charts` | 图表数据（DashboardVO） |

### 5.3 客户管理 `/api/v1/customer`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/customer/customers` | 客户列表 |
| GET | `/customer/list` | 客户列表（旧接口） |
| GET | `/customer/{id}` | 客户详情（非管理员仅可看自己的） |
| GET | `/customer/search?keyword=` | 搜索客户 |
| POST | `/customer` | 新增客户 |
| PUT | `/customer` | 更新客户 |
| DELETE | `/customer/{id}` | 删除客户 |
| POST | `/customer/tag` | 给客户打标签 |
| POST | `/customer/batch-tag` | 批量打标签 |
| GET | `/customer/tags/{customerId}` | 获取客户的标签ID列表 |
| GET | `/customer/check-action?customerId=` | 红绿灯风控检查 |
| POST | `/customer/sop/coupon?customerId=` | SOP优惠券派发 |
| POST | `/customer/import-excel` | 导入交易数据Excel |
| GET | `/customer/{id}/tracks` | 获取客户行为轨迹 |
| GET | `/customer/export?keyword=` | 导出客户Excel |

### 5.4 标签管理 `/api/v1/tag`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/tag/list` | 标签列表 |
| POST | `/tag` | 创建标签 |
| PUT | `/tag` | 更新标签 |
| DELETE | `/tag/{id}` | 删除标签 |

### 5.5 标签导入 `/api/v1/tag-import`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/tag-import/excel` | 从Excel导入标签 |

### 5.6 聊天记录 `/api/v1/chat`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/chat/import-txt` | 导入TXT聊天记录 |
| GET | `/chat/records?wechatId=` | 按微信ID查询记录 |
| GET | `/chat/list?customerId=` | 按客户ID查询记录 |
| DELETE | `/chat/list?customerId=` | 删除客户聊天记录 |

### 5.7 AI 智能服务 `/api/v1/ai`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/ai/suggest-tags` | AI智能打标 |
| GET | `/ai/suggestion?customerId=` | 获取待处理AI建议 |
| POST | `/ai/suggestion/action` | 采纳/拒绝AI建议 |
| POST | `/ai/suggestion/confirm` | 确认保存标签（含新标签创建） |
| POST | `/ai/script/generate` | 生成智能话术 |
| POST | `/ai/script/polish` | 润色话术 |
| GET | `/ai/insight/nba?customerId=` | 下一步最佳行动建议 |
| POST | `/ai/insight/scan-risk` | 流失风险扫描 |

### 5.8 AI 商机雷达 `/api/v1/ai/radar`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/ai/radar/analyze?customerId=` | 手动触发AI分析 |
| GET | `/ai/radar/dashboard-summary` | 首页雷达摘要 |
| GET | `/ai/radar/top-opportunities` | 高意向客户列表(≥80%) |
| GET | `/ai/radar/result?customerId=` | 获取已存储的雷达结果 |

### 5.9 跟进任务 `/api/v1/follow-task`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/follow-task/generate` | 生成跟进任务 |
| GET | `/follow-task/list?status=` | 任务列表 |
| GET | `/follow-task/{taskId}` | 任务详情 |
| PUT | `/follow-task/{taskId}/done` | 标记完成 |
| GET | `/follow-task/{taskId}/sop-preview` | SOP节点执行预览 |
| POST | `/follow-task/{taskId}/send-message` | 发送SOP消息(企微群发) |
| POST | `/follow-task/{taskId}/mark-action-done` | 标记非消息类SOP完成 |
| POST | `/follow-task/execution/{executionId}/verify` | 核验SOP执行 |

### 5.10 SOP 运营建议 `/api/v1/sop`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/sop/customer/{customerId}` | 获取客户SOP运营建议 |

### 5.11 关系图谱 `/api/v1/graph`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/graph/relations` | 边列表（兼容旧接口） |
| GET | `/graph/analyze` | 完整图谱数据（节点+边+图例+统计） |

### 5.12 营销推演 `/api/v1/simulate`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/simulate/send?customerId=&message=` | 模拟发送消息 |

### 5.13 批量营销 `/api/v1/marketing`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/marketing/predict` | 推演预测（打开率/转化率） |
| POST | `/marketing/execute` | 触发异步群发任务 |
| GET | `/marketing/task/{taskId}/progress` | 轮询任务进度 |

### 5.14 企业微信 `/api/v1/wecom`

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| GET | `/wecom/callback` | 企微URL验证回调 | 否 |
| POST | `/wecom/callback` | 企微事件推送回调 | 否 |

### 5.15 数据同步 `/api/v1/sync`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/sync/wechat` | 同步企微外部联系人 |

### 5.16 模拟支付 `/api/v1/mock-pay`

| 方法 | 路径 | 说明 | 可用环境 |
|------|------|------|---------|
| POST | `/mock-pay/notify` | 模拟微信支付回调 | 仅 local/dev |

### 5.17 行为埋点 `/api/v1/behavior`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/behavior/log` | 记录用户行为埋点 |

### 5.18 健康检查

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| GET | `/api/v1/health` | 健康检查 | 否 |

---

## 6. 功能模块详解

### 6.1 AI 智能模块

AI 模块是本系统的核心差异化能力，底层调用阿里云 DashScope（通义千问）。

**功能矩阵：**

| 功能 | 入口 | 实现类 | 说明 |
|------|------|--------|------|
| 智能打标 | 客户列表 → AI打标按钮 | `AiSuggestionServiceImpl` | 分析客户聊天记录+基本信息，推荐标签 |
| 话术生成 | 客户详情 → 智能话术 | `AiScriptService` | 按场景(破冰/促单/挽留)和风格(专业/亲切/幽默)生成 |
| 话术润色 | 智能话术面板 | `AiScriptService` | 对已有话术润色改写 |
| 商机雷达 | Dashboard雷达面板 | `AiAnalysisService` | 计算成交概率(0-100)，AI洞察摘要，推荐产品 |
| 下一步行动 | 客户详情 | `AiInsightService` | NBA (Next Best Action) 建议 |
| 流失风险扫描 | Dashboard | `AiInsightService` | 扫描所有客户的流失风险 |
| SOP AI复核 | SOP建议 | `SopService` | 对高价值客户的阶段判定AI复核 |

**AI 调用限流策略：**
- 分析层级分为 3 档：深度(1) / 标准(2) / 轻量(3)
- 高价值客户（亲密分≥70 或 成交概率≥80）才触发 AI 复核
- 冷却期：距上次 AI 分析 ≥ 7 天
- 聊天记录截断：≤ 1500 字

### 6.2 SOP 自动化跟进

SOP（Standard Operating Procedure）是客户生命周期自动运营引擎。

**6 阶段 × 步骤数：**

| 阶段 | 步骤数 | 典型动作 |
|------|--------|---------|
| 新客户 (NEW_CUSTOMER) | 5 | 发送欢迎信息→确认需求→推送资料→评估回复率→转入熟络 |
| 熟络客户 (ENGAGED) | 5 | 每周价值触达→案例推送→需求回顾→评估成交→转入老客 |
| 老客户 (LOYAL_CUSTOMER) | 5 | 季度复盘→新功能体验→节日关怀→复购推荐→转介绍 |
| 沉睡客户 (DORMANT) | 5 | 激活推送→降级评估→专属优惠→效果评估→标记流失 |
| 潜在客户 (PROSPECT) | 4 | 轻触达→需求挖掘→购买意向评估→阶段转换 |
| VIP客户 (VIP) | 3 | 专属客户经理→定制方案→高管回访 |

**步骤类型 (actionType)：**

| 类型 | 说明 | UI 交互 |
|------|------|---------|
| MESSAGE | 发送消息 | 显示话术编辑器 + 系统话术按钮 |
| CALL | 电话联系 | 仅备注框 |
| MEETING | 安排会议 | 仅备注框 |
| MILESTONE | 里程碑确认 | 仅确认按钮 |

**SOP 执行流程：**
1. `FollowTaskScheduler` 定时扫描生成 FollowTask
2. 销售在任务面板查看待办
3. 点击任务 → `sop-preview` 获取步骤详情和默认话术
4. MESSAGE 类：编辑话术 → `send-message` 发送（企微群发 mock） → `sop_execution` 记录
5. 非 MESSAGE 类：填写备注 → `mark-action-done` 标记完成
6. `verify` 核验：自动检索 ChatRecord 匹配客户回复

### 6.3 亲密评分与红绿灯风控

**亲密评分计算 (`IntimacyCalculatorService`)：**
- 基于聊天互动频率、最近联系时间、标签数量等多维度计算
- 分数范围 0-100
- ≥ 70 = 绿灯（允许操作），< 70 = 红灯（风控拦截）

### 6.4 关系图谱

**`GraphRelationService`：**
- 基于客户标签、交易关系构建关系图
- `/graph/analyze` 返回完整的节点 + 边 + 图例 + 统计摘要
- 前端使用 ECharts 力导向图渲染

### 6.5 企业微信集成

**同步功能 (`WeChatWorkSyncService`)：**
- 从企微拉取外部联系人 → 自动创建/更新 Customer 记录
- 映射字段：externalUserId → wechatId, name, avatar, gender 等

**群发功能 (`WeComService`)：**
- 调用企微 API 创建群发任务
- 当前为 mock 模式（开发阶段）

**回调验证 (`WeComCallbackController`)：**
- 处理企微 URL 验证请求
- SHA-1 签名校验 + AES-CBC 解密 echostr

### 6.6 营销推演

**`SimulationService`：**
- 模拟给客户发送消息后的反应
- 返回预计客户回复概率和亲密分变化

**`MarketingService`：**
- 批量营销：选择多个客户 + 编辑消息 → 推演转化率 → 执行群发
- 异步执行，通过 taskId 轮询进度

### 6.7 数据导入导出

**导入：**
- 交易数据 Excel：匹配已有客户（按手机号），更新成交金额/复购次数
- 聊天记录 TXT：解析微信聊天格式，关联到客户
- 标签 Excel：批量创建标签

**导出：**
- 客户数据 Excel：使用 EasyExcel + `CustomerExportDTO` 注解生成中文表头
- 支持关键词过滤导出

### 6.8 模拟支付回调

**`MockPayService`：**
- 仅在 `mock-pay.enabled=true` 环境可用（生产环境强制关闭）
- 模拟微信支付通知，更新客户的 `dealAmount`、`rebuyCount`、`lastDealTime`
- 同时触发 AI 洞察更新

---

## 7. 配置说明

### 7.1 后端配置文件

| 文件 | 用途 | Git 跟踪 |
|------|------|---------|
| `application.yml` | 主配置（端口、数据源、MyBatis-Plus、JWT、企微） | 是 |
| `application-local.yml` | 本地开发覆盖 | 是 |
| `application-dev.yml` | 开发环境覆盖 | 是 |
| `application-prod.yml` | 生产环境覆盖（环境变量注入） | 是 |
| `application-ai.yml` | AI 服务密钥配置 | **否**（.gitignore） |

### 7.2 关键配置项

```yaml
# 服务端口
server.port: 8081 (本地) / 8080 (生产)

# 数据源
spring.datasource.url: jdbc:mysql://localhost:3306/crm_db

# Redis
spring.redis.host: localhost / ${REDIS_HOST}

# JWT
jwt.secret: your-secret-key-here-must-be-at-least-256-bits
jwt.expiration: 86400000  # 24小时

# 模拟支付（生产强制false）
mock-pay.enabled: true (本地) / false (生产)

# 企业微信
wechat-work.corp-id: ww9003026d7cc20d28
wechat-work.agent-id: 1000004
wechat-work.callback-url: https://xxx.cpolar.top/api/v1/wecom/callback
wechat-work.frontend-base-url: https://xxx.cpolar.top
```

### 7.3 前端配置

```javascript
// vite.config.js
server.port: 3001                    // 前端开发端口
server.proxy./api → localhost:8081   // API 代理
build.outDir: '../backend/src/main/resources/static'  // 构建输出到后端
```

### 7.4 安全配置

- CORS：允许所有来源（`addAllowedOriginPattern("*")`）
- CSRF：禁用（无状态 JWT）
- Session：`STATELESS`
- 公开接口：`/api/v1/auth/**`、`/api/v1/health`、`/api/v1/wecom/callback`
- 其余接口需 JWT 认证

---

## 8. 开发与部署

### 8.1 本地开发启动

```bash
# 1. 启动 MySQL + Redis

# 2. 启动后端
cd backend
mvn spring-boot:run
# 默认端口 8081，profile=local

# 3. 启动前端
cd frontend
npm install   # 首次
npm run dev   # 端口 3001，代理到 8081
```

### 8.2 生产构建

```bash
# 前端构建（产物输出到 backend/src/main/resources/static）
cd frontend
npm run build

# 后端打包
cd backend
mvn clean package -DskipTests
# java -jar target/crm-system-1.0.0.jar --spring.profiles.active=prod
```

### 8.3 数据库初始化

无需手动建表。`DatabaseMigrationRunner` 在应用启动时自动：
1. 检查每个表/列是否存在
2. 不存在则创建
3. 对 `sop_message_template` 表自动填充 27 条默认话术

**首次启动前需手动创建数据库：**
```sql
CREATE DATABASE IF NOT EXISTS crm_db DEFAULT CHARSET utf8mb4;
```

### 8.4 AI 服务配置

1. 复制 `application-ai.example.yml` 为 `application-ai.yml`
2. 填入阿里云 DashScope API Key
3. 确认 `application-ai.yml` 在 `.gitignore` 中

### 8.5 注意事项

| 项目 | 说明 |
|------|------|
| 前端端口 | 必须使用 **3001**，不可更改 |
| API Key 安全 | `application-ai.yml` 严禁提交 Git |
| 数据隔离 | 非管理员只能操作自己 `createBy` 的数据 |
| 权限判断 | 统一使用 `UserContext.isAdmin()`，禁止 `username == "manager"` |
| LambdaQueryWrapper | Mapper 查询必须使用 LambdaQueryWrapper，保证类型安全 |
| SOP 优惠券按钮 | 前端 UI 已下线（2026-06-03），后端接口仍可用 |
| 测试 | 缺乏集成测试，推荐 `@SpringBootTest` + H2 内存数据库 |
