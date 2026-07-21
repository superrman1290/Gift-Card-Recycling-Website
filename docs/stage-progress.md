# 阶段进度

## 第一阶段：项目初始化与基础环境

状态：已完成，代码、自动化测试、构建、Docker 基础设施和本机运行验收全部通过

### 已完成功能

- 前后端工程与基础目录已建立。
- Docker Compose、环境变量模板与应用示例配置已建立。
- 统一响应、全局异常、请求 ID、基础日志、Swagger 和 Spring Security 框架已实现。
- Flyway V1 基础用户、角色、权限和关联表迁移已实现。
- 公开、认证和平台管理员权限测试接口已实现。
- 公共、个人、企业和管理端布局与一级路由已实现。

### 新增或修改文件

- 根目录：`README.md`、`.env.example`、`.gitignore`、`docker-compose.yml`。
- 后端：Maven 配置、Java 基础框架、资源配置、Flyway 迁移和测试。
- 前端：Vue 3 工程、布局、路由、API/类型/Store、样式和测试。
- 文档：PRD、架构、数据库、API、部署、安全、测试报告和阶段进度。

### 数据库变更

- 新增 `sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission`。
- 新增七类角色和第一阶段权限测试项。

### 测试与构建

- `mvn -B clean test`：通过，8 个测试全部成功。
- `mvn -B clean package`：通过，可执行 JAR 已生成。
- `npm run test`：通过，2 个测试全部成功。
- `npm run lint`：通过，0 错误、0 告警。
- `npm run build`：通过，按需加载后的主入口 JS 为 109.23 kB。
- 测试配置后端独立启动：通过。
- 公开接口：200；未认证受保护接口：401；无权限接口：集成测试返回 403。
- Swagger：200；OpenAPI 3.1 文档可读取；Actuator：`UP`。
- 前端开发服务器：`/`、`/user`、`/enterprise`、`/admin` 均返回 200。
- Docker Desktop 4.83.0、Engine 29.6.2、Compose v5.3.1：启动正常。
- MySQL 8.4、Redis 7.4、RabbitMQ 4.1：三个容器健康检查全部通过。
- Flyway：V1 迁移执行成功，5 张基础业务表及历史表已创建。
- 生产配置后端：Java 17 JAR 启动成功，真实连接 MySQL、Redis 和 RabbitMQ。
- 前端代理公开接口：200/`UP`；未认证受保护接口：401；Actuator：`UP`。
- 浏览器视觉验收：1440×900 与 390×844 均非空且无重叠或横向溢出；移动菜单和三个业务路由通过。

### 已知问题与风险

- 当前 Windows 沙箱会阻止 JDK zipfs 对 classpath JAR 执行 `toRealPath`；项目使用 Eclipse Java 编译器完成本环境构建，运行时仍为 Java 17。
- 当前 Flyway 版本提示官方测试支持到 MySQL 8.1；本次 MySQL 8.4 校验和 V1 迁移均成功。
- GitHub HTTPS Git 传输仍不稳定；已完成的阶段分支通过临时 SSH 部署密钥推送，密钥随后已删除。

### Git 提交记录

- 分支：`stage/01-project-init`。
- 首次提交：`39e39b7b0322c9f1d259af8da478d579d554aedd`，`chore: 完成第一阶段项目初始化`。
- 提交身份：仓库本地使用中性身份 `Codex Agent <codex-agent@local.invalid>`，未修改用户全局 Git 配置。
- 远端：`origin/stage/01-project-init` 已推送并跟踪，本地与远端阶段实现提交均为 `09bec8f51ceff7cdea7ed730982acd4a5b0db5f2`。
- 推送后已删除临时部署密钥；远端不保留为本次推送创建的额外密钥。

### 下一阶段入口条件

- 第一阶段测试与构建通过（已满足）。
- Docker 环境中 MySQL、Redis、RabbitMQ 与后端健康检查通过（已满足）。
- Flyway V1、Swagger、Actuator、前端代理和桌面/移动页面验收通过（已满足）。
- 阶段分支已提交并推送（已满足），可以进入第二阶段。
