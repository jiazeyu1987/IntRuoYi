async (page) => {
  const frontendBase = 'http://127.0.0.1:8081'
  const tenantName = '芋道源码'
  const username = 'admin'
  const password = 'admin123'

  const wait = (ms) => page.waitForTimeout(ms)
  const normalizeText = (value) => ((value || '').replace(/\s+/g, ' ').trim())

  const waitQuiet = async (timeout = 15000) => {
    await page.waitForLoadState('networkidle', { timeout }).catch(() => null)
    await wait(800)
  }

  const clearSession = async () => {
    await page.context().clearCookies()
    await page.goto(`${frontendBase}/login`, {
      waitUntil: 'domcontentloaded',
      timeout: 30000
    })
    await page.evaluate(() => {
      localStorage.clear()
      sessionStorage.clear()
    })
    await wait(300)
  }

  const fillLoginForm = async () => {
    const form = page.locator('.login-form:visible').first()
    await form.waitFor({ state: 'visible', timeout: 20000 })

    const tenantInput = form.locator('[role="combobox"]').first()
    if (await tenantInput.count()) {
      await tenantInput.click()
      await wait(300)
      await page.keyboard.press('Control+A')
      await page.keyboard.type(tenantName)
      const tenantOption = page
        .locator('.el-select-dropdown:visible .el-select-dropdown__item')
        .filter({ hasText: tenantName })
        .first()
      if (await tenantOption.count()) {
        await tenantOption.click().catch(() => null)
      } else {
        await page.keyboard.press('Enter')
      }
    }

    await page.locator('input[placeholder*="用户名"]:visible').first().fill(username)
    await page.locator('input[placeholder*="密码"]:visible').first().fill(password)
  }

  const login = async () => {
    await clearSession()
    await page.goto(`${frontendBase}/login?redirect=${encodeURIComponent('/showroom/product')}`, {
      waitUntil: 'domcontentloaded',
      timeout: 30000
    })
    await waitQuiet(10000)

    if (!page.url().includes('/login')) {
      return
    }

    await fillLoginForm()
    const form = page.locator('.login-form:visible').first()
    await form.getByRole('button', { name: '登录', exact: true }).click()
    await page.waitForURL((url) => !url.pathname.includes('/login'), { timeout: 30000 }).catch(() => null)
    await waitQuiet(30000)

    if (page.url().includes('/login')) {
      throw new Error(`login failed, current url=${page.url()}`)
    }
  }

  const readVisibleAlert = async () => {
    const locator = page.locator('.showroom-version-center-page__alert:visible').first()
    if ((await locator.count()) === 0) {
      return ''
    }
    return normalizeText(await locator.innerText().catch(() => ''))
  }

  await login()
  await page.goto(`${frontendBase}/showroom/product`, {
    waitUntil: 'domcontentloaded',
    timeout: 30000
  })
  await waitQuiet(30000)

  const tableRows = page.locator('.showroom-product-list__table-shell .el-table__body-wrapper tbody tr')
  await tableRows.first().waitFor({ state: 'visible', timeout: 30000 })

  const targetRow = tableRows.filter({ hasText: 'product_001' }).first()
  await targetRow.waitFor({ state: 'visible', timeout: 30000 })
  await targetRow.getByRole('button', { name: '版本中心', exact: true }).click()

  await page.waitForURL((url) => url.pathname.includes('/showroom/product/version-center/1'), {
    timeout: 30000
  })
  await waitQuiet(30000)

  const initialAlert = await readVisibleAlert()
  if (initialAlert) {
    throw new Error(`version center alert after entry: ${initialAlert}`)
  }

  const historyItems = page.locator('[data-version-center-history] .showroom-version-history-list__item')
  await historyItems.first().waitFor({ state: 'visible', timeout: 30000 })
  const historyCount = await historyItems.count()
  if (historyCount < 12) {
    throw new Error(`expected at least 12 readable history items, got ${historyCount}`)
  }

  const targetHistoryItem = page.locator('[data-version-center-history] .showroom-version-history-list__item').filter({
    hasText: 'V32'
  }).first()
  await targetHistoryItem.click()
  await waitQuiet(10000)

  const afterSelectAlert = await readVisibleAlert()
  if (afterSelectAlert) {
    throw new Error(`version center alert after selecting V32: ${afterSelectAlert}`)
  }

  const versionLabels = []
  const sampleCount = Math.min(historyCount, 5)
  for (let index = 0; index < sampleCount; index += 1) {
    versionLabels.push(
      normalizeText(await historyItems.nth(index).locator('strong').innerText().catch(() => ''))
    )
  }

  return JSON.stringify(
    {
      currentUrl: page.url(),
      historyCount,
      versionLabels,
      selectedItemText: normalizeText(await targetHistoryItem.innerText().catch(() => ''))
    },
    null,
    2
  )
}
