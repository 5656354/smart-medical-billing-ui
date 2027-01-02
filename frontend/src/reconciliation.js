export function parseStatement(text) {
  if (new TextEncoder().encode(text).length > 100000) throw Error('文件不能超过 100 KB')
  const seen = new Set()
  const entries = []
  for (const [i, line] of text.split(/\r\n|\r|\n/).entries()) {
    if (!line.trim()) continue
    const cells = line
      .trim()
      .split(/[,，\t]/)
      .map((s) => s.trim())
    if (
      cells.length !== 2 ||
      !/^[-A-Za-z0-9_]{1,64}$/.test(cells[0]) ||
      !/^-?\d{1,11}(\.\d{1,2})?$/.test(cells[1])
    )
      throw Error('第 ' + (i + 1) + ' 行格式有误，请按 单号,金额 填写')
    const key = cells[0].toUpperCase()
    if (seen.has(key)) throw Error('第 ' + (i + 1) + ' 行单号重复')
    seen.add(key)
    entries.push({ refNo: cells[0], amount: Number(cells[1]) })
  }
  if (!entries.length || entries.length > 500) throw Error('每次可比对 1 至 500 行')
  return entries
}
