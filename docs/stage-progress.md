# 阶段进度

## 第一阶段：项目初始化与基础环境

状态：已完成并推送 `stage/01-project-init`

### 已完成功能

- 前后端工程、Docker Compose 和环境变量模板。
- 统一响应、异常、请求 ID、日志、Swagger 与 Spring Security 基础框架。
- Flyway V1 用户、角色、权限及关联表。
- 公共、个人、企业和管理端基础布局与路由。

### 验收记录

- 后端 8 个测试、打包、前端 2 个测试、lint 和构建通过。
- MySQL、Redis、RabbitMQ、后端、前端和桌面/移动浏览器运行通过。
- 分支 `stage/01-project-init` 已提交并推送远端。

---

## 第二阶段：用户认证与权限

状态：已完成，代码、自动化测试、构建、真实基础设施、API 和浏览器验收全部通过

### 已完成功能

- 手机号注册、配置化模拟短信验证码和 BCrypt 密码登录。
- JWT Access Token、48 字节随机 Refresh Token、SHA-256 存储与原子轮换。
- 退出登录、Redis Access Token 黑名单和登录失败限制。
- 用户资料、实时数据库角色加载和 USER/PLATFORM_ADMIN 权限边界。
- 实名提交、状态机、管理员审核、敏感字段加密/脱敏和礼品卡提交资格门禁。
- 收款账户列表、新增、默认切换、删除、实名姓名一致性和重复校验。
- 前端登录/注册、用户中心、实名、收款账户、管理端总览和实名审核页面。
- Axios Bearer 注入、401 单次合并刷新、Pinia 会话和前端角色路由守卫。

### 新增或修改文件

- 后端：`auth`、`user` 模块，JWT 过滤器，配置、加密、摘要、脱敏工具及第二阶段测试。
- 数据库：`V2__auth_user_identity_payment.sql`。
- 前端：认证/用户 API、会话 Store、角色路由、公共/个人/管理页面与响应式样式。
- 配置：`.env.example`、`application.yml`、`application-example.yml`、Maven JWT 依赖。
- 文档：README、PRD、架构、数据库、API、安全、部署、测试报告和阶段进度。

### 数据库变更

- `sys_user` 新增昵称、最近登录和密码更新时间。
- 新增 `auth_refresh_token`、`user_identity_verification`、`user_payment_account`。
- 新增用户资料、实名、收款账户和管理员实名审核权限。
- 密码 BCrypt；身份证/账户 AES-256-GCM；Refresh Token/账户摘要 SHA-256。

### 测试与构建

- `mvn -B clean test`：20/20 通过。
- `mvn -B clean package`：20/20 通过并生成可执行 JAR。
- `npm run test`：4/4 通过。
- `npm run lint`：0 错误、0 告警。
- `vue-tsc -b --force`：通过。
- `npm run build`：通过，3503 个模块，12.37 秒。
- Docker 三项基础设施 healthy；Flyway V2 在 MySQL 8.4 执行成功。
- 真实 API 从注册到退出闭环通过，401/403/400/409 边界符合预期。
- 数据库核验 BCrypt、非明文、UTF-8、AES 密文和 64 位 SHA-256 全部通过。
- 浏览器 1440×900、390×844 页面非空、无横向溢出/重叠，控制台 0 error/warn。

### 已知问题与风险

- Flyway 当前版本提示官方验证到 MySQL 8.1；MySQL 8.4 的 V1/V2 实际迁移和重启校验均成功。
- 当前 AES 密钥版本可标识但解密只加载单一活动密钥，生产轮换前需要实现密钥环。
- RabbitMQ 在本阶段只做健康检查，业务消息从后续验卡阶段开始使用。

### Git 提交记录

- 分支：`stage/02-auth-user`。
- 阶段提交信息：`feat: 完成第二阶段用户认证与权限`。
- 远端基准：`origin/stage/02-auth-user`，本地分支通过 upstream 跟踪该阶段分支。

### 下一阶段入口条件

- 第二阶段自动化测试、构建、真实基础设施和浏览器验收已满足。
- 第二阶段提交已推送，并已从该基线创建 `stage/03-card-quotation`。
- 第三阶段只进入卡券目录与报价，不提前实现订单、验卡、结算或库存。

---

## 第三阶段：卡券目录与报价

状态：功能、自动化测试、构建、真实基础设施、API 和浏览器验收全部通过

### 已完成功能

