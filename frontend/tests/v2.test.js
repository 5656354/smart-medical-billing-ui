import test from 'node:test'
import assert from 'node:assert/strict'
import { parseStatement } from '../src/reconciliation.js'

test('对账兼容表格粘贴、UTF-8 BOM、中文逗号与负退费', () => {
  assert.deepEqual(parseStatement('\ufeffP1,18.50\r\n\nREF_7\t-12.90\nP3，0'), [
    { refNo: 'P1', amount: 18.5 },
    { refNo: 'REF_7', amount: -12.9 },
    { refNo: 'P3', amount: 0 },
  ])
})
test('拒绝重复单号、额外列、超精度和公式', () => {
  for (const entry of ['p,1\nP,1', 'p,1,3', 'p,1.234', '=1,2', 'p,1e3', 'p,NaN', ' '])
    assert.throws(() => parseStatement(entry))
})
test('对账文件包含行数和大小限制', () => {
  const rows = Array.from({ length: 500 }, (_, i) => 'P' + i + ',0').join('\n')
  assert.equal(parseStatement(rows).length, 500)
  assert.throws(() => parseStatement(rows + '\nP500,0'))
  assert.throws(() => parseStatement(' '.repeat(100001) + 'A,1'))
})
