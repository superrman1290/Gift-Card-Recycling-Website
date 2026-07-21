# 架构设计

## 总体架构

系统采用模块化单体。Vue 单页应用访问 Spring Boot REST API；Spring Security 执行 JWT 身份认证和角色授权；MySQL 持久化用户、卡券配置与不可变报价，Redis 保存短期认证状态和限时报价，RabbitMQ 保留给后续异步验卡阶段。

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
Future verification flow -> RabbitMQ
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
| enterprise、order 等 | 保留后续阶段领域边界，当前未实现业务 |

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

## 卡券目录与报价

1. 公共目录只组合启用分类、启用卡种、启用面值和启用回收率。
2. 报价服务重新读取数据库配置，不信任前端传入的回收率或预计金额。
3. 金额以 `BigDecimal` 计算并 `HALF_UP` 保留两位小数。
4. 完整报价快照先写 MySQL，再以相同有效期写入 Redis。
5. 查询优先读取 Redis，未命中时回退 MySQL；有效报价重新缓存到剩余 TTL。
6. 运营端回收率写入当前表，并在同一事务追加不可变历史记录。

## 前端结构

- `api` 封装请求、Bearer Header、401 单次刷新和统一错误消息。
- `stores/auth.ts` 管理当前用户与登录状态；会话存入 `sessionStorage`。
- `router` 同时检查登录态和角色；服务端权限仍是最终边界。
- 公共、个人和工作台布局分离，业务页面提供加载、空数据、失败和提交状态。
- 卡券目录、详情和报价使用公开布局；运营配置使用管理员工作台和服务端角色授权。
