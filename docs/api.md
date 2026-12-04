# 接口文档

基础地址：`http://localhost:8080`
鉴权方式：**Session + Cookie**。登录成功后服务端通过 `Set-Cookie: JSESSIONID=...` 下发会话，浏览器自动携带；命令行用 `curl -c/-b` 保存与回传。
未登录访问受保护接口 → `401`；访问不属于自己的资源 → `404`（不暴露资源是否存在）。

## 1. 账号

| 方法 | 路径 | 说明 | 请求体 | 成功响应 |
|---|---|---|---|---|
| POST | `/api/users/register` | 注册 | `{username, password, nickname?}` | `200` + 用户对象 |
| POST | `/api/users/login` | 登录，写入 Session | `{username, password}` | `200` + 用户对象 |
| POST | `/api/users/logout` | 退出，销毁会话 | — | `200` |
| GET | `/api/users/me` | 当前登录用户 | — | `200` + 用户对象 |
| PUT | `/api/users/me` | 改昵称/邮箱 | `{nickname?, email?}` | `200` + 用户对象 |
| PUT | `/api/users/me/password` | 改密码 | `{oldPassword, newPassword}` | `200` |

用户对象（**永不包含密码哈希**）：

```json
{"id":1,"username":"alice","nickname":"Alice","email":null,
 "createdAt":"2026-12-01T17:01:17","updatedAt":"2026-12-01T17:01:17"}
```

错误码：

| 状态码 | 场景 |
|---|---|
| 400 | 参数校验失败（用户名 3-32、密码 6-32、邮箱格式） |
| 401 | 用户名或密码错误；未登录 |
| 409 | 用户名已存在 |

## 2. 待办

| 方法 | 路径 | 说明 | 请求体 | 成功响应 |
|---|---|---|---|---|
| GET | `/api/todos` | 当前用户全部待办（按创建时间倒序） | — | `200` + 数组 |
| POST | `/api/todos` | 新建 | `{title, content?}` | `200` + 待办对象 |
| GET | `/api/todos/{id}` | 单条详情 | — | `200` + 待办对象 |
| PUT | `/api/todos/{id}` | 改标题/内容 | `{title, content?}` | `200` + 待办对象 |
| PATCH | `/api/todos/{id}/completed` | 标记完成/未完成 | `{completed}` | `200` + 待办对象 |
| DELETE | `/api/todos/{id}` | 删除 | — | `200` |

待办对象：

```json
{"id":1,"userId":1,"title":"第一条待办","content":"来自数据库",
 "completed":false,"createdAt":"2026-12-01T13:12:47","updatedAt":"2026-12-01T13:12:47"}
```

错误码：

| 状态码 | 场景 |
|---|---|
| 400 | 标题为空或超过 100 字；内容超过 1000 字 |
| 401 | 未登录 / 会话失效 |
| 404 | 待办不存在，**或存在但不属于当前用户** |

## 3. 调试用例（Apifox / curl）

```bash
# 1) 注册
curl -X POST http://localhost:8080/api/users/register \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"secret123","nickname":"Alice"}'

# 2) 登录并保存 Cookie
curl -c cookies.txt -X POST http://localhost:8080/api/users/login \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","password":"secret123"}'

# 3) 新建待办
curl -b cookies.txt -X POST http://localhost:8080/api/todos \
  -H "Content-Type: application/json" -d '{"title":"buy milk","content":"2L"}'

# 4) 查询列表
curl -b cookies.txt http://localhost:8080/api/todos

# 5) 越权验证（用 alice 的会话访问别人的待办）→ 期望 404
curl -i -b cookies.txt http://localhost:8080/api/todos/1

# 6) 未登录验证 → 期望 401
curl -i http://localhost:8080/api/todos
```
