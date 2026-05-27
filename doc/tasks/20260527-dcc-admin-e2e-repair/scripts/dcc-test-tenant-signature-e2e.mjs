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

const baseUrl = process.env.DCC_TEST_E2E_BASE_URL || 'http://172.30.30.58:8081';
const apiBaseUrl = process.env.DCC_TEST_E2E_API_BASE_URL || baseUrl.replace(/:8081$/, ':48081') + '/admin-api';
const loginTenantName = process.env.DCC_TEST_E2E_LOGIN_TENANT || '测试租户';
const username = process.env.DCC_TEST_E2E_USERNAME || 'aoteman';
const password = process.env.DCC_TEST_E2E_PASSWORD || 'admin123';
const controlledFileId = process.env.DCC_TEST_E2E_CONTROLLED_FILE_ID || '2054545668044046031';
const processInstanceId = process.env.DCC_TEST_E2E_PROCESS_INSTANCE_ID || '95160c63-5864-11f1-a18b-00155d615441';
const approvalTaskId = process.env.DCC_TEST_E2E_TASK_ID || '9a96486f-5864-11f1-a18b-00155d615441';
const expectedTenantId = process.env.DCC_TEST_E2E_TENANT_ID || '122';
const signatureComment = process.env.DCC_TEST_E2E_SIGNATURE_COMMENT || 'CODEX E2E 真实前端电子签名验证';

fs.mkdirSync(artifactDir, { recursive: true });

const result = {
  startedAt: new Date().toISOString(),
  environment: {
    frontend: baseUrl,
    backend: apiBaseUrl,
    loginTenantName,
    username,
    controlledFileId,
    processInstanceId,
    approvalTaskId,
    expectedTenantId,
  },
  login: {},
  ui: {},
  api: {},
  findings: [],
  blocked: [],
  failedResponses: [],
};

function addFinding(code, message, evidence = {}) {
  result.findings.push({ code, message, evidence });
}