- 卡券分类、卡种、面值的新增、编辑、启用和停用。
- 逐面值当前回收率、启停配置和包含 old/new rate、操作人、原因的变更历史。
- 用户公开卡券分类、卡种列表和详情，只显示完整可报价配置。
- `BigDecimal` 金额计算，默认 5 分钟有效期，MySQL 不可变报价记录。
- Redis `quote:card:{quoteId}` 限时缓存、缓存优先查询和 MySQL 回退。
- 用户端 `/cards`、`/cards/{id}`、`/quote` 页面和实时报价倒计时。
- 管理端 `/admin/card-catalog` 分类、卡种、面值、回收率和历史操作页面。
- 3 张本地 WebP 零售场景素材，运行时不依赖外部图片服务。

### 数据库变更

- Flyway `V3__card_catalog_and_quotation.sql` 新增 6 张业务表。
- 预置 3 个分类、3 个卡种、8 个面值和初始逐面值回收率。
- 新增用户目录/报价权限和平台管理员目录/回收率管理权限。
- 金额和费率全部使用 `DECIMAL`，报价保存生成时的完整计算快照。

### 测试与构建

- `mvn -B clean test`：23/23 通过。
- `mvn -B clean package`：23/23 通过并生成可执行 JAR。
- `npm run test`：4/4 通过。
- `npm run lint`：0 错误、0 告警。
- `vue-tsc -b --force`：通过。
- `npm run build`：通过，3514 个模块，17.07 秒。
- MySQL 8.4 Flyway V3 成功；Redis 报价键存在，首次核验 TTL 为 283 秒。
- 真实 API 基础报价 `282.00`，临时费率调整后 `282.30`，恢复 `0.940000` 并保留历史。
- 浏览器 1440×900、390×844 的目录、报价和管理页通过，无页面横向溢出或控制台错误。

### 已知问题与风险

- Flyway 当前版本提示官方验证到 MySQL 8.1；MySQL 8.4 的 V1 至 V3 实际校验、迁移和启动均成功。
- Redis 报价键到期或丢失时回退 MySQL，因此不会丢失报价；高峰期仍需按 5 分钟窗口规划容量。
- 当前只提供报价，不创建订单；订单阶段必须调用服务端有效性校验，不能信任前端倒计时。

### Git 信息

- 分支：`stage/03-card-quotation`。
- 基线：第二阶段提交 `031de7baea066249c26a9b23ff18880a31c4a9a0`。
- 阶段提交信息：`feat: 完成第三阶段卡券目录与报价`。

### 下一阶段入口条件

- 第三阶段只读目录和限时报价已形成稳定接口，订单阶段可引用 `quoteId` 并调用服务端有效性检查。
- 第四阶段再进入订单、加密卡密和状态机，不在本阶段引入验卡、结算或库存。

---

## 第四阶段：回收订单

状态：功能、自动化测试、构建、真实基础设施、API、RabbitMQ 和浏览器验收全部通过

### 已完成功能

- 有效报价创建订单，重新校验实名、收款账户归属、报价归属/有效期和卡种/数量/面值一致性。
- 24 小时幂等记录与规范化请求 SHA-256；同请求重放返回原订单，不重复建卡或发消息。
- 卡号/卡密 AES-256-GCM 加密，卡号 HMAC-SHA256 全局防重，统一卡号脱敏和卡密全隐藏。
- 订单、卡券、初始状态历史、每卡验卡任务、报价消费和幂等结果事务落库。
- 显式订单状态机，为后续风控、验卡、结算和库存状态迁移预留受控路径。
- RabbitMQ durable exchange/queue/binding 与每卡一条密文验卡任务发布；失败可使用原幂等键补发。
- 用户本人订单分页/状态筛选、详情和状态历史；平台管理员按状态/卡种/用户筛选及脱敏详情。
- 用户端报价回流、提交页、订单列表/详情；管理端订单列表/详情及移动端响应式布局。

### 数据库变更

- Flyway `V4__recovery_order.sql` 新增 `idempotency_record`、`recovery_order`、`recovery_order_card`、`order_status_history`、`card_verify_task`。
- `quote_id`、卡号 HMAC、幂等业务键、任务编号、消息 ID 和每卡任务均有唯一约束。
- 用户新增订单创建/读取权限，平台管理员新增全平台订单读取权限。
- MyBatis-Plus 启用分页插件，订单实体保留 `version` 字段供后续状态迁移并发控制。

