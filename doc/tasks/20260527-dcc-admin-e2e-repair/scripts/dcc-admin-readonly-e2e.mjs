import fs from 'node:fs';
import path from 'node:path';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';

const scriptDir = path.dirname(fileURLToPath(import.meta.url));
const backendRoot = path.resolve(scriptDir, '..', '..', '..', '..');
const rootDir = path.resolve(backendRoot, '..');
const frontendPackage = path.join(rootDir, 'yudao-ui-admin-vue3', 'package.json');
const require = createRequire(frontendPackage);
const { chromium } = require('playwright');

const taskId = '20260527-dcc-admin-e2e-repair';
const artifactDir = path.join(rootDir, 'output', 'playwright', taskId);

const baseUrl = process.env.DCC_ADMIN_E2E_BASE_URL || 'http://172.30.30.58:8081';
const apiBaseUrl = process.env.DCC_ADMIN_E2E_API_BASE_URL || baseUrl.replace(/:8081$/, ':48081') + '/admin-api';
const loginTenantName = process.env.DCC_ADMIN_E2E_LOGIN_TENANT || '芋道源码';
const username = process.env.DCC_ADMIN_E2E_USERNAME || 'admin';
const password = process.env.DCC_ADMIN_E2E_PASSWORD || 'admin123';
const visitTenantName = process.env.DCC_ADMIN_E2E_VISIT_TENANT_NAME || '测试租户';
const expectedVisitTenantId = process.env.DCC_ADMIN_E2E_VISIT_TENANT_ID || '122';
const requireValidSignature = process.env.DCC_ADMIN_E2E_REQUIRE_VALID_SIGNATURE === 'true';

const text = {
  usernamePlaceholder: '请输入用户名',
  passwordPlaceholder: '请输入密码',
  loginButton: '登录',
  adminNickname: '瑛泰管理员',
  signaturePageTitle: 'DCC电子签名管理',
  recordsTab: '签名记录',
  authorizationsTab: '签名授权',
  visitTenantPlaceholder: '请选择租户',
};

fs.mkdirSync(artifactDir, { recursive: true });

const result = {
  startedAt: new Date().toISOString(),
  environment: {
    frontend: baseUrl,
    backend: apiBaseUrl,
    loginTenantName,
    username,
    visitTenantName,
    expectedVisitTenantId,
    requireValidSignature,
  },
  login: {},
  visitTenant: {},
  ui: {},
  api: {},
  findings: [],
  blocked: [],
  mutatingDccRequests: [],
  failedResponses: [],
};

function addFinding(code, message, evidence = {}) {
  result.findings.push({ code, message, evidence });
}

function addBlocker(code, message, evidence = {}) {
  result.blocked.push({ code, message, evidence });
}

function parseStoredValue(raw) {
  if (!raw) return '';
  try {
    const wrapper = JSON.parse(raw);
    const value = wrapper?.v;
    if (typeof value !== 'string') return String(value ?? '');
    try {
      return JSON.parse(value);
    } catch {
      return value;
    }
  } catch {
    return raw;
  }
}

async function parseJsonResponse(response) {
  const body = await response.text();
  try {
    return JSON.parse(body);
  } catch {
    return { parseError: true, body: body.slice(0, 1000) };
  }
}

async function getAuthContext(page) {
  return page.evaluate(() => {
    const parseStoredValue = (raw) => {
      if (!raw) return '';
      try {
        const wrapper = JSON.parse(raw);
        const value = wrapper?.v;
        if (typeof value !== 'string') return String(value ?? '');
        try {
          return JSON.parse(value);
        } catch {
          return value;
        }
      } catch {
        return raw;
      }
    };
    return {
      accessToken: parseStoredValue(localStorage.getItem('ACCESS_TOKEN')),
      tenantId: String(parseStoredValue(localStorage.getItem('tenantId')) || ''),
      visitTenantId: String(parseStoredValue(localStorage.getItem('visitTenantId')) || ''),
      locationHref: location.href,
    };
  });
}

