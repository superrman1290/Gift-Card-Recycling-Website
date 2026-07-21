# 架构设计

## 总体架构

系统采用模块化单体。Vue 单页应用访问 Spring Boot REST API；Spring Security 执行 JWT 身份认证和角色授权；MySQL 持久化用户、卡券配置、不可变报价、回收订单、验卡记录、风控、结算、支付、财务对账和库存数据，Redis 保存短期认证状态和限时报价，RabbitMQ 承载异步验卡任务及死信。

```text
Browser
  -> Vue Router role guard
  -> Axios bearer token / single refresh retry
  -> /api/v1
  -> RequestIdFilter
  -> JwtAuthenticationFilter
  -> Spring Security role authorization
  -> Controller
  -> Application Service
  -> Repository / Mapper
  -> MySQL

Auth Application Service -> Redis (SMS、登录失败、Access Token 黑名单)
Quote Application Service -> MySQL (不可变报价) + Redis (5 分钟报价缓存)
Recovery Order Service -> MySQL (订单、加密卡券、状态历史、持久化任务、幂等记录)
Verification Task Dispatcher -> RabbitMQ (只含密文的验卡任务)
Verification Consumer <- RabbitMQ
  -> Risk Rules -> 自动通过 / 人工审核
  -> Mock Verification Provider -> 验卡记录与订单状态
  -> Dead-letter Exchange (重试耗尽)
Settlement Service -> MySQL (结算单、支付请求、状态历史)
  -> Mock Payment Provider (事务外调用)
  -> Financial Transaction + Reconciliation + Inventory (事务内收敛)
```

## 后端模块边界

| 包 | 当前责任 |
| --- | --- |
| common | 配置、统一异常/响应、安全过滤器、AES-GCM、摘要与脱敏工具 |
| auth | 注册、登录、令牌签发/轮换/退出、Redis 认证状态、管理员引导 |
| user | 用户资料、实名状态机、审核、收款账户与提交资格门禁 |
| system | 基础连通性、异常与权限测试接口 |
| cardcatalog | 分类、卡种、面值、启用状态和用户可见目录 |
| quotation | 逐面值回收率、变更历史、BigDecimal 报价和 Redis 缓存 |
| recoveryorder | 回收订单、加密卡券、幂等、状态机、验卡消费/记录、规则风控、申诉与脱敏查询 |
| settlement | 结算资格、支付幂等、模拟 Provider 编排、财务流水、自动对账与用户结算结果 |
| inventory | 支付成功后的逐卡入库、成本分摊、库存查询、状态机与不可变历史 |
| enterprise | 保留后续阶段企业批次与开放 API 领域边界 |

Controller 只负责参数校验、当前身份接收和响应封装；事务与状态约束位于 Application Service；MyBatis-Plus Mapper 负责数据访问。

## 认证流程

### 注册和登录

1. 注册验证码写入 Redis，并通过 Lua 脚本校验后原子删除。
2. 用户密码使用 BCrypt cost 12 保存。
3. 登录成功后签发 HS256 JWT Access Token 和 48 字节随机 Refresh Token。
4. Refresh Token 原文只返回客户端，MySQL 仅保存 SHA-256。

### 请求认证

1. `JwtAuthenticationFilter` 校验签名、issuer、类型和过期时间。
2. Redis 黑名单拒绝已退出的 Access Token。
3. 每次请求从 MySQL 重新读取用户状态和角色，避免角色变更后继续信任旧声明。
4. Spring Security 对 `/users/**` 和 `/admin/**` 执行角色边界检查。

### 刷新和退出

- 刷新时先生成替代令牌，在同一事务内原子撤销旧令牌；旧令牌重放返回 401。
- 退出时撤销当前用户的 Refresh Token，并按 Access Token 剩余 TTL 写入 Redis 黑名单。

## 敏感数据

- 身份证号和收款账号使用随机 12 字节 IV 的 AES-256-GCM 加密，密文带密钥版本前缀。
- 收款账号另存 SHA-256 用于同用户重复检查。
- 数据库保存预计算脱敏值，列表及详情接口不解密或返回原文。
- 卡号和卡密同样使用 AES-256-GCM；卡号通过从主密钥按用途派生的 HMAC-SHA256 摘要执行全局防重。
- 验卡任务消息只发送数据库中的密文字段，用户端和管理端均不提供明文查看入口。
- 消费者只在内存中解密并调用 Provider，不记录解密值、请求正文或消息正文；验卡审计只保存结果码和 Provider 状态。

## 卡券目录与报价

1. 公共目录只组合启用分类、启用卡种、启用面值和启用回收率。
2. 报价服务重新读取数据库配置，不信任前端传入的回收率或预计金额。
3. 金额以 `BigDecimal` 计算并 `HALF_UP` 保留两位小数。
4. 完整报价快照先写 MySQL，再以相同有效期写入 Redis。
5. 查询优先读取 Redis，未命中时回退 MySQL；有效报价重新缓存到剩余 TTL。
6. 运营端回收率写入当前表，并在同一事务追加不可变历史记录。

## 回收订单与验卡任务发布

