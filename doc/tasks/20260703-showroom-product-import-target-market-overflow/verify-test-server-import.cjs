const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const { chromium } = require('D:/ProjectPackage/Int/IntRuoyi/yudao-ui-admin-vue3/node_modules/playwright')

const config = {
  baseUrl: 'http://172.30.30.58:8081',
  tenant: '\u828b\u9053\u6e90\u7801',
  username: 'admin',
  password: 'admin123',
  packagePath:
    'D:/ProjectPackage/Int/IntRuoyi/output/playwright/showroom-product-package-click-e2e/showroom-product-resource-package.zip',
  executablePath: 'C:/Program Files/Google/Chrome/Application/chrome.exe',
  outDir: 'D:/ProjectPackage/Int/IntRuoyi/ruoyi-vue-pro/doc/tasks/20260703-showroom-product-import-target-market-overflow/artifacts'
}

async function settle(page) {
  await page.waitForLoadState('networkidle', { timeout: 30000 }).catch(() => {})
  await page.waitForTimeout(1000)
}

async function fillVisible(locator, value, label) {
  const count = await locator.count()
  for (let index = 0; index < count; index += 1) {
    const item = locator.nth(index)
    if (await item.isVisible()) {
      await item.fill(value)
      return
    }
  }
  throw new Error(`No visible input found for ${label}`)
}

async function login(page) {
  await page.goto(`${config.baseUrl}/login?redirect=/showroom/product`, {
    waitUntil: 'domcontentloaded',
    timeout: 60000
  })
  if (!page.url().includes('/login')) {
    return
  }
  const form = page.locator('form.login-form:visible').first()
  await form.waitFor({ state: 'visible', timeout: 60000 })
  const tenantInput = form.locator('.el-select input[role="combobox"], input.el-select__input').first()
  if (await tenantInput.count()) {
    await tenantInput.fill(config.tenant)
    await tenantInput.press('Enter')
  } else {
    await form.locator('input.el-input__inner').nth(0).fill(config.tenant)
  }
  await form.locator('input.el-input__inner:not([role="combobox"])').first().fill(config.username)
  await form.locator('input[type="password"]').first().fill(config.password)
  const loginResponsePromise = page.waitForResponse(
    (response) => response.url().includes('/system/auth/login') && response.request().method() === 'POST',
    { timeout: 60000 }
  )
  await form.getByRole('button', { name: /登录/ }).click()
  const loginResponse = await loginResponsePromise.catch(async (error) => {
    const bodyText = await page.locator('body').innerText({ timeout: 5000 }).catch(() => '')
    const inputs = await page.evaluate(() =>
      Array.from(document.querySelectorAll('input')).map((input) => ({
        type: input.getAttribute('type'),
        role: input.getAttribute('role'),
        placeholder: input.getAttribute('placeholder'),
        value: input.value,
        visible: Boolean(input.offsetParent)
      }))
    )
    throw new Error(`login response timeout: ${error.message}; inputs=${JSON.stringify(inputs)}; body=${bodyText.slice(0, 1000)}`)
  })
  const loginPayload = await loginResponse.json()
  assert.ok(
    loginResponse.ok() && [0, 200].includes(loginPayload.code),
    `login failed: HTTP ${loginResponse.status()} ${JSON.stringify(loginPayload)}`
  )
  await page.waitForURL((url) => !url.pathname.includes('/login'), { timeout: 60000 })
}

async function main() {
  fs.mkdirSync(config.outDir, { recursive: true })
  assert.ok(fs.existsSync(config.packagePath), `package is missing: ${config.packagePath}`)
  const browser = await chromium.launch({
    headless: true,
    executablePath: config.executablePath,
    args: ['--disable-dev-shm-usage']
  })
  const context = await browser.newContext({
    viewport: { width: 1440, height: 960 },
    locale: 'zh-CN'
  })
  const page = await context.newPage()
  page.setDefaultTimeout(120000)
  const pageErrors = []
  page.on('pageerror', (error) => pageErrors.push(error.message))
  const responses = []
  page.on('response', async (response) => {
    const url = response.url()
    if (url.includes('/admin-api/showroom/product/import-excel')) {
      const body = await response.text().catch(() => '')
      responses.push({ status: response.status(), body })
    }
  })
  try {
    await login(page)
    await page.goto(`${config.baseUrl}/showroom/product`, {
      waitUntil: 'domcontentloaded',
      timeout: 60000
    })
    await settle(page)
    await page.getByText('产品管理', { exact: false }).first().waitFor({ state: 'visible' })
    await page.getByRole('tab', { name: '产品' }).click().catch(() => {})
    const productActions = page.locator('.showroom-product-list__actions:visible').first()
    const importButton = productActions.getByRole('button', { name: /^导入$/ })
    await importButton.waitFor({ state: 'visible', timeout: 60000 })
    await page.evaluate(() => window.scrollTo(0, 0))
    await importButton.evaluate((button) => button.click())
    const dialog = page.locator('.el-dialog:visible').filter({ hasText: /产品资源包 \/ Excel 导入/ }).last()
    await dialog.waitFor({ state: 'visible', timeout: 60000 })
    await dialog.locator('input[type="file"]').setInputFiles(config.packagePath)
    const responsePromise = page.waitForResponse(
      (response) =>
        response.url().includes('/admin-api/showroom/product/import-excel') &&
        response.request().method() === 'POST',
      { timeout: 10 * 60 * 1000 }
    )
    await dialog.getByRole('button', { name: /^确 定$/ }).click()
    const response = await responsePromise
    const payload = await response.json()
    assert.equal(response.status(), 200, `import http status must be 200: ${JSON.stringify(payload)}`)
    assert.ok([0, 200].includes(payload.code), `import response must succeed: ${JSON.stringify(payload)}`)
    const data = payload.data || {}
    assert.ok(Number(data.totalRows || 0) > 0, `import must process product rows: ${JSON.stringify(payload)}`)
    assert.equal(Number(data.failureCount || 0), 0, `product failures must be 0: ${JSON.stringify(payload)}`)
    assert.equal(Number(data.awardFailureCount || 0), 0, `award failures must be 0: ${JSON.stringify(payload)}`)
    assert.deepEqual(pageErrors, [], `page errors emitted: ${pageErrors.join(' | ')}`)
    await page.screenshot({ path: path.join(config.outDir, 'test-server-import-success.png'), fullPage: true })
    console.log(`PASS: import succeeded ${JSON.stringify(data)}`)
  } catch (error) {
    await page.screenshot({ path: path.join(config.outDir, 'test-server-import-failure.png'), fullPage: true }).catch(() => {})
    console.error(`responses=${JSON.stringify(responses)}`)
    throw error
  } finally {
    await context.close()
    await browser.close()
  }
}

main().catch((error) => {
  console.error(error)
  process.exit(1)
})
