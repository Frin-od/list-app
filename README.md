# CRM客户管理系统

基于 Spring Boot 2.x + Vue 3 的客户关系管理系统。

## 技术栈

### 后端

- Spring Boot 2.7.18
- Spring Security + JWT
- MyBatis Plus
- MySQL 8.0
- Redis (可选，支持降级到本地缓存)

### 前端

- Vue 3
- Element Plus
- Pinia
- Axios
- Vite

## 项目结构

```text
list-app/
├── backend/          # Spring Boot 后端项目
├── frontend/         # Vue3 前端项目
└── sql/              # 数据库脚本
```

## 快速开始

### 1. 数据库初始化

```bash
mysql -u root -p < sql/schema.sql
mysql -u root -p < sql/data.sql
```

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端服务将运行在 <http://localhost:8080>

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端开发服务器将运行在 <http://localhost:3000>

### 4. 打包部署

```bash
cd frontend
npm run build
```

前端打包后的文件会自动输出到 `backend/src/main/resources/static` 目录，然后启动后端即可统一提供服务。

## 默认账号

- 管理员：admin / 123456
- 主管：manager / 123456
- 专员：specialist / 123456

## API 接口

### 健康检查

- GET `/api/v1/health`

### 客户管理

- GET `/api/v1/customer/list` - 客户列表
- POST `/api/v1/customer/tag` - 给客户打标签
- POST `/api/v1/customer/batch-tag` - 批量打标签

### 标签管理

- GET `/api/v1/tag/list` - 标签列表
- POST `/api/v1/tag` - 创建标签
- PUT `/api/v1/tag/{id}` - 更新标签
- DELETE `/api/v1/tag/{id}` - 删除标签

## 核心特性

- **RBAC 权限控制**：支持管理员、主管、专员三种角色
- **客户标签管理**：支持给客户打标签、批量打标签
- **异步处理**：使用 Spring @Async 处理耗时操作
- **事务管理**：使用 @Transactional 保证数据一致性
- **缓存降级**：Redis 不可用时自动降级到本地缓存
