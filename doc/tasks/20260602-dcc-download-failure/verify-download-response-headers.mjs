import assert from 'node:assert/strict'

const backendBase = 'http://127.0.0.1:48081/admin-api'
const tenantId = '122'
const username = 'aoteman'
const password = 'admin123'

const readJson = async (response, label) => {
  const payload = await response.json()
  assert.equal(response.status, 200, `${label} http status`)
  assert.equal(payload.code, 0, `${label} code: ${payload.msg || ''}`)
  return payload.data
}

const login = async () => {
  const response = await fetch(`${backendBase}/system/auth/login`, {
    method: 'POST',
    headers: {
      'content-type': 'application/json',
      'tenant-id': tenantId
    },
    body: JSON.stringify({ username, password })
  })
  const data = await readJson(response, 'login')
  assert.ok(data?.accessToken, 'login access token is required')
  return data.accessToken
}

const findDownloadableFile = async (accessToken) => {
  const response = await fetch(
    `${backendBase}/dcc/controlled-files/page?pageNo=1&pageSize=20&status=ACTIVE&latestVersionOnly=true`,
    {
      headers: {
        authorization: `Bearer ${accessToken}`,
        'tenant-id': tenantId
      }
    }
  )
  const data = await readJson(response, 'controlled file page')
  const row = data?.list?.find((item) => item.canDownload && item.id)
  assert.ok(row, 'at least one real downloadable active DCC file is required in test tenant')
  return row
}

const downloadAndAssertHeaders = async (accessToken, controlledFileId) => {
  const downloadRequestId = crypto.randomUUID()
  const response = await fetch(
    `${backendBase}/dcc/controlled-files/${controlledFileId}/download?nonControlledWarningConfirmed=true&downloadRequestId=${downloadRequestId}`,
    {
      headers: {
        authorization: `Bearer ${accessToken}`,
        'tenant-id': tenantId
      }
    }
  )
  assert.equal(response.status, 200, 'download http status')
  assert.equal(response.headers.get('x-dcc-download-request-id'), downloadRequestId)
  assert.ok(response.headers.get('x-dcc-access-event-code'), 'download access event header is required')
  assert.ok(response.headers.get('x-dcc-encryption-policy-version'), 'download encryption policy header is required')
  assert.ok(response.headers.get('x-dcc-artifact-id'), 'download artifact id header is required')
  assert.ok(response.headers.get('x-dcc-plain-sha256'), 'download plain SHA-256 header is required')
  assert.ok(response.headers.get('x-dcc-cipher-sha256'), 'download cipher SHA-256 header is required')
  const exposedHeaders = response.headers.get('access-control-expose-headers') || ''
  assert.match(exposedHeaders, /content-disposition/i, 'download must expose Content-Disposition')
  assert.ok(response.headers.get('content-disposition'), 'download Content-Disposition filename is required')
  const bytes = await response.arrayBuffer()
  assert.ok(bytes.byteLength > 0, 'download body must contain encrypted bytes')
}

const accessToken = await login()
const row = await findDownloadableFile(accessToken)
await downloadAndAssertHeaders(accessToken, row.id)

console.log(
  JSON.stringify(
    {
      ok: true,
      tenantId,
      username,
      controlledFileId: row.id,
      fileNumber: row.fileNumber
    },
    null,
    2
  )
)
