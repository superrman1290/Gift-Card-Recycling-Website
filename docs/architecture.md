# 架构设计

## 总体架构

第一阶段采用模块化单体。浏览器通过 Vue 单页应用访问 Spring Boot REST API；Spring Boot 连接 MySQL、Redis 和 RabbitMQ。当前阶段仅 MySQL 用于基础权限数据持久化，Redis 与 RabbitMQ 完成连接和健康检查，业务缓存与消息队列将在后续阶段启用。

```text
Browser
  -> Vue 3 / Element Plus
  -> /api/v1
  -> Spring Security
  -> Controller
  -> Application Service
  -> Domain Service
  -> Mapper / Repository
  -> MySQL

Spring Boot -> Redis
Spring Boot -> RabbitMQ
```

## 后端模块边界

| 包 | 责任 |
| --- | --- |
| common | 配置、异常、响应、安全、审计、幂等、加密与通用工具 |
| auth、user | 认证与个人用户领域 |
| enterprise、openapi | 企业与开放接口领域 |
| cardcatalog、quotation | 卡券目录与报价领域 |
| recoveryorder | 回收订单与状态流转 |
| cardverify、riskcontrol | 验卡与风险控制 |
| settlement、payment、inventory | 结算、支付与库存 |
| filestorage | 文件存储抽象 |
| customerservice、statistics、system | 客服、统计和系统管理 |

第一阶段仅 `common` 与 `system` 包包含运行代码，其余边界保留在设计中，避免提前实现后续业务。

## 请求处理

1. `RequestIdFilter` 接受安全格式的 `X-Request-Id` 或生成 UUID。
2. 请求 ID 写入响应头和 MDC。
3. Spring Security 执行公开、认证和角色边界检查。
4. Controller 返回 `ApiResponse`；业务异常由全局处理器统一转换。
5. 请求完成日志只记录方法、路径、状态、耗时和 MDC 请求 ID。

## 前端结构

- `api` 统一封装 Axios 请求。
- `types` 保存共享 API 与路由类型。
- `stores` 保存 Pinia 应用状态。
- `layouts` 提供公共、个人、企业和管理布局。
- `views` 按公开、个人、企业和管理区域扩展。

