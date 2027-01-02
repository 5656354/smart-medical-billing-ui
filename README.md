# 云康医疗 · 智慧医疗收费平台

[下载完整项目 ZIP](https://github.com/5656354/smart-medical-billing-ui/archive/refs/heads/main.zip) · [前端](frontend/) · [后端](backend/) · [功能对照与测试报告](backend/docs/模块进度文档_联调扩展.md) · [验收截图](验收截图/)

本仓库已更新为完整前后端联调版。Vue 3 + Vite 前端位于 `frontend/`，Spring Boot 3 + MySQL + Redis 后端位于 `backend/`。请解压到新目录，前端命令在 `frontend` 内运行。直接打开 `先看这里.html` 可离线查看说明和验收截图。

## 演示账号与密码

以下是**公开的教学示例**，只在本机独立演示数据库使用。请勿将演示服务暴露到公网、复用这些密码或录入真实患者信息。演示数据库通过下方脚本生成，不包含任何人的本机数据库备份。

| 角色 | 登录账号 | 演示密码 | 可体验的主要功能 |
| --- | --- | --- | --- |
| 管理员 | `admin` | `admin123` | 排班、员工、项目、权限、公告、报表和日志 |
| 医生 | `qaDOCTOR` | `qa-local-476test` | 接诊、病历、处方、开检查和报告录入 |
| 收费员 | `qaCASHIER` | `qa-local-476test` | 建档、办卡、挂号、预收、混合支付、冲正和交班 |
| 药师 | `qaPHARMACIST` | `qa-local-476test` | 审方、发药、库存和效期预警 |
| 财务人员 | `qaFINANCE` | `qa-local-476test` | 交接、月结、对账、医保明细和差异处理 |
| 患者 | `qaPATIENT` | `qa-local-476test` | 预约、缴费、就诊记录、支付建议和医疗卡 |

**只看前端**可以双击 `frontend/离线演示.html`，无需安装依赖。该文件使用内存数据演示五个角色。六角色登录和数据库功能需要启动下面的联调版。

## 启动六角色联调版

先安装 JDK 17、Maven 3.9、Node.js 22.12+、MySQL 8.0.16+ 和 Redis 7。在本机启动 MySQL 和 Redis，确保 `mysql`、`mvn`、`npm` 可在终端运行。以下命令适用于 Windows PowerShell。

### 1. 在仓库根目录配置后端

使用独立的本机开发环境。首次初始化需要有创建数据库权限的本地 MySQL 账号。MySQL 和 Redis 的端口按本机配置调整，Redis 请使用独立的空闲分库。

```powershell
$env:DB_HOST = '127.0.0.1'
$env:DB_PORT = '3306'
$env:DB_NAME = 'smbp_local_demo'
$env:DB_USERNAME = Read-Host '本机 MySQL 用户名'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('',(Read-Host '本机 MySQL 密码' -AsSecureString)).Password
$env:REDIS_HOST = '127.0.0.1'
$env:REDIS_PORT = '6379'
$env:SPRING_DATA_REDIS_DATABASE = '7'
$env:SERVER_ADDRESS = '127.0.0.1'
$env:SERVER_PORT = '8080'
$env:JWT_SECRET = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
```

### 2. 仅首次运行时创建演示库

```powershell
node demo/create-db.mjs
```

脚本只连接 127.0.0.1，只创建 `smbp_local_demo`。数据库已存在时会停止，不覆盖数据。成功后将列出六个账号，同时创建虚构的员工、患者、200 元模拟医疗卡、三天排班、药品和材料。排班过期后由管理员新增。**不必另外导入 SQL**。已有业务库升级请另读[后端部署说明](backend/README.md)，请勿将演示账号导入业务库。

### 3. 在同一窗口启动后端

```powershell
Set-Location backend
mvn.cmd spring-boot:run
```

[检查本机公告接口](http://127.0.0.1:8080/api/v1/notices)，返回业务码 0 即可。重新打开终端时需重新设置第 1 步的环境变量。

### 4. 另开终端，在仓库根目录启动前端

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd run dev -- --host 127.0.0.1
```

打开 [http://127.0.0.1:5173](http://127.0.0.1:5173)，使用上表账号登录。建议依次体验患者预约、收费员结算、医生接诊、患者缴费、药师发药和财务核对。需要同时登录时可用不同浏览器或独立标签页。

![云康医疗工作台](frontend/preview/工作台.png)

## 版本与验证

- 后端基于 [AAKeer/smart-medical-billing 的 828d613](https://github.com/AAKeer/smart-medical-billing/commit/828d613cdef9428090b2b4ca2e22d79d2bb95e6d) 扩展，保留[原项目 MIT 许可](backend/LICENSE)。需要合入原后端仓库时可使用[增量补丁](backend-828d613-to-4bda9ee.patch)。直接使用本仓库的完整代码无需应用补丁。
- 已验证 250 项后端测试、9 项前端测试以及六角色的 48 个菜单入口。[联调记录](backend/docs/模块进度文档_联调扩展.md)列出了测试范围和复跑方法。
- 外部支付、医保、院内系统及短信使用本地试算、记账或联调接口。没有真实扣款、结算或短信发送。预测与风险提示用于课程演示，需人工复核。