### 测试与构建

- `mvn -B clean test`：29/29 通过。
- `mvn -B clean package`：29/29 通过并生成可执行 JAR。
- `npm run test`：4/4 通过。
- `npm run lint`：0 错误、0 告警。
- `vue-tsc -b` 与 `npm run build`：通过。
- MySQL 8.4 Flyway V4 成功，5 张新表存在；MySQL、Redis、RabbitMQ、后端健康检查全部正常。
- 真实 API 两卡订单闭环和幂等重放通过；订单 1 有 2 张卡、2 个任务、1 条历史和 1 条幂等记录。
- RabbitMQ 每卡消息已入队，正文包含密文且不含输入明文；浏览器订单 2 状态 `SUBMITTED`、任务 `PUBLISHED`。
- 浏览器桌面与 390×844 移动端的提交、用户订单、管理订单均通过，无页面级横向溢出、控件重叠或控制台错误。

### 已处理问题

- 卡号/卡密输入被浏览器密码管理器误填：使用每卡动态 `name`，卡密设置 `autocomplete="new-password"`。
- 移动端确认区域出现在卡号卡密之前：调整移动端网格顺序，复查为先输入再确认。

### 已知问题与风险

- 当前只实现验卡任务生产者，队列消息会等待第五阶段消费者处理。
- Broker 接收与任务 `PUBLISHED` 标记不是原子事务，极端中断可能重复发布；消费者必须按 `messageId` 幂等。
- Flyway 当前版本提示官方验证到 MySQL 8.1；MySQL 8.4 的 V1 至 V4 实际迁移、校验和运行成功。
- AES 密文支持版本标识但当前只加载单一活动密钥，生产轮换前需要实现密钥环。

### Git 信息

- 分支：`stage/04-recovery-order`。
- 基线：第三阶段提交 `0bf4ccd366a5f00f5d7573aeb0bfdb5f9991503f`。
- 阶段提交信息：`feat: 完成第四阶段回收订单`。

### 下一阶段入口条件

- 第四阶段订单写入、敏感数据保护、任务持久化和 RabbitMQ 生产者已形成稳定边界。
- 第五阶段从 `shouka.card.verify.tasks` 实现幂等消费者和模拟验卡，不提前进入真实支付、结算或库存。

---

## 第五阶段：验卡与风控

状态：功能、自动化测试、构建、真实基础设施、API 和浏览器验收全部通过

### 已完成功能

- RabbitMQ 主队列消费者按 `messageId` 和持久化任务终态幂等处理，主队列声明保持与第四阶段兼容。
- 独立死信 exchange/queue/binding；可重试系统异常默认最多三次，耗尽后显式发布死信。
- 确定性模拟验卡 Provider 覆盖成功、无效卡、已使用、余额不足和系统异常，每次尝试写入验卡记录。
- 验卡前执行新用户大额、日/月累计金额、异常频率、同设备/IP/收款账户多账号、高风险卡种、实名账户不一致、重复卡号和历史验卡错误规则。
- 无命中自动通过；命中后支持人工通过、拒绝和冻结，并统一记录订单状态历史。
- 冻结订单支持本人申诉；管理员可批准后重新打开风控、拒绝或关闭申诉。
- 管理端新增风控列表/详情、验卡任务和订单申诉页面；用户冻结订单详情新增申诉表单。
- 卡号卡密请求拒绝 Unicode 控制字符与格式控制字符，避免不可见字符污染脱敏值和运营页面。

### 数据库变更

- Flyway `V5__verification_and_risk.sql` 扩展 `card_verify_task` 的消费、重试、死信和结果字段。
- 新增 `card_verify_record`、`risk_review`、`risk_rule_hit`、`order_appeal` 四张表及查询索引。
- Flyway `V5_1__risk_context.sql` 增加 IP/设备 HMAC 摘要字段及关联查询索引。
- 新增用户申诉权限，以及平台风控读取/处理、验卡任务读取和申诉处理权限。

### 测试与构建

- `mvn -B test`：34/34 通过，0 失败、0 错误。
- `mvn -B -DskipTests package`：通过并生成可执行 JAR。
- `npm run test`：4/4 通过。
- `npm run lint`：0 错误、0 告警。
- `npm run type-check` 与 `npm run build`：通过。
- MySQL、Redis、RabbitMQ healthy；Flyway V1 至 V5.1 均成功，Actuator `UP`，主队列有 1 个消费者。
- 第四阶段三条存量任务全部消费成功；系统异常任务三次尝试后进入 `DEAD`，死信队列收到一条消息。
- 真实 API 完成自动验卡、风控冻结、用户申诉、重开风控、人工放行和死信闭环。
- 桌面端新增四类管理页面与 390×844 移动端申诉/验卡页面通过；根节点无横向溢出。

