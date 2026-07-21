# API 文档

## 通用约定

- 基础路径：`/api/v1`，内容类型：`application/json`。
- 认证头：`Authorization: Bearer <access-token>`。
- 可选请求头：`X-Request-Id`，仅接受 8 至 64 位字母、数字、点、下划线和连字符。
- 创建订单可选请求头：`X-Device-Id`，8 至 128 位字母、数字、点、下划线、冒号和连字符；前端为浏览器生成持久设备标识。
- 响应头：`X-Request-Id`。
- OpenAPI：`/swagger-ui/index.html`、`/v3/api-docs`。

## 统一响应

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "requestId": "6c74fd7c-cc69-47eb-b215-219a30f51291",
  "timestamp": "2026-07-21T16:00:00+08:00"
}
```

## 认证接口

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| POST | `/auth/sms/register` | 公开 | 发送模拟注册验证码 |
| POST | `/auth/register` | 公开 | 手机号、验证码和密码注册并返回令牌 |
| POST | `/auth/login` | 公开 | 手机号和密码登录 |
| POST | `/auth/refresh` | 公开 | 使用并轮换 Refresh Token |
| POST | `/auth/logout` | 已认证 | 撤销 Refresh Token 并拉黑当前 Access Token |

注册请求示例：

```json
{
  "mobile": "13800138000",
  "smsCode": "246810",
  "password": "Example@123",
  "nickname": "张三"
}
```

登录、注册和刷新成功均返回 `tokenType`、`accessToken`、`expiresInSeconds`、`refreshToken`、`refreshTokenExpiresAt` 和脱敏用户信息。

## 个人用户接口

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| GET | `/users/me` | USER | 当前用户资料、角色、实名状态、账户数 |
| GET | `/users/me/submission-eligibility` | USER | 检查礼品卡提交资格 |
| GET | `/users/me/identity` | USER | 查询实名状态 |
| POST | `/users/me/identity` | USER | 提交或重新提交实名 |
| GET | `/users/me/payment-accounts` | USER | 查询收款账户 |
| POST | `/users/me/payment-accounts` | USER | 新增收款账户 |
| PATCH | `/users/me/payment-accounts/{id}/default` | USER | 设置默认账户 |
| DELETE | `/users/me/payment-accounts/{id}` | USER | 逻辑删除账户 |
| POST | `/users/me/orders` | USER | 使用有效报价幂等创建回收订单 |
| GET | `/users/me/orders?status={status}&page=1&pageSize=20` | USER | 分页查询本人订单 |
| GET | `/users/me/orders/{orderId}` | USER | 查询本人订单脱敏详情与状态历史 |
| POST | `/users/me/orders/{orderId}/appeal` | USER | 为本人的冻结订单提交申诉 |
| GET | `/users/me/orders/{orderId}/appeal` | USER | 查询本人订单的最新申诉 |
| GET | `/users/me/orders/{orderId}/settlement` | USER | 查询本人订单的结算、支付、对账和库存汇总 |

实名认证请求：

```json
{
  "realName": "张三",
  "idCardNo": "440101199001011234",
  "idCardFrontFileId": 10001,
  "idCardBackFileId": 10002
}
```

材料编号当前可选，文件上传将在后续阶段接入。身份证号响应仅返回脱敏值。

收款账户请求：

```json
{
  "accountType": "ALIPAY",
  "accountName": "张三",
  "accountNo": "zhangsan@example.com"
}
```

`accountType` 支持 `BANK_CARD`、`ALIPAY`、`WECHAT`。账户姓名必须匹配已通过实名，账号响应仅返回脱敏值。

创建回收订单请求：

```json
{
  "quoteId": 7,
  "cardProductId": 1,
  "cards": [
    {
      "cardNo": "JD10000000001001",
      "cardPassword": "secret-value",
      "faceValue": 100.00
    }
  ],
  "paymentAccountId": 3,
  "sourceType": "PERSONAL_PURCHASE",
  "sourceDescription": "本人购买",
  "idempotencyKey": "user-6-order-4eecf807-2982-4d33-9b1b-13b664a4d032"
}
```

`sourceType` 支持 `PERSONAL_PURCHASE`、`EMPLOYEE_BENEFIT`、`GIFT`、`ENTERPRISE_INVENTORY`、`OTHER`。服务端要求实名通过、收款账户属于当前用户、报价有效且未使用，并校验卡种、卡券数量与每张面值完全匹配报价。每次最多 100 张卡；同一幂等键和相同请求返回原订单，不会重复创建任务。卡号和卡密不允许包含 Unicode 控制字符或格式控制字符。

服务端对应用可见的客户端 IP 和可选设备标识做 HMAC-SHA256 后随订单保存，用于同 IP/设备多账号规则；API 不返回这些摘要。反向代理部署必须只信任受控网关传递的客户端地址。

订单详情只返回 `cardNoMasked` 和固定 `cardPasswordMasked`，同时返回卡券状态、验卡任务发布状态与完整订单状态历史。接口不会返回数据库密文或明文卡号卡密。

冻结订单申诉请求：

```json
{
  "reason": "请重新核对订单来源和卡券信息"
}
```

只有订单本人可操作，且订单必须处于 `FROZEN`。提交后订单进入 `APPEALING`；同一订单已有待处理申诉时返回冲突。申诉理由最长 500 字符。

## 管理端接口

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| GET | `/admin/identity-verifications?status=PENDING` | PLATFORM_ADMIN | 按状态查询实名申请 |
| PATCH | `/admin/identity-verifications/{id}` | PLATFORM_ADMIN | 通过或拒绝待审核申请 |
| GET | `/admin/orders?status={status}&productId={id}&userId={id}&page=1&pageSize=20` | PLATFORM_ADMIN | 分页筛选平台回收订单 |
| GET | `/admin/orders/{orderId}` | PLATFORM_ADMIN | 查询平台订单脱敏详情与状态历史 |
| GET | `/admin/risk-reviews?status={status}&riskLevel={level}&page=1&pageSize=20` | PLATFORM_ADMIN | 分页筛选风控审核 |
| GET | `/admin/risk-reviews/{reviewId}` | PLATFORM_ADMIN | 查询风险分数、规则命中和审核详情 |
| PATCH | `/admin/risk-reviews/{reviewId}` | PLATFORM_ADMIN | 通过、拒绝或冻结待审核订单 |
| GET | `/admin/verification-tasks?status={status}&page=1&pageSize=20` | PLATFORM_ADMIN | 查询验卡任务、尝试次数与结果 |
| GET | `/admin/appeals?status={status}&page=1&pageSize=20` | PLATFORM_ADMIN | 分页查询订单申诉 |
| PATCH | `/admin/appeals/{appealId}` | PLATFORM_ADMIN | 批准、拒绝或关闭待处理申诉 |
| POST | `/admin/settlements` | PLATFORM_ADMIN / FINANCE_ADMIN | 为验卡及风控通过的订单创建唯一结算单 |
| GET | `/admin/settlements?status={status}&orderId={id}&userId={id}&page=1&pageSize=20` | PLATFORM_ADMIN / FINANCE_ADMIN | 分页筛选结算单 |
| GET | `/admin/settlements/{settlementId}` | PLATFORM_ADMIN / FINANCE_ADMIN | 查询结算、支付、流水、对账、库存和历史 |
| POST | `/admin/settlements/{settlementId}/payments` | PLATFORM_ADMIN / FINANCE_ADMIN | 按幂等键发起模拟支付或重放结果 |
| GET | `/admin/reconciliations?status={status}&page=1&pageSize=20` | PLATFORM_ADMIN / FINANCE_ADMIN | 查询自动对账结果 |
| GET | `/admin/inventory?status={status}&productId={id}&orderId={id}&page=1&pageSize=20` | PLATFORM_ADMIN | 分页筛选卡券库存 |
| GET | `/admin/inventory/{inventoryId}` | PLATFORM_ADMIN | 查询库存详情与状态历史 |
| PATCH | `/admin/inventory/{inventoryId}/status` | PLATFORM_ADMIN | 更新库存流转状态 |

审核请求：

```json
{
  "result": "REJECTED",
  "remark": "证件信息不清晰"
}
```

`result` 为 `APPROVED` 或 `REJECTED`；拒绝时 `remark` 必填。

订单列表的 `status`、`productId`、`userId` 均可选，`pageSize` 范围为 1 至 100。管理端详情沿用用户端脱敏策略，平台管理员也不能查看卡密明文。

风控处理请求：

```json
{
  "result": "FROZEN",
  "remark": "需用户补充说明卡券来源"
}
```

`result` 支持 `APPROVED`、`REJECTED`、`FROZEN`，仅 `PENDING` 风控记录可以处理。通过后释放 `RISK_HOLD` 任务继续验卡；拒绝后订单进入 `REJECTED`；冻结后订单进入 `FROZEN`。

申诉处理请求：

```json
{
  "result": "APPROVED",
  "remark": "材料已核实，重新进入风控审核"
}
```

`result` 支持 `APPROVED`、`REJECTED`、`CLOSED`。批准申诉会把订单重新置为 `RISK_REVIEWING` 并打开原风控审核，不会直接跳过人工风控或验卡。

创建结算请求：

```json
{
  "orderId": 12
}
```

支付请求：

```json
{
  "idempotencyKey": "payment-order-12-001"
}
```

同一结算单和幂等键重复请求返回首次支付结果；已有成功支付时，新幂等键也返回已有成功结果。失败支付可使用新键重试。模拟标记包含 `MOCK_FAIL` 或 `MOCK_DECLINED` 时返回拒付，包含 `MOCK_SYSTEM` 时返回系统异常。

库存状态请求：

```json
{
  "status": "SOLD",
  "remark": "线下销售完成"
}
```

状态支持 `AVAILABLE`、`LOCKED`、`SOLD`、`INVALID`、`EXPIRED`，服务端状态机决定当前状态是否允许转换，终态库存不能恢复。

## 卡券目录与报价接口

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| GET | `/cards/categories` | 公开 | 查询启用分类与可见卡种数 |
| GET | `/cards/products?categoryId={id}` | 公开 | 查询启用卡种、面值和当前回收率 |
| GET | `/cards/products/{productId}` | 公开 | 查询一个可用卡种详情 |
| POST | `/quotes` | 公开，可选登录 | 创建 5 分钟实时报价 |
| GET | `/quotes/{quoteId}` | 公开 | 查询报价和当前有效状态 |

报价请求：

```json
{
  "cardProductId": 1,
  "faceValue": 100.00,
  "quantity": 3
}
```

金额由服务端按 `faceValue × recoveryRate × quantity` 计算。例如回收率 `0.940000` 时，上述报价返回 `estimatedAmount: 282.00`。响应同时包含报价编号、卡种快照、回收率、`expiresAt` 和 `valid`。

## 卡券运营接口

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| GET/POST | `/admin/card-catalog/categories` | PLATFORM_ADMIN | 查询或新增分类 |
| PUT | `/admin/card-catalog/categories/{id}` | PLATFORM_ADMIN | 编辑分类 |
| PATCH | `/admin/card-catalog/categories/{id}/status` | PLATFORM_ADMIN | 启用或停用分类 |
| GET/POST | `/admin/card-catalog/products` | PLATFORM_ADMIN | 查询或新增卡种 |
| PUT | `/admin/card-catalog/products/{id}` | PLATFORM_ADMIN | 编辑卡种 |
| PATCH | `/admin/card-catalog/products/{id}/status` | PLATFORM_ADMIN | 启用或停用卡种 |
| POST | `/admin/card-catalog/products/{id}/denominations` | PLATFORM_ADMIN | 新增面值 |
| PUT | `/admin/card-catalog/denominations/{id}` | PLATFORM_ADMIN | 编辑面值 |
| PATCH | `/admin/card-catalog/denominations/{id}/status` | PLATFORM_ADMIN | 启用或停用面值 |
| GET | `/admin/recovery-rates?productId={id}` | PLATFORM_ADMIN | 查询当前逐面值回收率 |
| PUT | `/admin/recovery-rates/{denominationId}` | PLATFORM_ADMIN | 新增或更新回收率 |
| GET | `/admin/recovery-rates/history?productId={id}` | PLATFORM_ADMIN | 查询费率变更历史 |

回收率变更请求必须提供 `recoveryRate`、`enabled` 和非空 `changeReason`；服务端在同一事务更新当前值并追加审计历史。

## 基础接口

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| GET | `/public/ping` | 公开 | 后端连通性测试 |
| GET | `/protected/ping` | 已认证 | 认证边界测试 |
| GET | `/admin/test/permission` | PLATFORM_ADMIN | 角色边界测试 |
| GET | `/actuator/health` | 公开 | 健康状态，不展示内部详情 |

## 错误代码

| code | HTTP | 含义 |
| --- | --- | --- |
| 40000 | 400 | 请求参数或业务校验失败 |
| 40001 | 400 | 验证码错误或过期 |
| 40002 | 400 | 收款账户姓名与实名不一致 |
| 40100 | 401 | 未认证 |
| 40101 | 401 | 手机号或密码错误 |
| 40102 | 401 | Token 无效、过期、已轮换或已退出 |
| 40300 | 403 | 无访问权限 |
| 40301 | 403 | 用户账号不可用 |
| 40302 | 403 | 未通过实名认证 |
| 40401/40402 | 404 | 实名或收款账户不存在 |
| 40403-40411 | 404 | 分类、卡种、面值、回收率、报价、订单、结算、支付或库存不存在 |
| 40901 | 409 | 手机号已注册 |
| 40902 | 409 | 实名状态冲突 |
| 40903 | 409 | 收款账户重复 |
| 40904-40906 | 409 | 分类编码、卡种编码或卡种面值重复 |
| 40907 | 409 | 报价已过期 |
| 40908/40909 | 409 | 卡种、面值或回收率暂不可报价 |
| 40910 | 409 | 卡号已提交或当前请求中重复 |
| 40911 | 409 | 幂等键已用于其他用户/请求或相同请求仍在处理中 |
| 40912 | 409 | 报价已创建订单 |
| 40913 | 409 | 订单状态迁移冲突 |
| 40914 | 409 | 订单卡种、数量或面值与报价不一致 |
| 40915 | 409 | 当前风控审核状态不允许此操作 |
| 40916 | 409 | 当前订单或申诉状态不允许此操作 |
| 40917 | 409 | 验卡消息与持久化任务不一致 |
| 40918 | 409 | 当前订单或结算状态不允许创建结算/支付 |
| 40919 | 409 | 支付幂等键与原请求冲突 |
| 40920 | 409 | 当前库存状态不允许目标转换 |
| 42901 | 429 | 登录失败次数达到限制 |
| 50301 | 503 | 验卡任务发布失败，应使用原幂等键重试 |
| 50000 | 500 | 未预期系统错误 |

## 企业端接口

- `POST /api/v1/auth/enterprise/register`：注册企业管理员并提交企业认证。
- `GET /api/v1/enterprise`、`GET /profile`：企业总览与认证资料。
- `GET/POST /api/v1/enterprise/members`、`PATCH /members/{id}/status`：成员管理。
- `POST /api/v1/enterprise/quotes`：企业批量报价。
- `GET/POST /api/v1/enterprise/batches`、`POST /batches/import`、`GET /batches/{id}`：批次管理与 CSV/Excel 导入。
- `GET/POST /api/v1/enterprise/api-keys`、`POST /api-keys/{id}/revoke`：密钥管理，Secret 仅创建时返回。
- `GET/POST/DELETE /api/v1/enterprise/ip-whitelist`：IP 白名单。
- `GET /api/v1/enterprise/api-logs`、`GET /settlements`、`GET /transactions/export`：日志、结算与 CSV 导出。
- `GET /api/v1/admin/enterprises`、`POST /{id}/review`：平台企业认证审核。

开放接口 `POST /api/v1/open/enterprise/batches` 必须携带 `X-App-Key`、`X-Timestamp`、`X-Nonce`、`X-Signature` 和 `X-Idempotency-Key`。签名原文依次为 HTTP 方法、请求路径、时间戳、Nonce 和请求体 SHA-256，以换行连接后使用 API Secret 执行 HMAC-SHA256。

新增错误码：`40103` 签名错误、`40104` 时间戳过期、`40105` Nonce 重放、`40303` IP 不允许、`40412-40415` 企业资源不存在、`40921-40924` 企业状态/成员/批次/密钥冲突、`42902` 企业 API 限流。