async function apiGet(page, pathAndQuery) {
  return page.evaluate(
    async ({ apiBaseUrl, pathAndQuery }) => {
      const parseStoredValue = (raw) => {
        if (!raw) return '';
        try {
          const wrapper = JSON.parse(raw);
          const value = wrapper?.v;
          if (typeof value !== 'string') return String(value ?? '');
          try {
            return JSON.parse(value);
          } catch {
            return value;
          }
        } catch {
          return raw;
        }
      };
      const accessToken = parseStoredValue(localStorage.getItem('ACCESS_TOKEN'));
      const tenantId = String(parseStoredValue(localStorage.getItem('tenantId')) || '');
      const visitTenantId = String(parseStoredValue(localStorage.getItem('visitTenantId')) || '');
      const headers = {
        Authorization: `Bearer ${accessToken}`,
        'tenant-id': tenantId,
        'Cache-Control': 'no-cache',
        Pragma: 'no-cache',
      };
      if (visitTenantId) {
        headers['visit-tenant-id'] = visitTenantId;
      }
      const response = await fetch(`${apiBaseUrl}${pathAndQuery}`, {
        method: 'GET',
        headers,
      });
      const body = await response.text();
      let payload;
      try {
        payload = JSON.parse(body);
      } catch {
        payload = { parseError: true, body: body.slice(0, 1000) };
      }
      return { status: response.status, payload };
    },
    { apiBaseUrl, pathAndQuery }
  );
}

function requireText(pageText, needle, code) {
  if (!pageText.includes(needle)) {
    addFinding(code, `Visible page text does not include required text: ${needle}`);
  }
}

async function selectVisitTenant(page) {
  const tenantListResponsePromise = page
    .waitForResponse((response) => response.url().includes('/admin-api/system/tenant/list'), {
      timeout: 10_000,
    })
    .catch(() => null);
  await tenantListResponsePromise;

  const visitTenantInput = page.locator('[id$="-tool-header"] input:visible').first();
  try {
    await visitTenantInput.waitFor({ state: 'visible', timeout: 20_000 });
  } catch {
    await page.goto(`${baseUrl}/dcc/controlled-file/signatures`, {
      waitUntil: 'domcontentloaded',
      timeout: 30_000,
    });
    await page.waitForTimeout(3_000);
    try {
      await visitTenantInput.waitFor({ state: 'visible', timeout: 20_000 });
    } catch {
      addBlocker('VISIT_TENANT_SELECTOR_MISSING', 'Admin UI did not render the tenant visit selector.');
      return;
    }
  }

  await visitTenantInput.click();
  await page.getByText(visitTenantName, { exact: true }).click({ timeout: 15_000 });
  await page.waitForTimeout(2_000);
  const authContext = await getAuthContext(page);
  result.visitTenant.afterSelection = {
    tenantId: authContext.tenantId,
    visitTenantId: authContext.visitTenantId,
  };
  if (authContext.visitTenantId !== expectedVisitTenantId) {
    addFinding('VISIT_TENANT_ID_UNEXPECTED', 'Selected visit tenant id is not the expected test tenant.', {
      expectedVisitTenantId,
      actualVisitTenantId: authContext.visitTenantId,
    });
  }
}

const browser = await chromium.launch({ headless: true });
const page = await browser.newPage({
  viewport: { width: 1440, height: 960 },
  acceptDownloads: true,
});

page.on('request', (request) => {
  const url = request.url();
  const method = request.method();
  if (url.includes('/admin-api/dcc/') && !['GET', 'HEAD', 'OPTIONS'].includes(method)) {
    result.mutatingDccRequests.push({
      method,
      url,
    });
  }
});

page.on('response', (response) => {
  const url = response.url();
  if (url.includes('/admin-api/') && response.status() >= 400) {
    result.failedResponses.push({ status: response.status(), url });
  }
});