1. 创建订单前重新校验实名状态、收款账户归属、报价归属/有效期，以及请求中的卡种、数量和面值。
2. 规范化请求生成 SHA-256，请求卡号先转换为 HMAC 摘要；幂等键、报价和卡号分别由数据库唯一约束兜底并发竞争。
3. 同一事务写入订单、加密卡券、初始状态历史、每卡一条验卡任务和 24 小时幂等结果，并把报价标记为 `CONSUMED`。
4. 事务提交后读取 `PENDING` 任务，向 durable direct exchange `shouka.card.verify` 发布，路由键为 `card.verify.requested`。
5. 发布成功后任务转为 `PUBLISHED`；发布失败保留持久化任务并返回 503，客户端使用原幂等键重试时只补发未发布任务。
6. 用户查询强制带 `user_id` 条件；管理端可跨用户筛选，但两类详情使用同一脱敏映射。

发布流程不是完整事务消息：若进程在 Broker 已接收但数据库尚未标记 `PUBLISHED` 时中断，后续可能再次发送相同 `messageId`。消费者以持久化任务终态和 `messageId` 幂等处理，避免重复消息再次验卡。

## 验卡与风控

1. `VerificationTaskConsumer` 监听现有主队列，先核对消息中的任务、订单和卡券 ID，再检查任务是否已进入终态。
2. `RiskEvaluationService` 在首次消费时创建唯一风控审核及规则命中记录；同订单任务通过订单行锁串行评估，无命中自动放行，有命中则把任务置为 `RISK_HOLD` 等待人工处理。
3. 人工通过后任务重新发布并进入验卡；拒绝将任务置为 `RISK_REJECTED`；冻结允许用户申诉，申诉通过后只重新打开人工风控。
4. 模拟 Provider 返回 `SUCCESS`、`INVALID_CARD`、`USED`、`INSUFFICIENT_BALANCE` 或 `SYSTEM_ERROR`。每次调用写一条不可变验卡记录。
5. 确定性失败不重试；系统异常在单次消费内最多尝试 `VERIFY_MAX_ATTEMPTS` 次，默认三次，耗尽后显式发布到独立 dead exchange。
6. 每次订单状态变化统一经 `RecoveryOrderStatusService` 和状态机校验，并追加包含操作类型、操作者、备注与请求 ID 的历史记录。

订单创建时对应用可见客户端 IP 和可选 `X-Device-Id` 使用独立派生密钥执行 HMAC-SHA256，只保存不可逆摘要。人工风控和申诉通过数据库行锁串行决定，多表状态在同一事务提交；风险放行任务仅在该事务提交后发布，避免外部消息调用占用数据库事务。

主队列保持第四阶段的声明参数不变，避免存量 RabbitMQ 队列在滚动升级时出现声明冲突。死信使用独立 durable direct exchange `shouka.card.verify.dead`、队列 `shouka.card.verify.dead.tasks` 和路由键 `card.verify.dead`。

## 结算、支付与库存

1. `SettlementTransactionService` 对订单行加锁，要求订单为 `VERIFIED` 且风控已通过，并为订单创建唯一结算单后推进到 `SETTLING`。
2. `preparePayment` 在短事务中创建或恢复支付请求；应用服务在事务外调用 `MockPaymentProvider`，避免外部调用占用数据库事务。
3. 支付以 `(settlement_id, idempotency_key)` 唯一约束和请求摘要防止重复；已有成功支付优先返回，确保同订单只成功付款一次。
4. `completePayment` 对支付和结算行加锁。失败时记录失败状态并允许新键重试；成功时在同一事务写支付历史、资金流水、对账与库存。
5. `InventoryApplicationService` 为每张已验卡卡券创建唯一库存，按两位小数分摊采购成本，最后一张吸收尾差，并推进订单至 `COMPLETED`。
6. 库存状态机只允许显式转换，`SOLD`、`INVALID`、`EXPIRED` 为不可恢复终态；每次转换追加历史记录。

## 前端结构

- `api` 封装请求、Bearer Header、401 单次刷新和统一错误消息。
- `stores/auth.ts` 管理当前用户与登录状态；会话存入 `sessionStorage`。
- `router` 同时检查登录态和角色；服务端权限仍是最终边界。
- 公共、个人和工作台布局分离，业务页面提供加载、空数据、失败和提交状态。
- 卡券目录、详情和报价使用公开布局；运营配置使用管理员工作台和服务端角色授权。
- 卡券提交和个人订单使用个人中心布局；冻结订单详情内提供申诉表单。
- 平台订单、风控审核、验卡任务、申诉、结算/对账和库存页面使用运营工作台，移动端保留可滚动导航、抽屉和表格容器。
- 个人订单详情在进入结算后读取本人结算结果，显示脱敏账户、支付状态、失败原因与对账状态。

## 企业端与开放 API 链路

1. 企业注册在同一事务创建企业管理员、待审核企业和成员绑定；所有企业服务先由 `EnterpriseAccessService` 解析当前用户所属企业。
2. `EnterpriseBatchFileParser` 使用 Commons CSV 和 Apache POI 解析文件，`EnterpriseBatchPricingService` 复用卡种、面值和回收率配置。
3. `EnterpriseBatchApplicationService` 以企业、批次号、幂等键和文件摘要识别重放，卡号卡密继续使用现有 AES/HMAC 保护，并为有效批次生成企业结算记录。
4. `EnterpriseApiAuthenticationFilter` 缓存请求体后校验 App Key、企业状态、时间戳、IP、签名、Nonce 和限流，成功后注入独立企业 API Principal。
5. 所有开放 API 请求无论成功或拒绝均写入 `api_request_log`；企业页面通过 JWT，开放 API 通过 HMAC，二者不混用凭据。
