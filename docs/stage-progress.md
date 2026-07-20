# 阶段进度

## 第一阶段：项目初始化与基础环境

状态：代码、测试与构建完成；Docker 基础设施运行验收阻塞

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
- Playwright 视觉验收：1440×1000 与 390×844 均非空且无重叠；移动菜单展开后三项入口全部可见。

### 已知问题

- 执行 `docker compose up -d` 失败，当前环境没有 Docker 命令。
- MySQL、Redis、RabbitMQ、生产配置后端与 Flyway 的容器运行验收尚未完成。
- 当前 Windows 沙箱会阻止 JDK zipfs 对 classpath JAR 执行 `toRealPath`；项目使用 Eclipse Java 编译器完成本环境构建，运行时仍为 Java 17。

### Git 提交记录

- 分支：`stage/01-project-init`。
- 首次提交：`39e39b7b0322c9f1d259af8da478d579d554aedd`，`chore: 完成第一阶段项目初始化`。
- 提交身份：仓库本地使用中性身份 `Codex Agent <codex-agent@local.invalid>`，未修改用户全局 Git 配置。
- Push：失败。实际错误为 `Error: Request timed out`（`git.push`），且当前环境没有 GitHub 凭据。

### 下一阶段入口条件

- 第一阶段测试与构建通过（已满足）。
- Docker 环境中 MySQL、Redis、RabbitMQ 与后端健康检查通过。
- 阶段分支已提交并推送，之后才可进入第二阶段。
