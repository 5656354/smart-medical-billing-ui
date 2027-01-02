# 云康医疗 · 智慧医疗收费平台联调版

本次开发沿用 [AAKeer/smart-medical-billing](https://github.com/AAKeer/smart-medical-billing/commit/828d613cdef9428090b2b4ca2e22d79d2bb95e6d) 的 Spring Boot、MyBatis-Plus、MySQL 和 Redis 结构。Vue 端继承 [5656354/smart-medical-billing-ui](https://github.com/5656354/smart-medical-billing-ui) 的工作台和登录流程。两端请配套使用。上游原版缺少本版新增表与接口。

## 先选运行方式

- 快速看页面时，使用 Chrome 或 Edge 双击前端的 `离线演示.html`。此文件用虚构数据演示原有五个身份，刷新后重置。
- 验收六角色、真实数据库读写、对账、预收、审计、报表与接口补偿时，请按下文启动联调版。使用虚构档案，避免录入真实身份或诊疗资料。
- 源码包内的 `backend` 是后端目录，`frontend` 是前端目录。若直接使用 Git 仓库，请把它们分别换成各自的项目根目录。

## 1　准备数据库

依赖 JDK 17、Maven 3.9、MySQL 8.0.16 或以上、Redis 7、Node.js 22.12 或以上及 npm。推荐空白的本地开发实例。SQL 文件位于后端 `src/main/resources/db/`。在后端根目录打开终端，以 UTF-8 模式登录 MySQL。下面两种步骤互斥。

**首次建库**　先确认实例内没有同名业务库。使用 MySQL 客户端依次执行下面两条命令。脚本会选择默认库 `smart_medical_billing`，建立数据表、视图并插入六种角色、基础科室、示例项目和开发管理员。

```sql
SOURCE src/main/resources/db/schema.sql
SOURCE src/main/resources/db/init.sql
```

**从队友的 828d613 升级**　先停写、备份并在副本上验证恢复。可使用 `mysqldump --single-transaction --result-file=before-v2.sql -u 用户名 -p 库名`，备份需限制访问并排除在仓库外。选中待升级的副本并核对名称，确认没有 `tender` 等新表后，仅执行一次增量脚本。若修改过表结构或约束名，先核对 DDL。此脚本包含 MySQL 隐式提交的 ALTER，执行中断后先查明进度，回退时把备份恢复到独立库再切换连接。不要在旧库运行建库和种子脚本。

```sql
SELECT DATABASE();
SOURCE src/main/resources/db/upgrade-v2.sql
SELECT role_code FROM sys_role WHERE role_code='FINANCE';
```

## 2　启动后端

先启动 MySQL 和 Redis。在后端根目录的 PowerShell 中设置当前会话环境变量，按本机端口及账号替换。MySQL 和 Redis 都应只向开发环境开放。以下示例用本机随机密钥启动一个独立开发服务，重新生成后旧会话需要重新登录。

```powershell
$env:SERVER_ADDRESS = '127.0.0.1'
$env:SERVER_PORT = '8080'
$env:DB_HOST = '127.0.0.1'
$env:DB_PORT = '3306'
$env:DB_NAME = 'smart_medical_billing'
$env:DB_USERNAME = Read-Host 'MySQL 用户名'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('',(Read-Host 'MySQL 密码' -AsSecureString)).Password
$env:REDIS_HOST = '127.0.0.1'
$env:REDIS_PORT = '6379'
$env:JWT_SECRET = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
mvn.cmd spring-boot:run
```

Redis 设置了口令时，通过环境变量 `SPRING_DATA_REDIS_PASSWORD` 提供。打开 [公告接口](http://127.0.0.1:8080/api/v1/notices) 检查业务码是否为 0。端口冲突时调整 SERVER_PORT 并同步前端代理地址。

## 3　启动 Vue

另开一个 PowerShell，进入前端根目录运行。macOS 和 Linux 请使用对应 shell 的环境变量设置方式以及 `npm` 和 `mvn`。

```powershell
$env:API_TARGET = 'http://127.0.0.1:8080'
$env:VITE_DEMO = 'false'
npm.cmd ci
npm.cmd run dev -- --host 127.0.0.1
```

打开 [登录页](http://127.0.0.1:5173/)，若端口被占用以终端输出为准。新建开发库的账号为 `admin`，初始密码为 `admin123`。首次登录后修改密码。旧库沿用已有账号。正式构建用 `npm.cmd run build`，静态服务器需将同域 `/api/` 转发到后端。前端配置只放地址和开关，私钥和口令均保留在后端环境中。

## 4　按角色联调

1. 管理员在「员工管理」新增收费员、医生、药师和财务人员，为医生建立当天排班。新建检查、检验、治疗和材料项目时确认金额、执行科室和医保比例。可在「用户与权限」限制敏感操作。
2. 药师在「药品目录」建药、入库，检查剂型、厂家、售价和效期。患者自行注册，或由收费员建档并绑定账号。收费员开卡并充值。
3. 患者预约后查看队号并打印挂号凭证。收费员搜索患者或使用「凭证查档」。可先用现金登记一笔预收再由患者支付尾款。医疗卡只在尾款结清时扣款，患者自助入口不含现金。过期或取消单据的未结预收请在「预收款明细」核实并退回后登记核销。
4. 经手医生接诊、保存病历、开检查和处方。患者付费后医生录入结果，或在「导入报告」确认外部报告号及内容。药师按已付处方审方发药。电子病历支持门诊、住院两种记录，均关联就诊挂号，未扩展床位和出入院管理。
5. 需要冲正时由收费员选择符合退费条件的原单并填写原因。挂号费需先退号，已执行检查和已发药处方受原状态约束。混合支付的医疗卡部分只退回实际扣款。外部渠道没有真实扣款或退款。
6. 收费员完成当天业务后进行交班缴款。财务在「财务对账」核对医保、导入差异、确认已结束月份的月结。管理员或财务在「运营报表」查看趋势、渠道、药耗和科室排名。打印预览中可用浏览器另存为 PDF。

## 5　接口与验收

后端 `docs/模块进度文档_联调扩展.md` 列出 14 项对应入口、接口约定、回归结果和外部条件。后端只实现本地医保试算、支付记账和接口联调，未配置真实支付商户、医保平台、院内系统或短信供应商。各类预测、风险提示只供课程演示和人工复核。