function addBlocker(code, message, evidence = {}) {
  result.blocked.push({ code, message, evidence });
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
      const headers = {
        Authorization: `Bearer ${accessToken}`,
        'tenant-id': tenantId,
        'Cache-Control': 'no-cache',
        Pragma: 'no-cache',
      };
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

async function login(page) {
  await page.goto(`${baseUrl}/login?redirect=/index`, {
    waitUntil: 'networkidle',
    timeout: 30_000,
  });
  const loginText = await page.evaluate(() => document.body.innerText);

  const loginInputs = page.locator('input:visible');
  const tenantInput = loginInputs.nth(0);
  await tenantInput.fill(loginTenantName);
  await tenantInput.press('Enter');
  await page.waitForTimeout(500);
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

  if (loginPayload.code !== 0) {
    addFinding('LOGIN_FAILED', 'Login response did not return code=0.', {
      status: loginResponse.status(),
      payload: loginPayload,
    });
  }
  if (authContext.tenantId !== expectedTenantId) {
    addFinding('LOGIN_TENANT_ID_UNEXPECTED', 'Session tenantId is not the expected test tenant.', {
      expectedTenantId,
      actualTenantId: authContext.tenantId,
    });
  }
  if (!authContext.accessToken) {
    addFinding('LOGIN_TOKEN_MISSING', 'Login did not persist an access token.');
  }
}

async function submitApprovalSignature(page) {
  const detailUrl = `${baseUrl}/dcc/controlled-file/detail/${controlledFileId}?taskId=${approvalTaskId}&processInstanceId=${processInstanceId}`;
  const taskActionResponsePromise = page
    .waitForResponse(
      (response) =>
        response.url().includes(`/admin-api/dcc/controlled-files/${controlledFileId}/approve-task`) &&
        response.request().method() === 'POST',
      { timeout: 45_000 }
    )
    .catch((error) => ({ waitError: error instanceof Error ? error.message : String(error) }));

  await page.goto(detailUrl, {
    waitUntil: 'domcontentloaded',
    timeout: 30_000,
  });
  await page.waitForLoadState('networkidle', { timeout: 30_000 }).catch(() => {});
  await page.screenshot({
    path: path.join(artifactDir, `test-tenant-before-signature-${controlledFileId}.png`),
    fullPage: true,
  });

  const pageText = await page.evaluate(() => document.body.innerText);
  result.ui.detailPageTextSample = pageText.slice(0, 1000);
  for (const requiredText of ['DCC', '当前任务']) {
    if (!pageText.includes(requiredText)) {
      addFinding('DETAIL_PAGE_TEXT_MISSING', `Detail page text does not include ${requiredText}.`, {
        requiredText,
      });
    }
  }

  const approveButton = page
    .getByRole('button', { name: /审核通过|批准通过|处理回退/ })
    .first();
  await approveButton.waitFor({ state: 'visible', timeout: 30_000 });
  await approveButton.click();

  const dialog = page.locator('.el-dialog:visible').filter({ hasText: '登录密码' }).first();
  await dialog.waitFor({ state: 'visible', timeout: 15_000 });
  await dialog.locator('input[type="password"]').fill(password);
  await dialog.locator('textarea').fill(signatureComment);
  await page.screenshot({
    path: path.join(artifactDir, `test-tenant-signature-dialog-${controlledFileId}.png`),
    fullPage: true,
  });
  await dialog.getByRole('button', { name: '确认签名' }).click();

  const actionResponse = await taskActionResponsePromise;
  if (actionResponse?.waitError) {
    addBlocker('APPROVE_TASK_RESPONSE_TIMEOUT', 'The frontend did not emit the approve-task request in time.', {
      waitError: actionResponse.waitError,
      url: page.url(),
    });
    return;
  }
  const actionPayload = await parseJsonResponse(actionResponse);
  result.ui.approveTaskResponse = {
    status: actionResponse.status(),
    code: actionPayload.code,
    data: actionPayload.data,
  };
  if (actionResponse.status() !== 200 || actionPayload.code !== 0) {
    addBlocker('APPROVE_TASK_FAILED', 'Approve task did not return status=200 and code=0.', {
      response: result.ui.approveTaskResponse,
    });
    return;
  }
  if (String(actionPayload.data?.controlledFileId) !== String(controlledFileId)) {
    addFinding('SIGNATURE_RESPONSE_FILE_MISMATCH', 'Approve task response controlledFileId does not match target file.', {
      response: result.ui.approveTaskResponse,
    });
  }
  if (actionPayload.data?.evidenceStatus !== 'VALID') {
    addBlocker('SIGNATURE_RESPONSE_NOT_VALID', 'Approve task response did not return VALID evidence.', {
      response: result.ui.approveTaskResponse,
    });
  }

  await page.waitForTimeout(3_000);
  await page.screenshot({
    path: path.join(artifactDir, `test-tenant-after-signature-${controlledFileId}.png`),
    fullPage: true,
  });
}

async function verifySignature(page) {
  const signatures = await apiGet(
    page,
    `/dcc/electronic-signatures/page?pageNo=1&pageSize=10&controlledFileId=${controlledFileId}&evidenceStatus=VALID`
  );
  const signatureRows = signatures.payload.data?.list || [];
  result.api.validSignatureRecords = {
    status: signatures.status,
    code: signatures.payload.code,
    total: signatures.payload.data?.total,
    firstRows: signatureRows.slice(0, 5).map((row) => ({
      id: row.id,
      controlledFileId: row.controlledFileId,
      evidenceStatus: row.evidenceStatus,
      evidenceHashShort: row.evidenceHashShort,
      taskActionResult: row.taskActionResult,
      meaningCode: row.meaningCode,
    })),
  };
  if (signatures.status !== 200 || signatures.payload.code !== 0) {
    addFinding('VALID_SIGNATURE_QUERY_FAILED', 'Valid signature page query did not return status=200 and code=0.', {
      response: result.api.validSignatureRecords,
    });
  }
  if ((signatures.payload.data?.total ?? 0) < 1) {
    addBlocker('VALID_SIGNATURE_NOT_FOUND', 'No VALID signature row exists for the target controlled file after frontend signing.', {
      response: result.api.validSignatureRecords,
    });
  }

  const summary = await apiGet(page, `/dcc/controlled-files/${controlledFileId}/signature-export-summary`);
  result.api.signatureExportSummary = {
    status: summary.status,
    code: summary.payload.code,
    data: summary.payload.data,
  };
  if (summary.status !== 200 || summary.payload.code !== 0) {
    addFinding('SIGNATURE_EXPORT_SUMMARY_FAILED', 'Signature export summary did not return status=200 and code=0.', {
      response: result.api.signatureExportSummary,
    });
  }
  if (summary.payload.data?.allRequiredEvidenceValid !== true) {
    addBlocker('SIGNATURE_EXPORT_SUMMARY_NOT_VALID', 'Signature export summary is not valid after frontend signing.', {
      response: result.api.signatureExportSummary,
    });
  }
}

const browser = await chromium.launch({ headless: true });
const page = await browser.newPage({
  viewport: { width: 1440, height: 960 },
  acceptDownloads: true,
});

page.on('response', (response) => {
  const url = response.url();
  if (url.includes('/admin-api/') && response.status() >= 400) {
    result.failedResponses.push({ status: response.status(), url });
  }
});

try {
  await login(page);
  if (result.findings.length === 0 && result.blocked.length === 0) {
    await submitApprovalSignature(page);
  }
  if (result.findings.length === 0 && result.blocked.length === 0) {
    await verifySignature(page);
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
  addBlocker('E2E_FATAL', 'Test tenant signature E2E failed before completing all assertions.', result.fatal);
  await page
    .screenshot({
      path: path.join(artifactDir, `test-tenant-signature-fatal-${controlledFileId}.png`),
      fullPage: true,
    })
    .catch(() => {});
} finally {
  await browser.close();
}

result.finishedAt = new Date().toISOString();
result.decision = result.findings.length === 0 && result.blocked.length === 0 ? 'PASS' : 'FAIL_OR_BLOCKED';
const resultPath = path.join(artifactDir, `dcc-test-tenant-signature-e2e-${controlledFileId}.json`);
fs.writeFileSync(resultPath, JSON.stringify(result, null, 2), 'utf8');

console.log(`E2E_RESULT=${result.decision}`);
console.log(`ARTIFACT=${resultPath}`);
console.log(
  JSON.stringify(
    {
      decision: result.decision,
      login: result.login,
      ui: result.ui,
      api: result.api,
      findings: result.findings,
      blocked: result.blocked,
      failedResponses: result.failedResponses.length,
    },
    null,
    2
  )
);

if (result.decision === 'PASS') {
  console.log('TEST_TENANT_DCC_SIGNATURE_PASS');
} else {
  process.exitCode = 1;
}
