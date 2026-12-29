# DnsNeko

 DnsNeko 是一个前后端分离的二级域名分发与管理系统，提供用户侧域名申请、DNS 解析管理、消息通知、工单处理，以及管理员侧审核、内容审查、统计分析、系统设置等能力。

## 项目组成

- **后端**：`DnsNeko-Backend`
  - Spring Boot 3.3.5
  - MyBatis-Plus 3.5.7
  - MySQL 8
  - Redis
  - JWT

- **前端**：`DnsNeko-Client`
  - Vue 3
  - TypeScript
  - Vite
  - Element Plus
  - Axios


## 后端部署说明

### 1. 基础环境

- **Java**：17
- **MySQL**：8.x
- **Redis**：6.x 或以上
- **Maven**：可使用项目自带 `mvnw.cmd`

### 2. 后端关键配置

后端配置文件路径：`DnsNeko-Backend/src/main/resources/application.properties`

**生产环境将 application.properties 放到 jar 打包文件外部同级目录，外部配置文件会覆盖默认配置文件**

需要重点确认以下配置：

#### 数据库配置

```properties
spring.datasource.url=jdbc:mysql://127.0.0.1:3306/dns_neko?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
spring.datasource.username=root
spring.datasource.password=your_password
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
```

#### Redis 配置

```properties
spring.data.redis.host=127.0.0.1
spring.data.redis.port=6379
spring.cache.type=redis
```

#### JWT 配置

```properties
jwt.secret=REPLACE_WITH_A_SECURE_32_BYTE_MINIMUM_SECRET
jwt.expiration=604800000
```

说明：

- **`jwt.secret` 必须配置**
- **`jwt.secret` 长度至少为 32 字节**
- **生产环境必须替换为高强度随机密钥，禁止使用默认示例值**

#### CORS 配置

```properties
app.cors.allowed-origin-patterns=http://localhost:5173,http://127.0.0.1:5173
```

#### Cookie Secure 配置

生产环境需启用 https 并配置：

```properties
auth.cookie.secure=true
```

以保证安全性

**测试环境或使用 http 协议请配置为 false，否则会导致无法登录！**

说明：

- **开发环境**：通常填写本地 Vite 地址
- **生产环境**：请替换为实际前端域名或反向代理域名
- 多个来源使用英文逗号分隔

### 3. 数据库初始化

后端启动时会检查 MySQL 连接，自动初始化数据库


### 4. 启动后端

在 `DnsNeko-Backend` 目录执行：

```bash
mvnw.cmd spring-boot:run
```

默认启动地址：

```text
http://localhost:8080
```

## 前端部署说明

### 1. 安装依赖

在 `DnsNeko-Client` 目录执行：

```bash
npm install
```

### 2. 本地开发启动

```bash
npm run dev
```

默认访问地址：

```text
http://localhost:5173
```

### 3. 前端构建

```bash
npm run build
```

前端请求基础地址通过 `VITE_API_BASE_URL` 配置，生产环境默认读取：

```text
DnsNeko-Client/.env.production
```

当前默认配置为：

```env
VITE_API_BASE_URL=/api
```

这表示生产环境下前端会请求当前站点下的 `/api/...` 接口，适合配合 Nginx 或反向代理统一使用同一域名部署。

如果你希望前端直接请求独立后端域名，可改为：

```env
VITE_API_BASE_URL=https://api.example.com
```

修改后重新执行前端构建。

构建产物位于：

```text
DnsNeko-Client/dist
```

### 4. 前端部署要点

- **确保 `VITE_API_BASE_URL` 与实际部署方式一致**
- **确保前端请求地址可访问后端接口**
- **确保后端 `app.cors.allowed-origin-patterns` 已包含前端访问域名**
- **如通过 Nginx 部署，建议将前端静态资源与 `/api` 反向代理统一到同一域名下**
- **如前后端使用不同域名，后端必须正确配置 CORS 白名单**

典型流程：

- **步骤 1**：构建前端静态文件
- **步骤 2**：将 `dist` 部署到 Nginx、静态服务器或 CDN
- **步骤 3**：根据部署方式配置 `VITE_API_BASE_URL`
- **步骤 4**：如使用同域名部署，将 `/api` 代理到后端 Spring Boot 服务
- **步骤 5**：将前端域名加入后端 CORS 白名单

## 推荐部署顺序

- **步骤 1**：准备 MySQL、Redis、Java 17 环境
- **步骤 2**：修改后端 `application.properties`
- **步骤 3**：确认 `jwt.secret`、数据库、Redis、CORS 配置正确
- **步骤 4**：启动后端，观察依赖检查与初始化日志
- **步骤 5**：安装前端依赖并本地联调
- **步骤 6**：构建前端并部署到静态服务
- **步骤 7**：配置反向代理或域名访问入口

## 生产环境注意事项

- **务必修改默认 `jwt.secret`**
- **数据库账号不要使用高权限默认账户**
- **Redis 建议配置认证、绑定内网地址或防火墙规则**
- **CORS 仅放行可信前端域名**
- **不要将开发环境配置直接用于生产环境**
- **建议为后端增加 HTTPS、日志归档、数据库备份与监控**

