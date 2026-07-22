# 收卡网

收卡网是面向个人用户与企业客户的礼品卡回收转让平台。当前已完成第六阶段“结算支付与库存”：验卡成功且风控通过的订单可创建唯一结算单，通过幂等 `MockPaymentProvider` 完成支付或失败重试，成功后原子写入财务流水、自动对账和逐卡库存，并把订单推进到完成状态。用户端可查看结算结果，运营端可管理结算、对账与库存。

## 技术栈

- 前端：Vue 3、TypeScript、Vite、Element Plus、Pinia、Vue Router、Axios。
- 后端：Java 17、Spring Boot 3、Spring Security 6、MyBatis-Plus、Flyway、Spring Data Redis、Spring AMQP、Springdoc OpenAPI。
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

- JDK 17、Maven 3.9 或更高版本。
- Node.js 20 LTS 或更高版本、npm 10 或更高版本。
- Docker Desktop 或 Docker Engine，支持 Docker Compose v2。

## 本地启动

1. 创建本地配置并替换全部占位密码和密钥。

   ```powershell
   Copy-Item .env.example .env
   ```

   `JWT_SECRET` 为 Base64 编码且解码后至少 32 字节；`CARD_SECRET_KEY` 为 Base64 编码且解码后正好 32 字节。模拟短信验证码由 `MOCK_SMS_CODE` 配置。

2. 启动基础设施并等待健康检查通过。

   ```bash
   docker compose up -d
   docker compose ps
   ```

3. 启动后端。Flyway 会自动执行 V1 至 V6 迁移。

   ```bash
   cd backend
   mvn clean spring-boot:run
   ```

4. 启动前端。

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

## 服务地址

| 服务 | 地址或端口 |
| --- | --- |
| 前端 | http://localhost:5173 |
| 后端 | http://localhost:8080 |
| Swagger | http://localhost:8080/swagger-ui/index.html |
| MySQL | localhost:3306 |
| Redis | localhost:6379 |
| RabbitMQ | localhost:5672 |
| RabbitMQ 管理后台 | http://localhost:15672 |

## 主要入口

- 注册页：`/register`，开发环境验证码取自 `MOCK_SMS_CODE`。
- 登录页：`/login`，个人用户登录后进入 `/user`。
- 实名与收款账户：`/user/identity`、`/user/payment-accounts`。
- 运营后台：`/admin`，实名审核位于 `/admin/identity-reviews`。
- 卡券目录与详情：`/cards`、`/cards/{cardProductId}`。
- 实时报价：`/quote`，报价默认有效 5 分钟。
- 卡券运营配置：`/admin/card-catalog`，支持分类、卡种、面值、回收率和历史。
- 卡券提交与个人订单：`/user/submit?quoteId={quoteId}`、`/user/orders`。
- 平台订单查询：`/admin/orders`，列表与详情始终只显示脱敏卡号和全隐藏卡密。
- 风控审核：`/admin/risk-reviews`，支持查看命中规则并执行通过、拒绝或冻结。
- 验卡任务：`/admin/verification-tasks`，支持按任务状态查询尝试次数和最终结果。
- 冻结订单申诉：用户在订单详情提交，运营人员通过 `/admin/appeals` 处理。
- 结算与对账：`/admin/settlements`，支持创建结算单、幂等支付、失败重试和对账查询。
- 卡券库存：`/admin/inventory`，支持按状态、卡种和订单筛选，并执行受状态机约束的库存流转。
- 用户订单详情：进入结算后展示收款账户、支付结果、失败原因和对账状态。
- 本地平台管理员仅在 `BOOTSTRAP_ADMIN_ENABLED=true` 时按环境变量创建，不在源码中内置密码。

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

后端测试使用 H2 MySQL 兼容模式验证迁移与业务集成；阶段验收还必须使用 Docker 中的真实 MySQL、Redis、RabbitMQ 完成运行验证。

报价有效期由 `QUOTE_EXPIRE_MINUTES` 配置，默认值为 `5`。报价金额使用 `BigDecimal` 按“面值 × 回收率 × 数量”计算并四舍五入到两位小数。

订单提交只接受有效且未使用的报价。服务端重新校验报价、实名、收款账户归属、卡种、数量和面值；相同幂等键与相同请求返回原订单，不同请求复用同一幂等键返回冲突。每张卡生成一条持久化任务并发布到 `shouka.card.verify.tasks`。消费者先执行规则风控，再调用确定性的本地模拟 Provider；可重试系统异常最多尝试三次，耗尽后发布到 `shouka.card.verify.dead.tasks`，每次结果均持久化审计。

结算仅接受 `VERIFIED` 且风控状态为 `AUTO_APPROVED` 或 `APPROVED` 的订单。每个订单最多一张结算单；支付按结算单和幂等键唯一，同键重放返回首次结果，成功后任何新键也返回已有成功支付。失败可使用新键重试；成功支付在同一事务写入财务流水、对账记录和逐卡库存，库存采购成本精确汇总为结算金额。

## 安全说明

- Access Token 默认 30 分钟，Refresh Token 默认 7 天并在每次刷新时轮换。
- 数据库只保存 Refresh Token 的 SHA-256，不保存原始令牌。
- 身份证号、收款账号、卡号和卡密使用 AES-256-GCM 加密；卡号使用派生 HMAC-SHA256 摘要防重复提交。
- API 不返回卡号卡密密文或明文，卡密始终显示为固定掩码；RabbitMQ 消息只携带密文，卡号卡密输入拒绝控制字符。
- 退出后当前 Access Token 写入 Redis 黑名单直至过期。
- 连续登录失败达到阈值后由 Redis 临时锁定手机号。

完整接口、安全和部署说明见 `docs/api.md`、`docs/security.md` 与 `docs/deployment.md`。

## 第七阶段企业端与开放 API

企业管理员可注册企业并提交认证，认证通过后管理成员、批量报价、JSON/CSV/Excel 批次、API Key 和 IP 白名单。开放接口使用 HMAC-SHA256，对方法、路径、时间戳、Nonce 和请求体 SHA-256 签名；时间偏差限制为 300 秒，Nonce 在 Redis 保存 10 分钟，并按 App Key 限流。企业批次按企业 ID、批次号、幂等键和文件 SHA-256 防重复，逐行返回成功、失败和原因，成功金额生成企业待结算记录。

## 第八阶段运营后台与数据统计

运营后台新增用户查询、客服工单、黑名单、操作日志、审计日志、受权限保护的数据导出和统计仪表盘。统计聚合注册/实名用户、企业、订单、交易与已付金额、验卡成功失败率、风控拦截、可用库存、库存面值、预计毛利和卡种排行。风控人员只能进入风控与验卡任务，财务人员只能进入结算和对账，客服只能处理工单；卡号和卡密默认始终脱敏，平台管理员查看完整数据必须输入业务理由确认，系统会写入不可变审计记录。
