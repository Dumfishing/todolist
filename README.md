z# TodoList（西二在线 · 第二轮）

一个支持**网页登录**的待办清单：Spring Boot 3.5.16 + MyBatis-Plus + MySQL 8.0，账号与待办都持久化在数据库里，用户只能操作自己的数据。

## 技术栈与版本（及选择原因）

| 组件 | 版本 | 为什么是这个版本 |
|---|---|---|
| JDK | 21.0.12.1 | 考核要求 JDK 17+（上限 25），21 为 LTS |
| Spring Boot | **3.5.16** | 考核要求 3.5.x；3.5 是 3.x 最后一个版本。**start.spring.io 已不再提供 3.5.x**（现在只有 4.x），因此手写 `pom.xml` 固定版本，3.5.16 为 Maven Central 上 3.5 分支最新补丁 |
| MyBatis-Plus | **3.5.18.1** | 最新为 3.5.19，但**阿里云镜像尚未同步**（pom 返回 404，会导致运行时 `NoClassDefFoundError`），故用镜像上最新可用版本 |
| MySQL | 8.0.46 | 本机已装，`utf8mb4` |
| 密码加密 | spring-security-crypto (BCrypt) | 只引入加密模块，不引入完整 Spring Security（避免自动接管登录页） |

## 目录结构

```
todolist/
├─ db/schema.sql                  # 建库 + 建表脚本（幂等，可重复执行）
├─ docs/
│  ├─ api.md                      # 接口文档 + curl 调试用例
│  └─ openapi.json                # OpenAPI 3.0，可导入 Apifox
├─ src/main/java/com/dumfishing/todolist/
│  ├─ TodolistApplication.java    # 启动类
│  ├─ config/PasswordConfig.java  # BCryptPasswordEncoder Bean
│  ├─ controller/                 # HTTP 层：收参数、校验、返回状态码
│  ├─ service/                    # 业务层：归属校验、密码哈希、404 规则
│  ├─ mapper/                     # 数据访问层：MyBatis-Plus BaseMapper
│  ├─ entity/                     # 与表一一对应的实体
│  └─ dto/                        # 接口入参（与实体分开，避免越权字段）
├─ src/main/resources/
│  ├─ application.yml             # 数据源配置（密码走环境变量）
│  └─ static/index.html           # 单页前端：注册/登录/资料/改密/待办
└─ src/test/java/.../TodoFlowTest.java   # 9 个端到端接口测试 + 1 个数据库故障单元测试
```

## 环境要求

- JDK 21
- Maven 3.9+
- MySQL 8.0（本机 3306，服务名 `MySQL80`）

## 初始化数据库

```bash
mysql -uroot -p < db/schema.sql
```

脚本会创建 `todo_dev` 库与 `users`、`todos` 两张表（`IF NOT EXISTS`，可重复执行）。验证：

```bash
mysql -uroot -p todo_dev -e "SHOW TABLES; DESCRIBE todos;"
```

## 配置

密码**不写进配置文件**，通过环境变量传入（`application.yml` 中为 `${DB_PASSWORD:}`）：

```powershell
# PowerShell
$env:DB_PASSWORD="你的root密码"
```

```bash
# Git Bash / macOS
export DB_PASSWORD='你的root密码'
```

## 启动与访问

```bash
mvn spring-boot:run
```

- 页面：<http://localhost:8080/>（`static/index.html`）
- 接口：<http://localhost:8080/api/todos>

停止：`Ctrl+C`。

## 测试

```bash
mvn clean test
```

测试为端到端接口测试（MockMvc + 真实 MySQL），每个用例在事务中执行并回滚，不会污染数据。**运行前必须先设置 `DB_PASSWORD`。**

覆盖内容：

- 注册 → 登录 → 查询当前用户（并断言响应中**没有** `passwordHash`）
- 重复注册 409、密码错误 401、未登录访问 401
- 待办完整增删改查（含标题为空 400、删除后查询 404）
- **越权**：用户 B 访问/删除用户 A 的待办 → 404，且 A 的数据未被破坏
- 修改资料、修改密码（旧密码失效、新密码可登录）
- 退出后会话失效

