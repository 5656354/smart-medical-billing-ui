// 从已发布的建表与字典脚本生成独立的本地教学数据，不连接医院或线上服务。
import { readFileSync } from 'node:fs'
import { spawnSync } from 'node:child_process'

const { DB_USERNAME, DB_PASSWORD, DB_PORT = '3306' } = process.env
const db = 'smbp_local_demo'
if (!DB_USERNAME || !DB_PASSWORD || !/^\d{1,5}$/.test(DB_PORT)) {
  console.error('请先按 README 设置 DB_USERNAME、DB_PASSWORD 以及本地 DB_PORT。')
  process.exit(1)
}
const load = path => readFileSync(new URL(path, import.meta.url), 'utf8')
const schema = load('../backend/src/main/resources/db/schema.sql')
const init = load('../backend/src/main/resources/db/init.sql')
const dbLine = 'CREATE DATABASE IF NOT EXISTS smart_medical_billing'
if (!schema.includes(dbLine) || !init.includes('USE smart_medical_billing;')) {
  throw new Error('数据库脚本与当前版本不匹配，已停止。')
}
const sql = [
  // MySQL 以批处理模式运行。第一句若遇到同名库会立即出错退出，不清空或复用旧库。
  schema.replace(dbLine, 'CREATE DATABASE ' + db).replaceAll('smart_medical_billing', db),
  'START TRANSACTION;',
  init.replaceAll('smart_medical_billing', db),
  load('./fixtures.sql'),
  'COMMIT;',
  'SELECT username, role_code FROM sys_user JOIN sys_role USING(role_id) ORDER BY user_id;',
].join('\n')
const result = spawnSync('mysql', [
  '--no-defaults', '--batch', '--protocol=TCP', '--host=127.0.0.1',
  '--port=' + DB_PORT, '--user=' + DB_USERNAME, '--default-character-set=utf8mb4',
], {
  input: sql, encoding: 'utf8', stdio: ['pipe','inherit','inherit'],
  env: { ...process.env, MYSQL_PWD: DB_PASSWORD },
})
if (result.error) console.error('请确认 MySQL 客户端已加入 PATH。', result.error.message)
if (result.status !== 0) {
  console.error('初始化停止。如果 smbp_local_demo 已存在，请核对现有数据，不要重复初始化。')
  process.exit(1)
}
console.log('六个本机演示账号已就绪。请设置 DB_NAME=smbp_local_demo 后启动后端。')
