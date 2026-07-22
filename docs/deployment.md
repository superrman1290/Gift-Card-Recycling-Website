# 部署说明

## 本地开发

1. 从 `.env.example` 创建 `.env` 并替换所有密码和密钥。
2. 执行 `docker compose up -d`，等待 MySQL、Redis、RabbitMQ healthy。
3. 在 `backend` 执行 `mvn clean spring-boot:run`。
4. 在 `frontend` 执行 `npm install` 和 `npm run dev`。
5. 访问 `http://localhost:5173`；后端启动时自动执行 Flyway。

后端会声明 durable direct exchange `shouka.card.verify`、主队列 `shouka.card.verify.tasks` 和路由键 `card.verify.requested`，并启动消费者。为兼容既有队列，主队列声明参数保持不变。重试耗尽的任务显式发布到独立 durable exchange `shouka.card.verify.dead`、队列 `shouka.card.verify.dead.tasks` 和路由键 `card.verify.dead`。第六阶段结算、模拟支付、对账与库存均在应用和 MySQL 内完成，不增加消息队列资源。

## 认证配置

| 变量 | 用途 | 默认/要求 |
| --- | --- | --- |
| JWT_SECRET | JWT HS256 密钥 | Base64，解码后至少 32 字节 |
| JWT_ACCESS_TOKEN_EXPIRE_MINUTES | Access Token TTL | 30 |
| JWT_REFRESH_TOKEN_EXPIRE_DAYS | Refresh Token TTL | 7 |
| SMS_CODE_EXPIRE_MINUTES | 模拟验证码 TTL | 5 |
| MOCK_SMS_CODE | 开发模拟验证码 | 6 位数字 |
| MAX_LOGIN_FAILURES | 登录失败阈值 | 5 |
| LOGIN_LOCK_MINUTES | 登录锁定时间 | 15 |
| CARD_SECRET_KEY | 身份证/账户 AES 密钥 | Base64，解码后 32 字节 |
| CARD_SECRET_KEY_VERSION | 密文版本 | `v1` |
| QUOTE_EXPIRE_MINUTES | 报价与 Redis 缓存 TTL（分钟） | 5 |
| VERIFY_MAX_ATTEMPTS | 可重试验卡的最大尝试次数 | 3 |
| RISK_NEW_USER_DAYS | 新用户判断窗口（天） | 7 |
| RISK_NEW_USER_LARGE_AMOUNT | 新用户大额阈值 | 1000 |
| RISK_DAILY_LIMIT | 用户当日累计金额阈值 | 5000 |
| RISK_MONTHLY_LIMIT | 用户当月累计金额阈值 | 20000 |
| RISK_FREQUENCY_WINDOW_MINUTES | 异常频率统计窗口（分钟） | 10 |
| RISK_FREQUENCY_LIMIT | 窗口内订单数量阈值 | 5 |

生成 32 字节 Base64 密钥示例：

```powershell
$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
[Convert]::ToBase64String($bytes)
```

每个用途必须独立生成密钥，不得复用输出。生产环境也可使用 OpenSSL 或 KMS 生成并托管。

## 本地平台管理员

开发或首次部署可设置：

```text
BOOTSTRAP_ADMIN_ENABLED=true
BOOTSTRAP_ADMIN_MOBILE=<管理员手机号>
BOOTSTRAP_ADMIN_PASSWORD=<强密码>
```

Runner 只在用户不存在时创建 BCrypt 密码，并确保分配 `PLATFORM_ADMIN`。生产首次引导完成后将开关设为 `false`。

## 配置注入

本地后端读取项目根目录 `.env`；容器/生产环境应使用部署平台 Secret、Docker Secret、Kubernetes Secret 或云厂商 KMS 注入，禁止分发真实 `.env`。

## 发布流程