### 已处理问题与风险

- 重启长期运行的 Vite 开发服务，清除导致新增懒加载路由空白的旧模块缓存。
- 补充卡号卡密控制字符校验和 DTO 测试，防止脚本或异常客户端提交不可见字符。
- 当前模拟 Provider 只用于本地验收；真实 Provider 仍需签名、超时、熔断、退避重试和凭据托管。
- 当前重试在单次消费调用内完成，生产接入外部 Provider 前应升级为异步指数退避。
- Flyway 对本机 MySQL 8.4 的 V1 至 V5.1 实际迁移、校验和重启均成功，仍保留官方版本支持提示风险。

### Git 信息

- 分支：`stage/05-verify-risk`。
- 基线：第四阶段提交 `2f0a07dc5f47f9834b54bbd9914d371c320fa729`。
- 阶段提交信息：`feat: 完成第五阶段验卡与风控`。

### 下一阶段入口条件

- 第五阶段已把订单推进到可审计的 `VERIFIED`、`VERIFY_FAILED`、`REJECTED`、`FROZEN` 等受控状态。
- 第六阶段再进入结算、支付与库存，不在第五阶段写入付款结果或库存资产。

---

## 第六阶段：结算支付与库存

状态：功能、自动化测试、构建、真实基础设施、API 和浏览器验收全部通过

### 已完成功能

- 为 `VERIFIED` 且风控 `AUTO_APPROVED/APPROVED` 的订单创建唯一结算单，订单进入 `SETTLING`。
- `PaymentProvider` 抽象与确定性 `MockPaymentProvider`，覆盖成功、拒付和系统异常。
- 支付按结算单和幂等键唯一；同键重放返回首次结果，成功后新键也返回已有成功支付。
- 失败支付记录失败码和原因，订单进入 `PAYMENT_FAILED`；使用新键可重新进入结算并成功。
- 成功支付原子写入财务流水、自动对账和逐卡库存，订单经 `PAID`、`INVENTORIED` 到 `COMPLETED`。
- 库存采购成本按两位小数分摊，最后一张吸收尾差；状态机管理可用、锁定、售出、无效和过期。
- 用户订单详情新增结算结果；运营后台新增结算/对账、库存页面、导航和总览统计。

### 数据库变更

- Flyway `V6__settlement_payment_inventory.sql` 新增 8 张表：
  `settlement_order`、`settlement_status_history`、`payment_request`、`payment_status_history`、
  `financial_transaction`、`reconciliation_record`、`card_inventory`、`inventory_status_history`。
- 每订单唯一结算、每结算/幂等键唯一支付、每支付唯一财务流水、每结算唯一对账、每订单卡券唯一库存。
- 新增用户结算结果权限，平台/财务结算与对账权限，以及平台库存管理权限。

### 测试与构建

- `mvn -B test`：39/39 通过，0 失败、0 错误、0 跳过。
- `mvn -B -DskipTests package`：通过并生成可执行 JAR。
- `npm run test`：4/4 通过。
- `npm run lint`：0 错误、0 告警。
- `npm run type-check` 与 `npm run build`：通过。
- MySQL、Redis、RabbitMQ healthy；Flyway V6 成功，8 张新表存在，Actuator `UP`。
- 真实 API 完成成功支付幂等、拒付重放、新键重试、流水、对账、入库和库存终态闭环。
- 桌面端和 390×844 移动端完成结算、库存、详情抽屉和用户结算结果验收，无根页面横向溢出。

### 已处理问题与风险

- 多卡集成测试消费全部验卡任务，避免订单停留在 `VERIFYING`。
- 修正 MyBatis 忽略 `null` 更新导致的重试成功后旧失败原因残留，并增加数据库回归断言。
- 宽表改为局部滚动并处理长编号省略；移动侧栏品牌和全宽抽屉完成响应式修正。
- 当前支付和对账为本地模拟实现；真实渠道接入前仍需资金审批、回调验签、退款冲正和渠道账单对账。

### Git 信息