try {
  await page.goto(`${baseUrl}/login?redirect=/index`, {
    waitUntil: 'networkidle',
    timeout: 30_000,
  });
  const loginText = await page.evaluate(() => document.body.innerText);
  requireText(loginText, loginTenantName, 'LOGIN_TENANT_TEXT_MISSING');

  const loginInputs = page.locator('input:visible');
  await loginInputs.nth(1).fill(username);
  await loginInputs.nth(2).fill(password);

  const loginResponsePromise = page.waitForResponse(
    (response) =>
      response.url().includes('/admin-api/system/auth/login') && response.request().method() === 'POST',
    { timeout: 30_000 }
  );
  await page.locator('button.el-button--primary:visible').first().click();
  const loginResponse = await loginResponsePromise;
  const loginPayload = await parseJsonResponse(loginResponse);
  result.login.authStatus = loginResponse.status();
  result.login.authPayloadCode = loginPayload.code;
  result.login.authUserId = loginPayload.data?.userId;

  await page.waitForURL('**/index', { timeout: 30_000 });
  await page.waitForLoadState('networkidle', { timeout: 30_000 }).catch(() => {});
  const authContext = await getAuthContext(page);
  result.login.tenantId = authContext.tenantId;
  result.login.hasAccessToken = Boolean(authContext.accessToken);

  if (loginPayload.code !== 0 || loginPayload.data?.userId !== 1) {
    addFinding('LOGIN_RESPONSE_NOT_ADMIN', 'Login response did not prove admin userId=1.', {
      status: loginResponse.status(),
      payload: loginPayload,
    });
  }
  if (authContext.tenantId !== '1') {
    addFinding('LOGIN_TENANT_NOT_YUDAO', 'Session tenantId is not 1 for the YuDao tenant.', {
      tenantId: authContext.tenantId,
    });
  }
  if (!authContext.accessToken) {
    addFinding('LOGIN_TOKEN_MISSING', 'Login did not persist an access token.');
  }

  const permission = await apiGet(page, '/system/auth/get-permission-info');
  result.api.permission = {
    status: permission.status,
    code: permission.payload.code,
    username: permission.payload.data?.user?.username,
    nickname: permission.payload.data?.user?.nickname,
  };
  if (permission.payload.data?.user?.username !== username) {
    addFinding('PERMISSION_USER_UNEXPECTED', 'Permission API did not return the expected username.', {
      permission: result.api.permission,
    });
  }
  if (permission.payload.data?.user?.nickname !== text.adminNickname) {
    addFinding('PERMISSION_NICKNAME_UNEXPECTED', 'Permission API did not return the expected admin nickname.', {
      permission: result.api.permission,
    });
  }

  await selectVisitTenant(page);

  const signaturePageResponsePromise = page.waitForResponse(
    (response) => response.url().includes('/admin-api/dcc/electronic-signatures/page'),
    { timeout: 30_000 }
  );
  await page.goto(`${baseUrl}/dcc/controlled-file/signatures`, {
    waitUntil: 'domcontentloaded',
    timeout: 30_000,
  });
  const signaturePageResponse = await signaturePageResponsePromise;
  const signaturePagePayload = await parseJsonResponse(signaturePageResponse);
  await page.waitForTimeout(2_000);
  const signaturePageText = await page.evaluate(() => document.body.innerText);
  result.ui.signaturePageUrl = page.url();
  requireText(signaturePageText, text.signaturePageTitle, 'SIGNATURE_PAGE_TITLE_MISSING');
  requireText(signaturePageText, text.recordsTab, 'SIGNATURE_RECORDS_TAB_MISSING');
  requireText(signaturePageText, text.authorizationsTab, 'SIGNATURE_AUTHORIZATIONS_TAB_MISSING');
  await page.screenshot({
    path: path.join(artifactDir, `signature-records-${expectedVisitTenantId}.png`),
    fullPage: true,
  });

  const signatureRows = signaturePagePayload.data?.list || [];
  const firstSignatureRow = signatureRows[0] || {};
  result.api.signatureRecords = {
    status: signaturePageResponse.status(),
    code: signaturePagePayload.code,
    total: signaturePagePayload.data?.total,
    firstRowKeys: Object.keys(firstSignatureRow),
    firstRows: signatureRows.slice(0, 5).map((row) => ({
      id: row.id,
      controlledFileId: row.controlledFileId,
      evidenceStatus: row.evidenceStatus,
      evidenceHashShort: row.evidenceHashShort,
      taskActionResult: row.taskActionResult,
      meaningCode: row.meaningCode,
    })),
  };
  if (signaturePagePayload.code !== 0 || signaturePageResponse.status() !== 200) {
    addFinding('SIGNATURE_RECORDS_API_FAILED', 'Signature records API did not return code=0 and status=200.', {
      response: result.api.signatureRecords,
    });
  }
  if ((signaturePagePayload.data?.total ?? 0) < 1) {
    addBlocker('NO_SIGNATURE_RECORDS', 'Visit tenant has no DCC electronic signature records.', {
      response: result.api.signatureRecords,
    });
  }

  const authorizationResponsePromise = page.waitForResponse(
    (response) => response.url().includes('/admin-api/dcc/electronic-signature-authorizations/page'),
    { timeout: 30_000 }
  );
  await page.getByText(text.authorizationsTab, { exact: true }).click();
  const authorizationResponse = await authorizationResponsePromise;
  const authorizationPayload = await parseJsonResponse(authorizationResponse);
  await page.waitForTimeout(2_000);
  await page.screenshot({
    path: path.join(artifactDir, `signature-authorizations-${expectedVisitTenantId}.png`),
    fullPage: true,
  });

  const authorizationRows = authorizationPayload.data?.list || [];
  const firstAuthorizationRow = authorizationRows[0] || {};
  result.api.signatureAuthorizations = {
    status: authorizationResponse.status(),
    code: authorizationPayload.code,
    total: authorizationPayload.data?.total,
    firstRowKeys: Object.keys(firstAuthorizationRow),
    firstRows: authorizationRows.slice(0, 5).map((row) => ({
      userId: row.userId,
      username: row.username,
      authorizationState: row.authorizationState,
      locked: row.locked,
      lockedUntil: row.lockedUntil,
      latestAuditReason: row.latestAuditReason,
    })),
  };
  if (authorizationPayload.code !== 0 || authorizationResponse.status() !== 200) {
    addFinding('SIGNATURE_AUTHORIZATIONS_API_FAILED', 'Signature authorizations API did not return code=0 and status=200.', {
      response: result.api.signatureAuthorizations,
    });
  }
  if ((authorizationPayload.data?.total ?? 0) < 1) {
    addFinding('NO_SIGNATURE_AUTHORIZATIONS', 'Signature authorization page has no rows under visit tenant.');
  }
  for (const requiredKey of ['authorizationState', 'locked', 'lockedUntil']) {
    if (authorizationRows.length > 0 && !(requiredKey in firstAuthorizationRow)) {
      addFinding('AUTHORIZATION_HARDENING_FIELD_MISSING', `Authorization API row is missing required hardening field: ${requiredKey}.`, {
        firstRowKeys: result.api.signatureAuthorizations.firstRowKeys,
      });
    }
  }

  const controlledFiles = await apiGet(page, '/dcc/controlled-files/page?pageNo=1&pageSize=10');
  const controlledFileRows = controlledFiles.payload.data?.list || [];
  result.api.controlledFiles = {
    status: controlledFiles.status,
    code: controlledFiles.payload.code,
    total: controlledFiles.payload.data?.total,
    firstPageRows: controlledFileRows.length,
    firstPageSignatureSummaryCounts: controlledFileRows.map((row) => ({
      id: row.id,
      fileNumber: row.fileNumber,
      status: row.status,
      signatureSummaryCount: Array.isArray(row.signatureSummaries) ? row.signatureSummaries.length : null,
    })),
  };
  if (controlledFiles.payload.code !== 0 || controlledFiles.status !== 200) {
    addFinding('CONTROLLED_FILES_API_FAILED', 'Controlled files API did not return code=0 and status=200.', {
      response: result.api.controlledFiles,
    });
  }

  const validSignature = signatureRows.find((row) => row.evidenceStatus === 'VALID' && row.controlledFileId);
  if (requireValidSignature && !validSignature) {
    addBlocker('NO_VALID_SIGNATURE_EVIDENCE', 'Visit tenant has signature rows, but none has VALID evidence for export verification.', {
      signatureRecords: result.api.signatureRecords,
    });
  }
  const summaryCandidate = validSignature || signatureRows.find((row) => row.controlledFileId);
  if (summaryCandidate?.controlledFileId) {
    const summary = await apiGet(page, `/dcc/controlled-files/${summaryCandidate.controlledFileId}/signature-export-summary`);
    result.api.signatureExportSummary = {
      status: summary.status,
      code: summary.payload.code,
      data: summary.payload.data,
    };
    if (summary.payload.code !== 0 || summary.status !== 200) {
      addFinding('SIGNATURE_EXPORT_SUMMARY_FAILED', 'Signature export summary API did not return code=0 and status=200.', {
        response: result.api.signatureExportSummary,
      });
    }
    if (requireValidSignature && summary.payload.data?.allRequiredEvidenceValid !== true) {
      addBlocker('SIGNATURE_EXPORT_SUMMARY_NOT_VALID', 'Signature export summary does not report all required evidence valid.', {
        response: result.api.signatureExportSummary,
      });
    }
  }

  if (result.mutatingDccRequests.length > 0) {
    addFinding('UNEXPECTED_MUTATING_DCC_REQUEST', 'Read-only E2E emitted mutating DCC requests.', {
      mutatingDccRequests: result.mutatingDccRequests,
    });
  }
  if (result.failedResponses.length > 0) {
    addFinding('FAILED_ADMIN_API_RESPONSE', 'The browser observed failed admin API responses.', {
      failedResponses: result.failedResponses,
    });
  }
} catch (error) {
  const message = error instanceof Error ? error.message : String(error);
  result.fatal = {
    message,
    url: page.url(),
  };
  addBlocker('E2E_FATAL', 'Read-only E2E failed before completing all assertions.', result.fatal);
  await page
    .screenshot({
      path: path.join(artifactDir, `fatal-${expectedVisitTenantId}.png`),
      fullPage: true,
    })
    .catch(() => {});
} finally {
  await browser.close();
}

result.finishedAt = new Date().toISOString();
result.decision = result.findings.length === 0 && result.blocked.length === 0 ? 'PASS' : 'FAIL_OR_BLOCKED';
const resultPath = path.join(artifactDir, `dcc-admin-readonly-e2e-${expectedVisitTenantId}.json`);
fs.writeFileSync(resultPath, JSON.stringify(result, null, 2), 'utf8');

console.log(`E2E_RESULT=${result.decision}`);
console.log(`ARTIFACT=${resultPath}`);
console.log(
  JSON.stringify(
    {
      decision: result.decision,
      login: result.login,
      visitTenant: result.visitTenant,
      api: result.api,
      findings: result.findings,
      blocked: result.blocked,
      mutatingDccRequests: result.mutatingDccRequests.length,
      failedResponses: result.failedResponses.length,
    },
    null,
    2
  )
);

if (result.decision === 'PASS') {
  console.log('YUDAO_ADMIN_DCC_SIGNATURE_PASS');
} else {
  process.exitCode = 1;
}
