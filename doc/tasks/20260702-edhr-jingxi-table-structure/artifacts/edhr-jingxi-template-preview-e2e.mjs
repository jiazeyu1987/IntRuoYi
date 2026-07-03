import fs from 'node:fs'
import path from 'node:path'
import { createRequire } from 'node:module'

const require = createRequire(path.join(process.cwd(), 'package.json'))
const { chromium } = require('playwright')

const cfg = {
  baseUrl: process.env.EDHR_E2E_BASE_URL || 'http://127.0.0.1:8143',
  backendUrl: process.env.EDHR_E2E_BACKEND_URL || 'http://127.0.0.1:48143',
  tenant: process.env.EDHR_E2E_TENANT || '测试租户',
  username: process.env.EDHR_E2E_USERNAME || 'aoteman',
  password: process.env.EDHR_E2E_PASSWORD || '111111',
  batchRecordName: process.env.EDHR_E2E_BATCH_RECORD_NAME || 'EDHR-TABLE-VERIFY-20260630-1',
  uploadBatchRecordName: process.env.EDHR_E2E_UPLOAD_BATCH_RECORD_NAME,
  sourceDoc: process.env.EDHR_E2E_SOURCE_DOC,
  reportName: process.env.EDHR_E2E_REPORT_NAME || '精洗工序生产记录',
  screenshotPath: process.env.EDHR_E2E_SCREENSHOT_PATH,
  reportPath: process.env.EDHR_E2E_REPORT_PATH
}
const evidence = { startedAt: new Date().toISOString(), cfg: { ...cfg, password: '***' }, steps: [], requests: [] }
const step = (status, label, detail = {}) => evidence.steps.push({ status, label, detail, at: new Date().toISOString() })
const save = () => {
  evidence.finishedAt = new Date().toISOString()
  if (cfg.reportPath) {
    fs.mkdirSync(path.dirname(cfg.reportPath), { recursive: true })
    fs.writeFileSync(cfg.reportPath, JSON.stringify(evidence, null, 2), 'utf8')
  }
}
const die = (message, detail = {}) => {
  evidence.result = { status: 'FAIL', message, detail }
  save()
  throw new Error(`${message}: ${JSON.stringify(detail)}`)
}
const escapeRegExp = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')

async function login(page) {
  await page.goto(`${cfg.baseUrl}/login?redirect=${encodeURIComponent('/mes/pro/batch-record-template')}`, { waitUntil: 'domcontentloaded' })
  const form = page.locator('form.login-form:visible').first()
  await form.waitFor({ timeout: 30000 })
  const tenantInput = form.locator('input.el-select__input:visible').first()
  if (await tenantInput.count()) {
    await tenantInput.fill(cfg.tenant)
    await page.keyboard.press('Enter')
  }
  await form.locator('input[placeholder="请输入用户名"]').first().fill(cfg.username)
  await form.locator('input[type="password"]').first().fill(cfg.password)
  const respPromise = page.waitForResponse((r) => r.url().includes('/system/auth/login') && r.request().method() === 'POST', { timeout: 60000 })
  await Promise.all([respPromise, form.getByRole('button', { name: /登录/ }).click()])
  const resp = await respPromise
  const body = await resp.json().catch(() => ({}))
  if (!resp.ok() || ![0, 200].includes(body.code)) die('login_failed', { status: resp.status(), body })
  await page.waitForFunction(() => !location.pathname.includes('/login'), null, { timeout: 60000 })
  step('PASS', 'login', { url: page.url() })
}

async function uploadSourceDoc(page) {
  if (!cfg.sourceDoc || !cfg.uploadBatchRecordName) return
  if (!fs.existsSync(cfg.sourceDoc)) die('source_doc_missing', { sourceDoc: cfg.sourceDoc })
  await page.goto(`${cfg.baseUrl}/mes/pro/batch-record-template`, { waitUntil: 'domcontentloaded' })
  await page.waitForLoadState('networkidle', { timeout: 60000 }).catch(() => undefined)
  await page.getByText('模板与配置').first().waitFor({ timeout: 30000 })
  const [fileChooser] = await Promise.all([
    page.waitForEvent('filechooser', { timeout: 30000 }),
    page.getByRole('button', { name: /导入 Word|文件导入/ }).first().click()
  ])
  await fileChooser.setFiles(cfg.sourceDoc)
  const dialog = page.locator('.el-message-box:visible').first()
  await dialog.waitFor({ timeout: 30000 })
  const promptInput = dialog.locator('input').first()
  await promptInput.fill('')
  await promptInput.fill(cfg.uploadBatchRecordName)
  const importResponsePromise = page.waitForResponse(
    (response) => response.url().includes('/mes/pro/batch-record-report/recognize-uploaded') && response.request().method() === 'POST',
    { timeout: 10 * 60 * 1000 }
  )
  await Promise.all([
    importResponsePromise,
    dialog.getByRole('button', { name: /确定/ }).click()
  ])
  const importResponse = await importResponsePromise
  const payload = await importResponse.json().catch(() => ({}))
  if (!importResponse.ok() || ![0, 200].includes(payload.code)) {
    die('word_import_failed', { status: importResponse.status(), payload })
  }
  cfg.batchRecordName = cfg.uploadBatchRecordName
  await page.waitForLoadState('networkidle', { timeout: 60000 }).catch(() => undefined)
  step('PASS', 'upload-source-doc', { sourceDoc: cfg.sourceDoc, batchRecordName: cfg.batchRecordName, payload })
}

