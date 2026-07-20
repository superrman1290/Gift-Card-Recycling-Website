# 收卡网

收卡网是面向个人用户与企业客户的礼品卡回收转让平台。本仓库当前完成第一阶段“项目初始化与基础环境”，提供可运行的前后端骨架、基础设施编排、数据库迁移、安全边界和自动化测试；注册、登录、报价、订单、验卡、风控、结算与库存尚未实现。

## 技术栈

- 前端：Vue 3、TypeScript、Vite、Element Plus、Pinia、Vue Router、Axios。
- 后端：Java 17、Spring Boot 3、Spring Security 6、MyBatis-Plus、Flyway、Springdoc OpenAPI。
- 基础设施：MySQL 8、Redis、RabbitMQ、Docker Compose。

## 项目目录

```text
shouka-platform
├── backend                 Spring Boot 后端
├── frontend                Vue 3 前端
├── sql                     数据库初始化入口
├── docs                    产品、架构、数据库、接口与阶段文档
├── docker-compose.yml      本地基础设施编排
├── .env.example            环境变量模板
└── README.md
```

## 环境要求

- JDK 17。
- Maven 3.9 或更高版本。
- Node.js 20 LTS 或更高版本、npm 10 或更高版本。
- Docker Desktop 或 Docker Engine，支持 Docker Compose v2。

## 启动步骤

1. 创建本地环境文件。

   ```powershell
   Copy-Item .env.example .env
   ```

2. 将 `.env` 中所有 `replace-with-*` 替换为本地随机密钥或强密码。

3. 启动基础设施。

   ```bash
   docker compose up -d
   docker compose ps
   ```

4. 启动后端。后端会从项目根目录的 `.env` 读取本地环境变量，并由 Flyway 初始化基础表。

   ```bash
   cd backend
   mvn clean spring-boot:run
   ```

5. 启动前端。

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

## 默认端口

| 服务 | 地址或端口 |
| --- | --- |
| 前端 | http://localhost:5173 |
| 后端 | http://localhost:8080 |
| Swagger | http://localhost:8080/swagger-ui/index.html |
| MySQL | localhost:3306 |
| Redis | localhost:6379 |
| RabbitMQ | localhost:5672 |
| RabbitMQ 管理后台 | http://localhost:15672 |

## 测试与构建

```bash
cd backend
mvn clean test
mvn clean package

cd ../frontend
npm run test
npm run lint
npm run build
```

后端测试使用 H2 的 MySQL 兼容模式验证 Flyway 与 Web/Security 集成，不替代 Docker 中 MySQL、Redis 和 RabbitMQ 的运行验收。

## 演示账号

第一阶段不提供演示账号，也不内置固定密码。认证用户、JWT 与演示数据将在第二阶段实现。

## 常见问题

### 后端启动时报数据库连接失败

确认 `.env` 已创建、密码不再是模板值，并执行 `docker compose ps` 检查三个容器的健康状态。

### 访问受保护接口返回 401

这是第一阶段预期行为。`GET /api/v1/public/ping` 公开，`/api/v1/protected/**` 需要认证，`/api/v1/admin/**` 还需要平台管理员角色。

### Swagger 页面无法访问

先确认后端已监听 8080 端口，再访问 `/swagger-ui/index.html`。Swagger 与 `/v3/api-docs` 已加入安全白名单。

### Flyway 校验失败

不要修改已执行的迁移文件。新增数据库变更时创建下一版本迁移；仅本地可丢弃环境可通过删除 MySQL 数据卷重新初始化。

