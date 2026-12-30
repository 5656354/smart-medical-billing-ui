import { build } from 'vite'
import { readFile, writeFile } from 'node:fs/promises'

// 演示包只生成一份 HTML。内嵌所有资源，双击打开时无需本地服务。
const { output } = await build({
  base: '/',
  logLevel: 'warn',
  build: {
    write: false,
    modulePreload: false,
    cssCodeSplit: false,
    rollupOptions: { output: { inlineDynamicImports: true } },
  },
})
const js = output.find((item) => item.type === 'chunk' && item.isEntry).code
const css = output.find((item) => item.fileName.endsWith('.css')).source
const template = await readFile('index.html', 'utf8')
let html = template.replace(
  '<script type="module" src="/src/main.js"></script>',
  () =>
    '<style>' +
    css +
    '</style><script type="module">' +
    js.replaceAll('</script', '<\\/script') +
    '</script>',
)
for (const asset of ['hospital.png', 'avatar.svg', 'logo.svg']) {
  const base64 = (await readFile('public/' + asset)).toString('base64')
  const data = 'data:image/' + (asset.endsWith('.png') ? 'png' : 'svg+xml') + ';base64,' + base64
  html = html.replaceAll('./' + asset, data).replaceAll('/' + asset, data)
}
if (!html.includes('data:image/png;base64,')) throw Error('医院插图没有正确内嵌')
await writeFile('离线演示.html', html)
console.log('已生成 离线演示.html')