async function selectPreview(page) {
  await page.goto(`${cfg.baseUrl}/mes/pro/batch-record-template`, { waitUntil: 'domcontentloaded' })
  await page.waitForLoadState('networkidle', { timeout: 60000 }).catch(() => undefined)
  await page.getByText('模板与配置').first().waitFor({ timeout: 30000 })
  const recordButton = page.getByRole('button', { name: new RegExp(escapeRegExp(cfg.batchRecordName)) }).first()
  await recordButton.waitFor({ timeout: 30000 })
  await recordButton.click()
  step('PASS', 'select-batch-record', { batchRecordName: cfg.batchRecordName })
  const reportButton = page.getByRole('button', { name: new RegExp(escapeRegExp(cfg.reportName)) }).first()
  await reportButton.waitFor({ timeout: 30000 })
  await reportButton.click()
  await page.locator('.batch-record-template-preview__frame .edhr-template-sheet').first().waitFor({ timeout: 60000 })
  await page.waitForTimeout(1000)
  step('PASS', 'select-report', { reportName: cfg.reportName })
}

async function extract(page) {
  return page.evaluate(() => {
    const table = document.querySelector('.batch-record-template-preview__frame .edhr-template-sheet')
    if (!table) return { missing: true }
    const tableRect = table.getBoundingClientRect()
    const cols = Array.from(table.querySelectorAll('col')).map((col, index) => ({ index, width: col.style.width || getComputedStyle(col).width }))
    const rows = Array.from(table.querySelectorAll('tbody tr')).map((row, rowIndex) => {
      const rowRect = row.getBoundingClientRect()
      const cells = Array.from(row.querySelectorAll('td')).map((cell, cellIndex) => {
        const rect = cell.getBoundingClientRect()
        return {
          rowIndex, cellIndex,
          text: (cell.innerText || '').replace(/\s+/g, ' ').trim(),
          rowSpan: cell.rowSpan, colSpan: cell.colSpan,
          left: +(rect.left - tableRect.left).toFixed(2),
          right: +(rect.right - tableRect.left).toFixed(2),
          width: +rect.width.toFixed(2),
          height: +rect.height.toFixed(2),
          isBlank: !(cell.innerText || '').trim()
        }
      })
      return { rowIndex, height: +rowRect.height.toFixed(2), cellCount: cells.length, cells }
    })
    const allCells = rows.flatMap((r) => r.cells)
    const rightEdgeCells = allCells.filter((c) => c.right > tableRect.width - 12)
    const suspiciousRightBlankCells = rightEdgeCells.filter((c) => c.isBlank && c.width <= 18)
    const visibleText = table.innerText || ''
    return {
      missing: false,
      table: { width: +tableRect.width.toFixed(2), height: +tableRect.height.toFixed(2), rowCount: rows.length, colCount: cols.length, cols, rowCellCounts: rows.map((r) => r.cellCount) },
      contains: { reportTitle: visibleText.includes('精洗工序生产记录'), equipment: visibleText.includes('超声波清洗机') || visibleText.includes('B09353') },
      rightEdgeCells,
      suspiciousRightBlankCells,
      sampleRows: rows.slice(0, 20)
    }
  })
}

async function main() {
  const launchOptions = { headless: true }
  if (process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH) launchOptions.executablePath = process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH
  const browser = await chromium.launch(launchOptions)
  const context = await browser.newContext({ viewport: { width: 1600, height: 1100 }, deviceScaleFactor: 1 })
  const page = await context.newPage()
  page.on('request', (req) => { if (req.url().includes('/admin-api/')) evidence.requests.push({ url: req.url(), method: req.method() }) })
  try {
    await login(page)
    await uploadSourceDoc(page)
    await selectPreview(page)
    const preview = await extract(page)
    if (preview.missing) die('preview_table_missing')
    if (!preview.contains.reportTitle) die('report_title_missing', preview.contains)
    if (!preview.contains.equipment) die('jingxi_content_missing', preview.contains)
    if (preview.suspiciousRightBlankCells.length) die('right_side_phantom_blank_cells_detected', { table: preview.table, suspiciousRightBlankCells: preview.suspiciousRightBlankCells.slice(0, 20) })
    const badRequests = evidence.requests.filter((r) => !r.url.startsWith(`${cfg.backendUrl}/admin-api/`))
    if (badRequests.length) die('admin_api_not_routed_to_worktree_backend', { badRequests: badRequests.slice(0, 20) })
    if (cfg.screenshotPath) {
      fs.mkdirSync(path.dirname(cfg.screenshotPath), { recursive: true })
      await page.locator('.batch-record-template-preview__frame').first().screenshot({ path: cfg.screenshotPath })
    }
    evidence.result = { status: 'PASS', preview }
    step('PASS', 'preview-structure', preview.table)
    save()
  } finally {
    await browser.close()
  }
}
main().catch((error) => { if (!evidence.result) { evidence.result = { status: 'FAIL', message: error.message }; save() }; console.error(error); process.exit(1) })
