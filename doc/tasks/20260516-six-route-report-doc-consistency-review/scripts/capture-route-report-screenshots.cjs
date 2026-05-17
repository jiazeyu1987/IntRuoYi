const fs = require('node:fs/promises')
const path = require('node:path')
const { chromium } = require('playwright')
const { computeCanvasCropBounds } = require('./report-screenshot-bounds.cjs')

const routeKey = process.argv[2]
if (!routeKey) {
  throw new Error('missing_route_key')
}

const backendBase = 'http://127.0.0.1:48081/admin-api'
const jmreportBase = 'http://127.0.0.1:48081'
const username = 'admin'
const password = 'admin123'
const tenant = '芋道源码'
const tenantId = '1'
const taskDir = 'D:\\ProjectPackage\\Int\\IntRuoyi\\ruoyi-vue-pro\\doc\\tasks\\20260516-six-route-report-doc-consistency-review'
const indexPath = path.join(taskDir, 'artifacts', 'route-report-index.json')

async function main() {
  const routeIndex = JSON.parse(await fs.readFile(indexPath, 'utf8'))
  const reports = routeIndex[routeKey]
  if (!Array.isArray(reports) || reports.length === 0) {
    throw new Error(`missing_reports_for_route_${routeKey}`)
  }

  const outputDir = path.join(taskDir, 'artifacts', 'report-screenshots', routeKey)
  await fs.mkdir(outputDir, { recursive: true })

  const loginResp = await fetch(`${backendBase}/system/auth/login`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'tenant-id': tenantId
    },
    body: JSON.stringify({
      tenantName: tenant,
      username,
      password,
      captchaVerification: ''
    })
  })
  const loginPayload = await loginResp.json()
  if (!loginResp.ok || !loginPayload?.data?.accessToken || !loginPayload?.data?.refreshToken) {
    throw new Error(`login_failed:${JSON.stringify(loginPayload)}`)
  }
  const accessToken = String(loginPayload.data.accessToken)
  const refreshToken = String(loginPayload.data.refreshToken)

  const browser = await chromium.launch({ headless: true })
  const context = await browser.newContext({ viewport: { width: 1600, height: 2200 } })
  const page = await context.newPage()

  const waitQuiet = async (timeout = 15000) => {
    await page.waitForLoadState('networkidle', { timeout }).catch(() => null)
    await page.waitForTimeout(1000)
  }

  const resolveCanvasClip = async () => {
    const metrics = await page.evaluate(() => {
      const canvas = document.querySelector('canvas.jm-sheet-table')
      if (!canvas) {
        throw new Error('missing_jm_sheet_canvas')
      }
      const rect = canvas.getBoundingClientRect()
      const context = canvas.getContext('2d')
      const { width, height } = canvas
      const imageData = context.getImageData(0, 0, width, height).data
      const columnCounts = new Array(width).fill(0)
      const rowCounts = new Array(height).fill(0)
      for (let y = 0; y < height; y += 1) {
        for (let x = 0; x < width; x += 1) {
          const offset = (y * width + x) * 4
          const r = imageData[offset]
          const g = imageData[offset + 1]
          const b = imageData[offset + 2]
          const alpha = imageData[offset + 3]
          if (alpha > 0 && r < 210 && g < 210 && b < 210) {
            columnCounts[x] += 1
            rowCounts[y] += 1
          }
        }
      }
      return {
        rect,
        width,
        height,
        columnCounts,
        rowCounts
      }
    })
    const bounds = computeCanvasCropBounds(metrics)
    const scaleX = metrics.rect.width / metrics.width
    const scaleY = metrics.rect.height / metrics.height
    return {
      x: metrics.rect.x + bounds.left * scaleX,
      y: metrics.rect.y + bounds.top * scaleY,
      width: (bounds.right - bounds.left + 1) * scaleX,
      height: (bounds.bottom - bounds.top + 1) * scaleY
    }
  }

  try {
    for (const report of reports) {
      const reportId = String(report.reportId)
      const fileName = `${String(report.sourceTableIndex).padStart(2, '0')}.png`
      const target = `${jmreportBase}/jmreport/view/${encodeURIComponent(reportId)}?tenantId=${encodeURIComponent(tenantId)}&token=${encodeURIComponent(refreshToken)}`
      await page.goto(target, { waitUntil: 'domcontentloaded', timeout: 30000 })
      await waitQuiet(30000)
      const clip = await resolveCanvasClip()
      await page.screenshot({ path: path.join(outputDir, fileName), clip })
    }
    console.log(outputDir)
  } finally {
    await context.close()
    await browser.close()
  }
}

main().catch((error) => {
  console.error(error)
  process.exit(1)
})
