async (page) => {
  const baseUrl = 'http://127.0.0.1:8081'
  const backendBase = 'http://127.0.0.1:48081'
  const tenantId = '122'
  const username = 'aoteman'
  const password = 'admin123'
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

  const wrapCacheValue = (value) =>
    JSON.stringify({
      c: Date.now(),
      e: 253402300799000,
      v: JSON.stringify(value)
    })

  const fail = async (message) => {
    await page.screenshot({
      path: 'D:/ProjectPackage/Int/IntRuoyi/ruoyi-vue-pro/doc/tasks/20260524-showroom-hall-product-restore-after-realign/hall-page-failure.png',
      fullPage: true
    })
    throw new Error(message)
  }

  await page.context().clearCookies()
  await page.goto(baseUrl, { waitUntil: 'domcontentloaded', timeout: 30000 })
  await page.evaluate(() => {
    localStorage.clear()
    sessionStorage.clear()
  })

  const loginResult = await page.evaluate(
    async ({ backendBase, tenantId, username, password }) => {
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
          username,
          password,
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
    { backendBase, tenantId, username, password }
  )
  if (loginResult?.code !== 0) {
    await fail(`login_failed:${JSON.stringify(loginResult)}`)
  }

  await page.goto(`${baseUrl}/showroom/hall`, { waitUntil: 'domcontentloaded', timeout: 30000 })
  await page.waitForFunction(
    () => document.querySelectorAll('.hall-list-table__body .el-table__body-wrapper tbody tr').length >= 8,
    undefined,
    { timeout: 30000 }
  )

  const tableRows = await page.evaluate(() => {
    return Array.from(
      document.querySelectorAll('.hall-list-table__body .el-table__body-wrapper tbody tr')
    ).map((row) =>
      Array.from(row.querySelectorAll('td .cell')).map((cell) => (cell.textContent || '').trim())
    )
  })
  for (const [index, expected] of expectedRows.entries()) {
    const row = tableRows[index] || []
    const actual = [row[0] || '', row[1] || '', row[3] || '']
    if (JSON.stringify(actual) !== JSON.stringify(expected)) {
      await fail(`row_mismatch:${index}:expected=${JSON.stringify(expected)}:actual=${JSON.stringify(actual)}`)
    }
  }

  const mappingButtons = page.locator('.hall-list-table__mapping-action')
  if ((await mappingButtons.count()) < 1) {
    await fail('mapping_button_missing')
  }
  await mappingButtons.first().click()
  const dialog = page.locator('.showroom-hall-mapping-dialog:visible')
  await dialog.waitFor({ state: 'visible', timeout: 15000 })
  await page.waitForFunction(
    () => (document.querySelector('.showroom-hall-mapping-dialog')?.textContent || '').includes('已选产品 26'),
    undefined,
    { timeout: 30000 }
  )
  const dialogText = await dialog.innerText()
  if (!dialogText.includes('已选产品 26')) {
    await fail(`selected_count_missing:${dialogText}`)
  }
}
