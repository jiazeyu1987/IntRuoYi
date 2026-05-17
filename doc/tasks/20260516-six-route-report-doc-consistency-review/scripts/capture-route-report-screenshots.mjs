import fs from 'node:fs/promises'
import path from 'node:path'
import { chromium } from 'playwright'

const routeKey = process.argv[2]
if (!routeKey) {
  throw new Error('missing_route_key')
}

const frontendBase = 'http://127.0.0.1:8081'
const username = 'admin'
const password = 'admin123'
const tenant = '芋道源码'
const taskDir = 'D:\\ProjectPackage\\Int\\IntRuoyi\\ruoyi-vue-pro\\doc\\tasks\\20260516-six-route-report-doc-consistency-review'
const indexPath = path.join(taskDir, 'artifacts', 'route-report-index.json')
const routeIndex = JSON.parse(await fs.readFile(indexPath, 'utf8'))
const reports = routeIndex[routeKey]
if (!Array.isArray(reports) || reports.length === 0) {
  throw new Error(`missing_reports_for_route_${routeKey}`)
}

const outputDir = path.join(taskDir, 'artifacts', 'report-screenshots', routeKey)
await fs.mkdir(outputDir, { recursive: true })

const browser = await chromium.launch({ headless: true })
const context = await browser.newContext({ viewport: { width: 1600, height: 2200 } })
const page = await context.newPage()

const waitQuiet = async (timeout = 15000) => {
  await page.waitForLoadState('networkidle', { timeout }).catch(() => null)
  await page.waitForTimeout(1000)
}

const loginIfNeeded = async () => {
  if (!page.url().includes('/login')) {
    return
  }
  await page.locator('.login-form').first().waitFor({ state: 'visible', timeout: 30000 })
  const inputs = page.locator('.login-form input')
  await inputs.nth(0).fill(tenant)
  await inputs.nth(1).fill(username)
  await inputs.nth(2).fill(password)
  await Promise.all([
    page.waitForURL((url) => !url.toString().includes('/login'), { timeout: 30000 }).catch(() => null),
    page.getByRole('button', { name: /^登录$/ }).click()
  ])
  await waitQuiet(30000)
}

try {
  await page.goto(`${frontendBase}/report/jimu-report`, { waitUntil: 'domcontentloaded', timeout: 30000 })
  await loginIfNeeded()

  for (const report of reports) {
    const reportId = String(report.reportId)
    const fileName = `${String(report.sourceTableIndex).padStart(2, '0')}.png`
    const target = `${frontendBase}/mes/pro/batchrecordtemplate?mode=designer&reportId=${encodeURIComponent(reportId)}`
    await page.goto(target, { waitUntil: 'domcontentloaded', timeout: 30000 })
    await waitQuiet(30000)
    const frame = page.locator('iframe').first()
    await frame.waitFor({ state: 'visible', timeout: 30000 })
    await frame.screenshot({ path: path.join(outputDir, fileName) })
  }
  console.log(outputDir)
} finally {
  await context.close()
  await browser.close()
}
