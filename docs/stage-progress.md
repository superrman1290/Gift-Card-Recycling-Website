# 阶段进度

## 第一阶段：项目初始化与基础环境

状态：已完成并推送 `stage/01-project-init`

### 已完成功能

- 前后端工程、Docker Compose 和环境变量模板。
- 统一响应、异常、请求 ID、日志、Swagger 与 Spring Security 基础框架。
- Flyway V1 用户、角色、权限及关联表。
- 公共、个人、企业和管理端基础布局与路由。

### 验收记录

- 后端 8 个测试、打包、前端 2 个测试、lint 和构建通过。
- MySQL、Redis、RabbitMQ、后端、前端和桌面/移动浏览器运行通过。
- 分支 `stage/01-project-init` 已提交并推送远端。

---

## 第二阶段：用户认证与权限

状态：已完成，代码、自动化测试、构建、真实基础设施、API 和浏览器验收全部通过

### 已完成功能

- 手机号注册、配置化模拟短信验证码和 BCrypt 密码登录。
- JWT Access Token、48 字节随机 Refresh Token、SHA-256 存储与原子轮换。
- 退出登录、Redis Access Token 黑名单和登录失败限制。
- 用户资料、实时数据库角色加载和 USER/PLATFORM_ADMIN 权限边界。
- 实名提交、状态机、管理员审核、敏感字段加密/脱敏和礼品卡提交资格门禁。
- 收款账户列表、新增、默认切换、删除、实名姓名一致性和重复校验。
- 前端登录/注册、用户中心、实名、收款账户、管理端总览和实名审核页面。
- Axios Bearer 注入、401 单次合并刷新、Pinia 会话和前端角色路由守卫。

### 新增或修改文件

- 后端：`auth`、`user` 模块，JWT 过滤器，配置、加密、摘要、脱敏工具及第二阶段测试。
- 数据库：`V2__auth_user_identity_payment.sql`。
- 前端：认证/用户 API、会话 Store、角色路由、公共/个人/管理页面与响应式样式。
- 配置：`.env.example`、`application.yml`、`application-example.yml`、Maven JWT 依赖。
- 文档：README、PRD、架构、数据库、API、安全、部署、测试报告和阶段进度。

### 数据库变更

- `sys_user` 新增昵称、最近登录和密码更新时间。
- 新增 `auth_refresh_token`、`user_identity_verification`、`user_payment_account`。
- 新增用户资料、实名、收款账户和管理员实名审核权限。
- 密码 BCrypt；身份证/账户 AES-256-GCM；Refresh Token/账户摘要 SHA-256。

### 测试与构建

- `mvn -B clean test`：20/20 通过。
- `mvn -B clean package`：20/20 通过并生成可执行 JAR。
- `npm run test`：4/4 通过。
- `npm run lint`：0 错误、0 告警。
- `vue-tsc -b --force`：通过。
- `npm run build`：通过，3503 个模块，12.37 秒。
- Docker 三项基础设施 healthy；Flyway V2 在 MySQL 8.4 执行成功。
- 真实 API 从注册到退出闭环通过，401/403/400/409 边界符合预期。
- 数据库核验 BCrypt、非明文、UTF-8、AES 密文和 64 位 SHA-256 全部通过。
- 浏览器 1440×900、390×844 页面非空、无横向溢出/重叠，控制台 0 error/warn。

### 已知问题与风险

- Flyway 当前版本提示官方验证到 MySQL 8.1；MySQL 8.4 的 V1/V2 实际迁移和重启校验均成功。
- 当前 AES 密钥版本可标识但解密只加载单一活动密钥，生产轮换前需要实现密钥环。
- RabbitMQ 在本阶段只做健康检查，业务消息从后续验卡阶段开始使用。

### Git 提交记录

- 分支：`stage/02-auth-user`。
- 阶段提交信息：`feat: 完成第二阶段用户认证与权限`。
- 远端基准：`origin/stage/02-auth-user`，本地分支通过 upstream 跟踪该阶段分支。

### 下一阶段入口条件

- 第二阶段自动化测试、构建、真实基础设施和浏览器验收已满足。
- 本分支完成 Git 提交并推送后，可以从该提交创建 `stage/03-card-quotation`。
- 第三阶段只进入卡券目录与报价，不提前实现订单、验卡、结算或库存。
