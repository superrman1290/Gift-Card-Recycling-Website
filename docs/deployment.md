# 部署说明

## 本地开发

1. 从 `.env.example` 创建 `.env` 并替换所有密码和密钥。
2. 执行 `docker compose up -d`，等待 MySQL、Redis、RabbitMQ healthy。
3. 在 `backend` 执行 `mvn clean spring-boot:run`。
4. 在 `frontend` 执行 `npm install` 和 `npm run dev`。
5. 访问 `http://localhost:5173`；后端启动时自动执行 Flyway。

第四阶段后端启动后会声明 durable direct exchange `shouka.card.verify`、durable queue `shouka.card.verify.tasks` 和路由键 `card.verify.requested`。当前没有消费者，开发环境创建订单后消息留在队列属于预期行为。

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
3. 确认 RabbitMQ 用户具备声明 exchange/queue、绑定和发布权限，再发布后端并检查 `/actuator/health`。
4. 发布前端静态文件，配置 `/api` 反向代理。
5. 验证登录、刷新、退出、角色 403、实名、收款账户、公开目录、报价、订单提交和用户/管理订单查询关键流程。
6. 检查 Flyway V4 的 5 张新表；创建订单后核对 `recovery_order`、加密卡券、状态历史、幂等记录和每卡一条验卡任务。
7. 检查 `shouka.card.verify.tasks` 消息数量，并抽样确认消息只有密文字段、不包含输入的卡号或卡密明文。

## 生产注意事项

- MySQL、Redis、RabbitMQ 使用托管服务或独立高可用集群，不暴露公网端口。
- TLS 在入口网关终止，内部敏感链路也应加密。
- Redis 必须持久化或采用高可用策略，避免黑名单与登录限制意外丢失。
- Redis 报价缓存丢失不会丢失报价，查询会回退 MySQL；容量规划仍需包含报价有效期内的峰值键数量。
- RabbitMQ 队列必须持久化并设置磁盘/内存告警；第五阶段消费者上线前，生产环境不应开放真实业务流量，避免消息无限积压。
- 发布失败返回 503，客户端必须使用原幂等键重试；未来消费者须按 `messageId` 幂等，处理发布成功但任务状态尚未更新导致的重复消息。
- Actuator 只暴露 `health` 和 `info`，健康详情不可公开。
- JWT 密钥轮换会使旧 Access Token 失效；泄露时同时撤销数据库 Refresh Token。
- AES 密钥先加入解密密钥环，再切换写入版本，完成旧数据重加密后才能删除旧版本。