1. 备份 MySQL，确认 Redis 可用。
2. 单实例执行 Flyway 迁移并检查 `flyway_schema_history`。
3. 确认 RabbitMQ 用户具备声明 exchange/queue、绑定、消费和发布权限，再发布后端并检查 `/actuator/health`。
4. 发布前端静态文件，配置 `/api` 反向代理。
5. 验证登录、角色 403、实名、收款账户、报价、订单提交、自动验卡、人工风控、冻结申诉、结算支付、失败重试、用户结算结果和库存流转关键流程。
6. 检查 Flyway V1 至 V8 均成功；核对 V6 结算/支付/财务/对账/库存表、V7 企业 API 表以及 V8 工单、黑名单、操作日志和审计日志表的唯一约束、外键和查询索引。
7. 检查 `shouka.card.verify.tasks` 有消费者且无异常积压；构造可重试系统异常后确认三条验卡记录、任务 `DEAD`、订单 `VERIFY_FAILED`，并在 `shouka.card.verify.dead.tasks` 看到一条死信。
8. 抽样确认消息和数据库审计不包含输入的卡号或卡密明文，并验证控制字符输入返回 HTTP 400。
9. 验证同结算同键重放、新键重放均不重复成功付款；失败支付换新键可成功，财务流水和对账各只有一条，库存成本合计等于结算金额。
10. 验证后台角色隔离：风控仅可处理风控/验卡，财务仅可处理结算/对账，客服仅可处理工单。导出仅允许平台管理员；完整卡密查看必须二次确认并在 `admin_audit_log` 中留下业务理由、操作人和请求 ID。
11. 部署后运行 `docker compose ps`、`/actuator/health`、`/actuator/info` 和 `/v3/api-docs`；公开目录 `GET /api/v1/cards/categories` 与 `GET /api/v1/cards/products` 应返回 HTTP 200。

## 生产注意事项

- MySQL、Redis、RabbitMQ 使用托管服务或独立高可用集群，不暴露公网端口。
- TLS 在入口网关终止，内部敏感链路也应加密。
- Redis 必须持久化或采用高可用策略，避免黑名单与登录限制意外丢失。
- Redis 报价缓存丢失不会丢失报价，查询会回退 MySQL；容量规划仍需包含报价有效期内的峰值键数量。
- RabbitMQ 主队列和死信队列必须持久化，并对积压、消费者数量、磁盘和内存设置告警；死信只能在保留审计后由受控流程重放。
- 发布失败返回 503，客户端必须使用原幂等键重试；消费者按 `messageId` 和持久化任务终态幂等处理重复消息。
- 风控金额和频率阈值必须按业务量校准并通过配置注入，变更时保留审批记录；本地模拟 Provider 不得作为真实资金业务的验卡依据。
- `MockPaymentProvider` 只用于开发验收，不连接真实资金渠道；生产接入前必须实现签名验签、超时、限额、回调幂等、冲正退款和人工复核。
- 资金流水、对账和库存需要持续监控唯一约束冲突、金额差异和终态库存异常；任何自动修复都必须保留审计记录。
- 生产反向代理只允许受控网关设置转发地址，并按框架可信代理配置确定应用可见客户端 IP；不得直接信任公网请求自行提供的转发头。
- Actuator 只暴露 `health` 和 `info`，健康详情不可公开。
- JWT 密钥轮换会使旧 Access Token 失效；泄露时同时撤销数据库 Refresh Token。
- AES 密钥先加入解密密钥环，再切换写入版本，完成旧数据重加密后才能删除旧版本。

## 企业 API 配置

- `ENTERPRISE_API_TIMESTAMP_TOLERANCE_SECONDS` 默认 `300`。
- `ENTERPRISE_API_NONCE_EXPIRE_MINUTES` 默认 `10`。
- `ENTERPRISE_API_RATE_LIMIT_PER_MINUTE` 默认 `60`。
- 上线前应在网关保留原始请求体，不做 JSON 重排；签名路径使用应用可见的 `/api/v1/open/enterprise/...`。
- Redis 不可用时应将开放 API 视为不可用，避免失去 Nonce 防重放和限流能力。
