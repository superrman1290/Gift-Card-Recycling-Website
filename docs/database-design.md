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

## 数据安全

- `sys_user.password_hash` 保存 BCrypt，不保存明文密码。
- 身份证号和收款账号密文包含 `key_version:base64(iv+ciphertext+tag)`。
- API 读取 `id_card_no_masked`、`account_no_masked`，普通查询不返回密文。
- Refresh Token 原文不落库，重放由 `revoked_at` 和 `replaced_by_token_hash` 检测。

## 初始数据

V1 预置七类角色；V2 新增用户资料、实名、收款账户和审核权限。V3 预置 3 个分类、3 个卡种、8 个面值、初始逐面值回收率和目录/报价管理权限。生产默认不创建用户。开发管理员仅在 `BOOTSTRAP_ADMIN_ENABLED=true` 且凭据由环境变量提供时创建或补充角色。

## 后续迁移

V4 将在第三阶段基线之上新增订单和加密卡密结构，不修改已执行的 V1 至 V3 文件。