> **实际运行结果**（2026-12-04，本机 Windows 11 / JDK 21.0.12.1 / MySQL 8.0.46 实际执行；2026-12-08 新增 `TodoServiceTest` 单元测试后共 10 个用例）：
>
> ```
> [INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
> [INFO] BUILD SUCCESS
> ```

## 接口文档与 Apifox

- 文字版：[`docs/api.md`](docs/api.md)
- 可导入定义：[`docs/openapi.json`](docs/openapi.json)

Apifox 导入步骤：新建项目 → 导入数据 → OpenAPI/Swagger → 选择 `docs/openapi.json` → 导入。登录接口调用一次后，Apifox 会自动保管 `JSESSIONID`，后续受保护接口直接调用即可。调试用例见 `docs/api.md` 第 3 节。

## 设计要点（答辩用）

| 点 | 做法与理由 |
|---|---|
| 分层 | Controller 只处理 HTTP；Service 承担业务规则（归属、404）；Mapper 只做 SQL。同一段“查不到就 404”集中在 `requireOwned` 一处 |
| 鉴权 | 登录成功把 `userId` 写入 `HttpSession`，后续请求从 Session 取，**不接受前端传 userId**（否则可冒充） |
| 越权 | 访问他人资源统一返回 **404** 而非 403 —— 403 等于确认“该资源存在” |
| 密码 | 只存 BCrypt 哈希；`@JsonIgnore` 保证哈希不出现在任何响应中 |
| DTO 与实体分离 | `TodoCreateRequest` 只暴露 title/content，防止客户端传 `id`/`userId`/`completed` 篡改数据 |
| 时间字段 | 由 MySQL 默认值生成；插入后重新查询返回数据库真值（否则响应里是 `null`） |

## 已完成 / 未完成

**已完成**：建表脚本、待办增删改查、注册/登录/退出、Session 鉴权、数据归属与越权 404、个人资料修改、修改密码、单页网页、接口文档与 OpenAPI、10 个自动化测试。

**未完成**：

- Docker 容器化（选学，未做）
- 待办筛选/排序/分页、截止时间（Bonus，未做）
- 登录失败次数限制、密码强度规则（当前仅校验长度 6–32）

## 验证记录（2026-12-08 实测）

| 验证项 | 操作 | 结果 |
|---|---|---|
| 浏览器 | 注册 → 登录 → 新增待办 → 勾选完成 → 删除 → 改昵称 → 改密码 → 退出 | 全部成功；刷新后数据保留；退出后回到登录页，受保护接口需重新登录 |
| Apifox | 导入 `docs/openapi.json`；登录后调用待办接口；同一接口分别用「有会话 / 无会话 / 他人会话」各发一次 | 登录 200 并返回 `Set-Cookie: JSESSIONID`；`GET /api/todos` 200；清掉 Cookie 后 401；用户 B 访问用户 A 的待办 404，换回 A 访问同一 id 200 |
| 重启 | 停止服务后重新启动，重新登录 | 账号与待办仍在（数据存于 MySQL，非内存） |
| 空库重建 | `DROP DATABASE todo_dev` 后执行 `db/schema.sql` | 表重建成功，可注册新账号并新增待办 |
| 自动化测试 | `mvn clean test` | 见上一节「实际运行结果」 |

> 本节记录的是**实际执行**的结果，不是预期结果。

## 已知问题

- 错误响应直接用 `ResponseStatusException` 映射状态码，未做全局异常处理器（`@RestControllerAdvice`），错误体为 Spring 默认 JSON。
- 会话存于内存，**应用重启后需要重新登录**（待办与账号数据不受影响，存在 MySQL 中）。
- 测试依赖本机 MySQL 与 `DB_PASSWORD` 环境变量，未使用内存数据库。
- 前端为单文件原生 JS，未做样式美化（考核不计入视觉设计）。

## 页面操作路径

1. 打开 <http://localhost:8080/> → 在“注册”区填用户名（3–32）与密码（6–32）→ 注册
2. 用同一账号登录 → 页面切换到“我的待办”
3. 填标题（必填）与内容（可选）→ 新增；勾选复选框标记完成；点删除
4. “我的资料”可改昵称/邮箱，“修改密码”需先输入原密码
5. 点“退出”后，受保护数据重新不可访问



