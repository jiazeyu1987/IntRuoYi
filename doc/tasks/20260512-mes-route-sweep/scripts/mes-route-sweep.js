async page => {
  const frontendBase = 'http://localhost:8081'
  const backendBase = 'http://localhost:48081/admin-api'
  const tenantId = '1'

  async function waitQuiet(timeout = 12000) {
    await page.waitForLoadState('networkidle', { timeout }).catch(() => null)
    await page.waitForTimeout(600)
  }

  async function ensureLogin() {
    await page.goto(`${frontendBase}/login`, { waitUntil: 'domcontentloaded', timeout: 30000 })
    await page.waitForTimeout(500)
    const usernameInput = page.locator('input[placeholder="请输入用户名"]').first()
    if (await usernameInput.count()) {
      await usernameInput.fill('admin')
      await page.locator('input[placeholder="请输入密码"]').first().fill('admin123')
      await page.getByRole('button', { name: /^登录$/ }).click()
      await waitQuiet(30000)
    }
    if (page.url().includes('/login')) {
      throw new Error(`login did not leave login page: ${page.url()}`)
    }
  }

  function parseCachedValue(raw) {
    if (!raw) {
      return undefined
    }
    const outer = JSON.parse(raw)
    return JSON.parse(outer.v)
  }

  async function fetchMenus(accessToken) {
    const response = await page.request.get(`${backendBase}/system/auth/get-permission-info`, {
      headers: {
        Authorization: `Bearer ${accessToken}`,
        'tenant-id': tenantId
      }
    })
    const json = await response.json()
    if (json.code !== 0) {
      throw new Error(`permission menu request failed: ${json.code} ${json.msg}`)
    }
    return json.data.menus
  }

  function joinPath(parent, child) {
    if (!child) {
      return parent || '/'
    }
    if (child.startsWith('/')) {
      return child
    }
    if (!parent || parent === '/') {
      return `/${child.replace(/^\/+/, '')}`
    }
    return `${parent.replace(/\/+$/, '')}/${child.replace(/^\/+/, '')}`
  }

  function collectMesRoutes(menus) {
    const mesRoot = menus.find(item => item.path === '/mes' || item.name === 'MES 系统')
    if (!mesRoot) {
      throw new Error('MES root menu not found')
    }
    const routes = []
    function walk(node, parentFullPath, names) {
      const fullPath = joinPath(parentFullPath, node.path)
      const nextNames = names.concat(node.name || node.path || '')
      const children = Array.isArray(node.children) ? node.children : []
      const component = node.component || ''
      if (component && component !== 'Layout' && component !== 'ParentView' && children.length === 0) {
        routes.push({
          id: node.id,
          name: nextNames.join(' / '),
          fullPath,
          component,
          visible: node.visible !== false
        })
      }
      for (const child of children) {
        walk(child, fullPath, nextNames)
      }
    }
    walk(mesRoot, '', [])
    return routes
  }

  await ensureLogin()
  const accessToken = await page.evaluate(() => localStorage.getItem('ACCESS_TOKEN')).then(parseCachedValue)
  if (!accessToken) {
    throw new Error('ACCESS_TOKEN not found in frontend localStorage after login')
  }
  const menus = await fetchMenus(accessToken)
  const routes = collectMesRoutes(menus)

  const consoleErrors = []
  const pageErrors = []
  const requestFailures = []
  const businessErrors = []
  let currentRoute = null

  page.on('console', msg => {
    if (msg.type() === 'error') {
      consoleErrors.push({
        route: currentRoute,
        type: msg.type(),
        text: msg.text().slice(0, 1200)
      })
    }
  })
  page.on('pageerror', error => {
    pageErrors.push({
      route: currentRoute,
      message: String(error && error.message ? error.message : error).slice(0, 1200)
    })
  })
  page.on('requestfailed', request => {
    const url = request.url()
    if (url.includes('/admin-api/mes')) {
      requestFailures.push({
        route: currentRoute,
        url,
        failure: request.failure()?.errorText || 'request failed'
      })
    }
  })
  page.on('response', async response => {
    const url = response.url()
    if (!url.includes('/admin-api/mes')) {
      return
    }
    const record = {
      route: currentRoute,
      url,
      status: response.status()
    }
    try {
      const contentType = response.headers()['content-type'] || ''
      if (contentType.includes('application/json')) {
        const text = await response.text()
        record.body = text.slice(0, 1000)
        try {
          const json = JSON.parse(text)
          record.code = json.code
          record.msg = json.msg
        } catch (e) {
          record.parseError = String(e)
        }
      }
    } catch (e) {
      record.bodyReadError = String(e)
    }
    if (record.status >= 400 || (typeof record.code === 'number' && record.code !== 0)) {
      businessErrors.push(record)
    }
  })

  const routeResults = []
  for (const route of routes) {
    currentRoute = {
      id: route.id,
      name: route.name,
      fullPath: route.fullPath,
      component: route.component
    }
    const startConsole = consoleErrors.length
    const startPageErrors = pageErrors.length
    const startFailures = requestFailures.length
    const startBusiness = businessErrors.length
    const result = {
      ...route,
      targetUrl: `${frontendBase}${route.fullPath}`
    }
    try {
      await page.goto(result.targetUrl, { waitUntil: 'domcontentloaded', timeout: 30000 })
      await waitQuiet(12000)
      result.finalUrl = page.url()
      result.title = await page.title()
      const messages = await page.locator('.el-message, .el-notification').allTextContents().catch(() => [])
      result.uiMessages = messages.map(item => item.trim()).filter(Boolean)
      result.notFound = result.finalUrl.includes('/404') || (await page.locator('text=404').count().catch(() => 0)) > 0
      result.consoleErrors = consoleErrors.slice(startConsole)
      result.pageErrors = pageErrors.slice(startPageErrors)
      result.requestFailures = requestFailures.slice(startFailures)
      result.businessErrors = businessErrors.slice(startBusiness)
      result.ok = !result.notFound && result.consoleErrors.length === 0 && result.pageErrors.length === 0 &&
        result.requestFailures.length === 0 && result.businessErrors.length === 0 &&
        !result.uiMessages.some(text => /请求地址不存在|系统异常|未导入|不存在|异常|Error|error/i.test(text))
    } catch (e) {
      result.ok = false
      result.navigationError = String(e && e.message ? e.message : e).slice(0, 1200)
      result.consoleErrors = consoleErrors.slice(startConsole)
      result.pageErrors = pageErrors.slice(startPageErrors)
      result.requestFailures = requestFailures.slice(startFailures)
      result.businessErrors = businessErrors.slice(startBusiness)
    }
    routeResults.push(result)
  }
  currentRoute = null

  return {
    checkedAt: new Date().toISOString(),
    routeCount: routes.length,
    visibleRouteCount: routes.filter(route => route.visible).length,
    failureCount: routeResults.filter(route => !route.ok).length,
    routes: routeResults,
    failures: routeResults.filter(route => !route.ok)
  }
}
