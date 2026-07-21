# 数据库设计

## 约定

- MySQL 8、`utf8mb4`、业务时区 UTC+8。
- 表与字段使用小写下划线；迁移位于 `backend/src/main/resources/db/migration`。
- 已执行迁移不可修改，后续结构使用新版本文件。
- 核心实体包含 `version`、`deleted`、`created_at`、`updated_at`。

## V1 基础权限表

| 表 | 用途 | 关键约束 |
| --- | --- | --- |
| sys_user | 平台统一用户主体 | `mobile` 唯一 |
| sys_role | 角色定义 | `code` 唯一 |
| sys_permission | API 或菜单权限定义 | `code` 唯一 |
| sys_user_role | 用户与角色关系 | `(user_id, role_id)` 唯一 |
| sys_role_permission | 角色与权限关系 | `(role_id, permission_id)` 唯一 |

V2 为 `sys_user` 新增 `nickname`、`last_login_at`、`password_updated_at`，并增加状态查询索引。

## V2 认证与用户表

| 表 | 用途 | 关键约束与敏感字段 |
| --- | --- | --- |
| auth_refresh_token | Refresh Token 生命周期 | `token_hash` 唯一；只保存 SHA-256；记录过期、撤销及替代摘要 |
| user_identity_verification | 实名申请和管理员审核 | `user_id` 唯一；身份证密文、脱敏值、状态、审核人及时间 |
| user_payment_account | 用户收款账户 | 账号 AES-GCM 密文、SHA-256、脱敏值；逻辑删除与默认标记 |

## 索引

- `idx_auth_refresh_token_user_active(user_id, revoked_at, expires_at)` 支持会话查询。
- `idx_user_identity_status(status, submitted_at)` 支持管理端审核队列。
- `idx_user_payment_account_user(user_id, deleted, is_default)` 支持账户列表。
- `idx_user_payment_account_hash(user_id, account_no_hash, deleted)` 支持重复账户检查。

## V3 卡券目录与报价表

| 表 | 用途 | 关键约束 |
| --- | --- | --- |
| card_category | 卡券分类 | `code` 唯一；启用、排序和逻辑删除 |
| card_product | 卡种与发行方信息 | `code` 唯一；外键关联分类 |
| card_denomination | 卡种可报价面值 | `(product_id, face_value)` 唯一 |
| card_recovery_rate | 每个面值的当前回收率 | `denomination_id` 唯一；`DECIMAL(8,6)` |
| card_recovery_rate_history | 回收率审计历史 | 保存 old/new rate、操作人、原因和时间 |
| card_quote | 不可变报价快照 | `quote_no` 唯一；金额 `DECIMAL(18,2)`；保存过期时间 |

V3 索引覆盖公开目录的启用/排序查询、回收率按卡种查询、历史按卡种/面值/时间查询，以及报价按状态/过期时间和用户查询。报价缓存不替代 MySQL 记录，Redis 键格式为 `quote:card:{quoteId}`。

## V4 回收订单表

| 表 | 用途 | 关键约束与敏感字段 |
| --- | --- | --- |
| idempotency_record | 订单创建幂等结果 | `(business_type, idempotency_key)` 唯一；保存请求 SHA-256、所属用户、资源和 24 小时有效期 |
| recovery_order | 报价生成的回收订单快照 | `order_no`、`quote_id` 分别唯一；保存卡种、面值、数量、费率、预计金额、收款账户和来源 |
| recovery_order_card | 订单卡券 | `card_no_hash` 全局唯一；卡号/卡密 AES-GCM 密文，卡号 HMAC-SHA256 与脱敏值 |
| order_status_history | 不可变订单状态记录 | 保存新旧状态、操作类型、操作人、备注、请求 ID 和时间 |
| card_verify_task | 每卡一条验卡任务 | `task_no`、`message_id`、`order_card_id` 分别唯一；保存发布状态、次数、时间和最后错误 |

V4 主要索引覆盖用户订单时间线、平台按状态/卡种筛选、订单卡券、订单状态历史，以及待发布验卡任务扫描。订单实体保留 `version` 字段供后续并发状态迁移使用；当前 MyBatis-Plus 启用分页插件，逻辑删除继续使用统一配置。

## V5 验卡与风控表

V5 为 `card_verify_task` 增加 `consume_attempts`、`last_consumed_at`、`next_retry_at`、`dead_lettered_at` 和 `last_result_code`，用于记录消费、重试和死信终态。

| 表 | 用途 | 关键约束与字段 |
| --- | --- | --- |
| card_verify_record | 每次 Provider 验卡尝试的不可变记录 | 保存任务/消息/订单/卡券、尝试序号、结果码、Provider 状态、是否可重试和引用号 |
| risk_review | 每订单一条风控审核 | `order_id` 唯一；保存风险等级、分数、状态、决定、审核人与时间，使用 `version` 并发控制 |
| risk_rule_hit | 风控规则命中证据 | 关联审核与订单，保存规则编码、风险等级、证据和时间 |
| order_appeal | 冻结订单申诉与处理结果 | 关联订单、用户和审核人，保存原因、状态、决定、备注与时间，使用 `version` 并发控制 |

