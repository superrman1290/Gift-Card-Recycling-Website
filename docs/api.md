# API 文档

## 通用约定

- 基础路径：`/api/v1`。
- 内容类型：`application/json`。
- 可选请求头：`X-Request-Id`，仅接受 8 至 64 位字母、数字、点、下划线和连字符。
- 响应头：`X-Request-Id`。
- 完整 OpenAPI 文档：`/swagger-ui/index.html` 和 `/v3/api-docs`。

## 统一响应

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "requestId": "6c74fd7c-cc69-47eb-b215-219a30f51291",
  "timestamp": "2026-07-20T14:30:00+08:00"
}
```

## 第一阶段接口

| 方法 | 路径 | 权限 | 用途 |
| --- | --- | --- | --- |
| GET | `/api/v1/public/ping` | 公开 | 后端连通性测试 |
| GET | `/api/v1/protected/ping` | 已认证 | 认证边界测试 |
| GET | `/api/v1/admin/test/permission` | PLATFORM_ADMIN | 角色边界测试 |
| GET | `/api/v1/public/errors/sample` | 公开 | 统一业务异常格式测试 |
| GET | `/actuator/health` | 公开 | 基础设施健康汇总，不展示内部详情 |

## 错误代码

| code | HTTP | 含义 |
| --- | --- | --- |
| 40000 | 400 | 请求参数或业务校验失败 |
| 40100 | 401 | 未认证 |
| 40300 | 403 | 无访问权限 |
| 50000 | 500 | 未预期系统错误 |

