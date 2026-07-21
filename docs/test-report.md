# 测试报告

## 测试范围

第一阶段覆盖统一响应、请求 ID、Spring Security 401/403、公开与受保护接口、Flyway 基础角色数据、前端金额格式化、前端类型检查、生产构建，以及 Docker 基础设施和前后端本机运行验收。

## 自动化测试

| 项目 | 命令 | 结果 |
| --- | --- | --- |
| 后端单元与集成测试 | `mvn -B clean test` | 通过，8/8，0 失败，0 错误 |
| 后端打包 | `mvn -B clean package` | 通过，生成可执行 Spring Boot JAR |
| 前端单元测试 | `npm run test` | 通过，2/2 |
| 前端静态检查 | `npm run lint` | 通过，0 错误，0 告警 |
| 前端生产构建 | `npm run build` | 通过，主入口 JS 109.23 kB，gzip 42.76 kB |

## 运行验收

| 服务 | 结果 |
| --- | --- |
| Docker | Docker Desktop 4.83.0、Engine 29.6.2、Compose v5.3.1，WSL 2 Linux 引擎正常 |
| MySQL | `mysql:8.4` 容器健康；Flyway V1 执行成功，历史记录 `success=1`，5 张基础业务表已创建 |
| Redis | `redis:7.4-alpine` 容器健康；使用配置密码执行 `PING` 返回 `PONG` |
| RabbitMQ | `rabbitmq:4.1-management-alpine` 容器健康；`rabbitmq-diagnostics -q ping` 返回成功 |
| 后端 | Java 17 生产配置 JAR 启动通过；经前端代理访问公开接口 200，匿名受保护接口 401 |
| Swagger | `/swagger-ui/index.html` 返回 200，`/v3/api-docs` 返回有效 OpenAPI 3.1 文档 |
| Actuator | `/actuator/health` 返回 `{"status":"UP"}` |
| 前端 | Vite 开发服务器监听 5173；`/`、`/user`、`/enterprise`、`/admin` 均完成组件挂载且无浏览器错误 |

## 前端视觉验收

- 使用 Codex 内置浏览器的 Playwright 接口完成实际页面检查。
- 桌面视口 1440×900：首页非空，内容正确框定，无元素重叠。
- 移动视口 390×844：首页非空，无横向滚动或文本溢出。
- 移动菜单展开后三项导航全部可见；三个业务路由完成懒加载，页面标题与一级标题正确。
- 页面与三个业务路由均未记录浏览器 `error` 或 `warning` 日志。

## 已发生并处理的问题

1. 本机 Java 进程首次无法解析 Maven Central；使用任务级 JDK hosts 映射后依赖可下载，未修改系统 hosts。
2. 当前 Windows 沙箱中，JDK zipfs 关闭 classpath JAR 时调用 `toRealPath` 被拒绝，标准 javac 在全部 class 生成后退出失败。Maven 编译插件改用支持 Java 17 的 Eclipse 编译器后，`clean test` 与 `clean package` 均通过；应用运行时仍为 Java 17。
3. npm 默认缓存目录无写权限且便携 Node 未进入子进程 PATH；将缓存与 PATH 限定到任务临时目录后安装成功。
4. 旧 Lucide Vue 包已弃用，已迁移至 `@lucide/vue` 1.x。
5. Element Plus 首次全量注册导致约 1 MB 主包；改为按需组件解析并启用路由懒加载后，主入口降至 109.23 kB。
6. 两次 Spring Boot Maven 运行命令未将测试配置置于优先类路径，均按 MySQL 配置启动并因当时本机无 MySQL 失败；Docker 基础设施就绪后，生产配置 JAR 已完成真实依赖启动验收。
7. GitHub HTTPS Git 传输持续超时；阶段分支最终通过仓库级临时 SSH 部署密钥推送并核对 SHA，随后删除远端部署密钥和本地临时密钥。
8. Windows 10 初次执行 `wsl --install` 停在 0%；改为启用 WSL 与虚拟机平台组件并使用 `--web-download` 后，WSL 2 安装成功。
9. Docker 刚安装后当前进程的 `PATH` 未刷新，首次拉取镜像找不到 `docker-credential-desktop`；临时补充 Docker 程序目录后拉取和启动成功。

## 阻塞项

当前无第一阶段阻塞项。运行日志提示当前 Flyway 版本官方测试支持到 MySQL 8.1，而本机使用 MySQL 8.4；本次校验和 V1 迁移均成功，后续升级依赖时需继续关注官方兼容范围。
