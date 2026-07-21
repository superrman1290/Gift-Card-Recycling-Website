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
- 第二阶段提交已推送，并已从该基线创建 `stage/03-card-quotation`。
- 第三阶段只进入卡券目录与报价，不提前实现订单、验卡、结算或库存。

---

## 第三阶段：卡券目录与报价

状态：功能、自动化测试、构建、真实基础设施、API 和浏览器验收全部通过

### 已完成功能

- 卡券分类、卡种、面值的新增、编辑、启用和停用。
- 逐面值当前回收率、启停配置和包含 old/new rate、操作人、原因的变更历史。
- 用户公开卡券分类、卡种列表和详情，只显示完整可报价配置。
- `BigDecimal` 金额计算，默认 5 分钟有效期，MySQL 不可变报价记录。
- Redis `quote:card:{quoteId}` 限时缓存、缓存优先查询和 MySQL 回退。
- 用户端 `/cards`、`/cards/{id}`、`/quote` 页面和实时报价倒计时。
- 管理端 `/admin/card-catalog` 分类、卡种、面值、回收率和历史操作页面。
- 3 张本地 WebP 零售场景素材，运行时不依赖外部图片服务。

### 数据库变更

- Flyway `V3__card_catalog_and_quotation.sql` 新增 6 张业务表。
- 预置 3 个分类、3 个卡种、8 个面值和初始逐面值回收率。
- 新增用户目录/报价权限和平台管理员目录/回收率管理权限。
- 金额和费率全部使用 `DECIMAL`，报价保存生成时的完整计算快照。

### 测试与构建

- `mvn -B clean test`：23/23 通过。
- `mvn -B clean package`：23/23 通过并生成可执行 JAR。
- `npm run test`：4/4 通过。
- `npm run lint`：0 错误、0 告警。
- `vue-tsc -b --force`：通过。
- `npm run build`：通过，3514 个模块，17.07 秒。
- MySQL 8.4 Flyway V3 成功；Redis 报价键存在，首次核验 TTL 为 283 秒。
- 真实 API 基础报价 `282.00`，临时费率调整后 `282.30`，恢复 `0.940000` 并保留历史。
- 浏览器 1440×900、390×844 的目录、报价和管理页通过，无页面横向溢出或控制台错误。

### 已知问题与风险

- Flyway 当前版本提示官方验证到 MySQL 8.1；MySQL 8.4 的 V1 至 V3 实际校验、迁移和启动均成功。
- Redis 报价键到期或丢失时回退 MySQL，因此不会丢失报价；高峰期仍需按 5 分钟窗口规划容量。
- 当前只提供报价，不创建订单；订单阶段必须调用服务端有效性校验，不能信任前端倒计时。

### Git 信息

- 分支：`stage/03-card-quotation`。
- 基线：第二阶段提交 `031de7baea066249c26a9b23ff18880a31c4a9a0`。
- 阶段提交信息：`feat: 完成第三阶段卡券目录与报价`。

### 下一阶段入口条件

- 第三阶段只读目录和限时报价已形成稳定接口，订单阶段可引用 `quoteId` 并调用服务端有效性检查。
- 第四阶段再进入订单、加密卡密和状态机，不在本阶段引入验卡、结算或库存。
