async (page) => {
  const baseUrl = 'http://127.0.0.1:8081'
  const backendBase = 'http://127.0.0.1:48081'
  const tenantId = '122'
  const loginUsername = 'aoteman'
  const loginPassword = 'admin123'
  const targetPath = '/showroom/hall'
  const expectedRows = [
    ['心内介植入展厅', 'hall_01', '26'],
    ['心脏植入展厅', 'hall_02', '28'],
    ['外周介植入展厅', 'hall_03', '27'],
    ['神经介植入展厅', 'hall_04', '17'],
    ['外泌体与超声聚焦展厅', 'hall_05', '10'],
    ['骨科与泌尿产品展厅', 'hall_06', '20'],
    ['非介入类产品展厅', 'hall_07', '11'],
    ['医疗标准件展厅', 'hall_08', '27']
  ]
  const failScreenshotPath =
    'D:/ProjectPackage/Int/IntRuoyi/yudao-ui-admin-vue3/output/playwright/showroom-hall-mapping-match-excel-red.png'
  const passScreenshotPath =
    'D:/ProjectPackage/Int/IntRuoyi/yudao-ui-admin-vue3/output/playwright/showroom-hall-mapping-match-excel-green.png'

  const captureAndFail = async (message) => {
    await page.screenshot({ path: failScreenshotPath, fullPage: true })
    throw new Error(message)
  }

  const wrapCacheValue = (value) =>
    JSON.stringify({
      c: Date.now(),
      e: 253402300799000,
      v: JSON.stringify(value)
    })

  const ensureLoggedIn = async () => {
    await page.context().clearCookies()
    await page.goto(baseUrl, { waitUntil: 'domcontentloaded', timeout: 30000 })
    await page.evaluate(() => {
      localStorage.clear()
      sessionStorage.clear()
    })

    const loginResult = await page.evaluate(
      async ({ backendBase, tenantId, loginUsername, loginPassword }) => {
        const wrapCacheValue = (value) =>
          JSON.stringify({
            c: Date.now(),
            e: 253402300799000,
            v: JSON.stringify(value)
          })

        const response = await fetch(`${backendBase}/admin-api/system/auth/login`, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'tenant-id': tenantId
          },
          body: JSON.stringify({
            username: loginUsername,
            password: loginPassword,
            captchaVerification: ''
          })
        })
        const payload = await response.json()
        if (payload?.code !== 0 || !payload?.data?.accessToken) {
          return payload
        }
        localStorage.setItem('tenantId', wrapCacheValue(Number(tenantId)))
        localStorage.removeItem('visitTenantId')
        localStorage.setItem('ACCESS_TOKEN', wrapCacheValue(payload.data.accessToken))
        localStorage.setItem('REFRESH_TOKEN', wrapCacheValue(payload.data.refreshToken))
        return { code: 0 }
      },
      { backendBase, tenantId, loginUsername, loginPassword }
    )

    if (loginResult?.code !== 0) {
      await captureAndFail(`login_api_failed:${JSON.stringify(loginResult)}`)
    }
  }

  await ensureLoggedIn()

  const hallPageResponsePromise = page.waitForResponse(
    (response) =>
      response.url().includes('/admin-api/showroom/hall/page') && response.request().method() === 'GET',
    { timeout: 20000 }
  )

  await page.goto(`${baseUrl}${targetPath}`, { waitUntil: 'domcontentloaded', timeout: 30000 })
  await page.waitForLoadState('networkidle').catch(() => null)
  await page.waitForTimeout(1200)

  const hallPageResponse = await hallPageResponsePromise
  const hallPagePayload = await hallPageResponse.json()
  if (hallPagePayload?.code !== 0 || !Array.isArray(hallPagePayload?.data)) {
    await captureAndFail(`hall_page_payload_invalid:${JSON.stringify(hallPagePayload)}`)
  }
  if (!Array.isArray(hallPagePayload.data[0]?.productMappings) || hallPagePayload.data[0].productMappings.length !== 26) {
    await captureAndFail(
      `hall_01_product_mappings_unexpected:${JSON.stringify(hallPagePayload.data[0]?.productMappings || null)}`
    )
  }

  await page.waitForFunction(
    () => document.querySelectorAll('.hall-list-table__body .el-table__body-wrapper tbody tr').length >= 8,
    undefined,
    { timeout: 20000 }
  )

  const tableRows = await page.evaluate(() => {
    return Array.from(
      document.querySelectorAll('.hall-list-table__body .el-table__body-wrapper tbody tr')
    ).map((row) =>
      Array.from(row.querySelectorAll('td .cell')).map((cell) => (cell.textContent || '').trim())
    )
  })

  if (tableRows.length < expectedRows.length) {
    await captureAndFail(`hall_row_count_unexpected:${tableRows.length}`)
  }

  for (const [index, expected] of expectedRows.entries()) {
    const row = tableRows[index] || []
    const actual = [row[0] || '', row[1] || '', row[3] || '']
    if (JSON.stringify(actual) !== JSON.stringify(expected)) {
      await captureAndFail(
        `hall_row_mismatch:index=${index},expected=${JSON.stringify(expected)},actual=${JSON.stringify(actual)}`
      )
    }
  }

  const mappingButtons = page.locator('.hall-list-table__mapping-action')
  if ((await mappingButtons.count()) === 0) {
    await captureAndFail('hall_mapping_button_missing')
  }

  const productPageResponsePromise = page.waitForResponse(
    (response) =>
      response.url().includes('/admin-api/showroom/product/page') && response.request().method() === 'GET',
    { timeout: 20000 }
  )

  await mappingButtons.first().click()

  const productPageResponse = await productPageResponsePromise
  const productPagePayload = await productPageResponse.json()
  if (productPagePayload?.code !== 0) {
    await captureAndFail(
      `product_page_code_unexpected:${productPagePayload?.code}:${productPagePayload?.msg || ''}`
    )
  }

  const dialog = page.locator('.showroom-hall-mapping-dialog:visible')
  if ((await dialog.count()) === 0) {
    await captureAndFail('hall_mapping_dialog_not_opened')
  }

  await dialog.locator('.showroom-hall-mapping-dialog__selector').waitFor({
    state: 'visible',
    timeout: 10000
  })
  await page.waitForFunction(
    () =>
      (document.querySelector('.showroom-hall-mapping-dialog')?.textContent || '').includes('已选产品 26'),
    undefined,
    { timeout: 15000 }
  )

  const dialogText = (await dialog.innerText()).trim()
  if (!dialogText.includes('已选产品 26')) {
    await captureAndFail(`hall_01_selected_count_missing:${dialogText}`)
  }
  if (dialogText.includes('展柜产品候选缺少真实产品数组')) {
    await captureAndFail('hall_product_candidate_contract_error_visible')
  }

  await page.screenshot({ path: passScreenshotPath, fullPage: true })
}