V5 索引覆盖验卡记录按任务/尝试和订单/时间查询、风控待审核队列、规则命中详情，以及申诉按状态和用户订单查询。订单、卡券和验卡任务沿用 V4 外键，验卡记录不会保存解密后的卡号或卡密。

## V5.1 风险上下文

`V5_1__risk_context.sql` 为 `recovery_order` 增加可空的 `submission_ip_hash` 和 `device_fingerprint_hash`，两者均为独立派生密钥计算的 HMAC-SHA256，不保存 IP 或设备标识原文。组合索引支持按摘要、用户和提交时间识别同上下文多账号。

## V6 结算、支付与库存表

| 表 | 用途 | 关键约束与字段 |
| --- | --- | --- |
| settlement_order | 每订单唯一结算单 | `settlement_no`、`order_id` 唯一；保存用户、收款账户脱敏快照、金额、状态、失败原因与支付时间 |
| settlement_status_history | 结算状态历史 | 保存新旧状态、操作类型、操作者、备注和时间 |
| payment_request | 幂等支付请求与结果 | `payment_no` 唯一，`(settlement_id, idempotency_key)` 唯一；保存请求摘要、Provider 状态、失败信息与完成时间 |
| payment_status_history | 支付状态历史 | 关联支付请求，保存 Provider 状态、失败码、备注与时间 |
| financial_transaction | 财务流水 | `transaction_no`、`payment_request_id` 唯一；保存资金方向、金额、状态和 Provider 流水号 |
| reconciliation_record | 自动对账结果 | `reconciliation_no`、`settlement_id` 唯一；保存应付、实付、差额、状态与核对时间 |
| card_inventory | 逐卡库存资产 | `inventory_no`、`order_card_id` 唯一；保存卡种、面值、采购成本、状态和各终态时间 |
| inventory_status_history | 库存流转历史 | 保存新旧状态、操作类型、操作者、备注和时间 |

V6 索引覆盖结算状态/用户、支付状态、资金流水订单、对账状态、库存状态/卡种和来源订单查询。所有资金与库存表通过订单、用户、支付请求或订单卡券外键维持归属完整性。

## 数据安全

- `sys_user.password_hash` 保存 BCrypt，不保存明文密码。
- 身份证号和收款账号密文包含 `key_version:base64(iv+ciphertext+tag)`。
- API 读取 `id_card_no_masked`、`account_no_masked`，普通查询不返回密文。
- Refresh Token 原文不落库，重放由 `revoked_at` 和 `replaced_by_token_hash` 检测。
- `recovery_order_card` 的卡号和卡密只保存 AES-GCM 密文；API 读取 `card_no_masked` 并对卡密返回固定掩码。
- 卡号 HMAC 使用按用途派生的密钥，不使用可离线枚举的无密钥 SHA-256；RabbitMQ 消息同样只携带密文。
- `card_verify_record` 仅保存结果元数据；`risk_rule_hit.evidence` 使用业务概述，不写卡号、卡密或账户明文。
- 结算表只保存收款账户类型与脱敏快照，不复制账号密文；库存通过 `order_card_id` 关联卡券，但库存 API 只返回脱敏卡号。
- 支付请求只保存幂等键、请求摘要和 Provider 结果，不保存认证凭据或真实渠道请求报文。

## 初始数据

V1 预置七类角色；V2 新增用户资料、实名、收款账户和审核权限。V3 预置 3 个分类、3 个卡种、8 个面值、初始逐面值回收率和目录/报价管理权限。V4 新增用户订单创建/读取权限与平台订单读取权限。V5 新增用户申诉、风控、验卡任务和申诉处理权限。V6 新增用户结算结果权限，平台/财务结算与对账权限，以及平台库存管理权限。迁移不预置业务订单、结算或库存；生产默认不创建用户。开发管理员仅在 `BOOTSTRAP_ADMIN_ENABLED=true` 且凭据由环境变量提供时创建或补充角色。

## 后续迁移

后续迁移从 V7 开始承接企业批次与开放 API，不修改已执行的 V1 至 V6 文件。

## V7 企业与开放 API

V7 新增 `enterprise`、`enterprise_member`、`enterprise_api_key`、`enterprise_ip_whitelist`、`enterprise_batch`、`enterprise_batch_item`、`enterprise_settlement` 和 `api_request_log`。`(enterprise_id, batch_no)`、`(enterprise_id, idempotency_key)`、`(enterprise_id, file_hash)` 和 `app_key` 均有唯一约束。API Secret 与卡号卡密保存 AES-GCM 密文；批次明细只向接口返回脱敏卡号，失败项不落卡密明文。
