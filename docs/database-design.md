# 数据库设计

## 约定

- MySQL 8，字符集 `utf8mb4`，业务时区 UTC+8。
- 表名、字段名和索引名使用小写下划线。
- 迁移文件位于 `backend/src/main/resources/db/migration`。
- 已执行的迁移不可修改；新增结构使用新的版本文件。
- 核心实体包含 `version`、`deleted`、`created_at`、`updated_at`。

## 第一阶段表

| 表 | 用途 | 关键约束 |
| --- | --- | --- |
| sys_user | 平台统一用户主体 | `mobile` 唯一 |
| sys_role | 角色定义 | `code` 唯一 |
| sys_permission | API 或菜单权限定义 | `code` 唯一 |
| sys_user_role | 用户与角色关系 | `(user_id, role_id)` 唯一 |
| sys_role_permission | 角色与权限关系 | `(role_id, permission_id)` 唯一 |

## 初始角色

迁移预置角色代码 `USER`、`ENTERPRISE_ADMIN`、`ENTERPRISE_MEMBER`、`PLATFORM_ADMIN`、`RISK_AUDITOR`、`FINANCE_ADMIN` 和 `CUSTOMER_SERVICE`。不预置用户、密码或真实业务数据。

## 后续迁移计划

- V2：用户、实名、收款账户与刷新令牌相关结构。
- V3：卡券目录、面额、回收率与报价结构。
- 订单、验卡、风控、结算、库存和企业批次由各自阶段新增，第一阶段不提前建表。