- 分支：`stage/06-settlement-inventory`。
- 基线：第五阶段提交 `0d1654469994826fc033b1082cf0193815aa7344`。
- 阶段提交信息：`feat: 完成第六阶段结算支付与库存`。

### 下一阶段入口条件

- 第六阶段已形成从验卡成功到付款、对账、入库和订单完成的可审计闭环。
- 第七阶段再进入企业端批次与开放 API，不在本阶段提前实现企业签名鉴权或批量业务。

---

## 第七阶段：企业端与开放 API

状态：功能、自动化测试、构建、真实基础设施、API 和浏览器验收全部通过。

### 已完成功能

- 企业注册、认证审核、成员角色和企业 ID 强隔离。
- 企业批量报价，JSON、CSV、XLS、XLSX 批次提交和逐行结果。
- 企业批次号、幂等键、文件 SHA-256 防重复处理。
- API Key/Secret、IP 白名单、HMAC-SHA256、300 秒时间窗、Nonce 防重放、Redis 限流和全请求日志。
- 企业结算记录、交易明细 CSV 导出以及企业端和管理端页面。

### 数据库变更

- Flyway `V7__enterprise_open_api.sql` 新增 8 张企业业务与安全审计表。
- 新增企业管理员、企业成员和平台企业审核权限映射。

### 测试与构建

- `mvn -B clean test`：44/44 通过；后端打包通过。
- 前端 ESLint 0 告警，Vitest 4/4、`vue-tsc -b` 和 Vite production build 通过。
- MySQL、Redis、RabbitMQ healthy；Flyway V7 成功，8 张新表存在，Actuator `UP`。
- 真实 API 跑通企业注册、审核、密钥、白名单、签名批次、调用日志和企业结算。
- 桌面与 390×844 移动端企业总览、注册、批次抽屉和开放接口页通过，无根节点横向溢出或控制台错误。

### Git 信息

- 分支：`stage/07-enterprise-openapi`。
- 基线：第六阶段提交 `c0efef4e3bf5df44675839201e7eb7ff6db5a098`。

---

## 第八阶段：运营后台与数据统计

状态：功能、角色隔离、自动化测试、构建、真实基础设施和浏览器验收均已完成并推送。

### 已完成功能

- 用户检索、客服工单、黑名单、操作日志、审计日志、受控 CSV 导出和运营统计仪表盘。
- 统计直接聚合用户、实名、企业、订单、交易、支付、验卡、风控和库存数据，并提供卡种排行。
- 风控、财务、客服与平台管理员的菜单、路由和服务端权限隔离。
- 完整卡密只允许平台管理员二次确认后查看，必须填写业务理由，并写入 `admin_audit_log`。

### 数据库与验证

- Flyway `V8__admin_operations_statistics.sql` 新增工单、黑名单、操作日志和审计日志表及查询索引。
- 新增统计 Service 单元测试与后台角色隔离集成测试；后端 46 项测试全部通过。
- 前端类型检查、ESLint、Vitest 与生产构建通过；桌面和 390×844 页面无控制台错误或根节点横向溢出。
- 分支：`stage/08-admin-statistics`；提交：`ce74182 feat: 完成第八阶段运营后台与数据统计`；已推送至 `origin/stage/08-admin-statistics`。

---

## 第九阶段：最终验证、测试与部署

状态：已完成。最终自动化、真实基础设施、Windows、Linux、浏览器、安全扫描与文档收尾完成；第九阶段已合并至 `main` 并推送远端。

### 最终验收

- 后端 `mvn -B clean test package -DforkCount=0`：46 项通过，0 失败、0 错误、0 跳过，并生成可执行 JAR。
- 前端 `npm install`、Vitest 4/4、ESLint 0 告警、类型检查和生产构建均通过。
- Docker Compose 三项基础设施 healthy；MySQL Flyway V1-V8 校验成功，V8 四张运营表和 22 个关联索引已核对。
- Windows JAR 与 Linux Java 17 容器均成功连接 MySQL、Redis、RabbitMQ 并启动；浏览器桌面与 390×844 验证无控制台错误或根节点横向溢出。
- Git/日志扫描未发现真实 Token、私钥、运行产物或生产敏感字段日志；数据库卡号和卡密均为版本化密文。
- 分支：`stage/09-final-validation`；阶段提交：`8891b7c chore: 完成第九阶段最终验证与交付`；`main` 与该阶段提交保持相同验证基线并已推送。
