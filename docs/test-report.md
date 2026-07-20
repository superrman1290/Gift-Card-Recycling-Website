# 测试报告

## 测试范围

第一阶段覆盖统一响应、请求 ID、Spring Security 401/403、公开与受保护接口、Flyway 基础角色数据、前端金额格式化、前端类型检查和生产构建。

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
| MySQL | 未验收：执行环境没有 Docker 命令 |
| Redis | 未验收：执行环境没有 Docker 命令 |
| RabbitMQ | 未验收：执行环境没有 Docker 命令 |
| 后端 | 测试配置独立启动通过；公开接口 200、匿名受保护接口 401、统一异常 400 |
| Swagger | `/swagger-ui/index.html` 返回 200，`/v3/api-docs` 返回有效 OpenAPI 3.1 文档 |
| Actuator | `/actuator/health` 返回 `{"status":"UP"}` |
| 前端 | 开发服务器启动通过；`/`、`/user`、`/enterprise`、`/admin` 均返回 200 |

## 前端视觉验收

- 使用 Playwright Core 驱动本机 Microsoft Edge。
- 桌面视口 1440×1000：首页非空，内容正确框定，无元素重叠。
- 移动视口 390×844：首页非空，文本未溢出；菜单按钮边界 40×40。
- 移动菜单点击后宽度 390px，三项入口全部可见，关闭与展开状态均通过截图检查。

## 已发生并处理的问题

1. 本机 Java 进程首次无法解析 Maven Central；使用任务级 JDK hosts 映射后依赖可下载，未修改系统 hosts。
2. 当前 Windows 沙箱中，JDK zipfs 关闭 classpath JAR 时调用 `toRealPath` 被拒绝，标准 javac 在全部 class 生成后退出失败。Maven 编译插件改用支持 Java 17 的 Eclipse 编译器后，`clean test` 与 `clean package` 均通过；应用运行时仍为 Java 17。
3. npm 默认缓存目录无写权限且便携 Node 未进入子进程 PATH；将缓存与 PATH 限定到任务临时目录后安装成功。
4. 旧 Lucide Vue 包已弃用，已迁移至 `@lucide/vue` 1.x。
5. Element Plus 首次全量注册导致约 1 MB 主包；改为按需组件解析并启用路由懒加载后，主入口降至 109.23 kB。
6. 两次 Spring Boot Maven 运行命令未将测试配置置于优先类路径，均按 MySQL 配置启动并因本机无 MySQL 失败；最终使用构建后的测试类路径直接启动，接口与 Swagger 验收通过。
7. GitHub 智能 HTTP 推送请求超时，错误为 `Error: Request timed out`，调用方为 `git.push`；当前环境未配置 GitHub 凭据。

## 阻塞项

执行 `docker compose up -d` 的实际错误为：`docker : 无法将“docker”项识别为 cmdlet、函数、脚本文件或可运行程序的名称`。安装并启动 Docker Desktop 后，必须重新完成 MySQL、Redis、RabbitMQ、生产配置后端和 Flyway 的运行验收，第一阶段才满足全部入口条件。
