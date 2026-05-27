import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

const repoRoot = resolve(import.meta.dirname, '..', '..', '..', '..');
const composePath = resolve(repoRoot, 'script', 'deploy', 'int-ruoyi-test', 'docker-compose.yml');
const publishPath = resolve(repoRoot, 'script', 'deploy', 'publish-int-ruoyi-to-test.ps1');

const compose = readFileSync(composePath, 'utf8');
const publish = readFileSync(publishPath, 'utf8');

const requiredComposeArgs = [
  '--dcc.signature.evidence.hmac-secret=${DCC_SIGNATURE_EVIDENCE_HMAC_SECRET}',
  '--dcc.signature.evidence.key-version=${DCC_SIGNATURE_EVIDENCE_KEY_VERSION}',
];

const requiredEnvKeys = [
  'DCC_SIGNATURE_EVIDENCE_HMAC_SECRET=',
  'DCC_SIGNATURE_EVIDENCE_KEY_VERSION=',
];

const missing = [];

for (const arg of requiredComposeArgs) {
  if (!compose.includes(arg)) {
    missing.push(`compose missing ${arg}`);
  }
}

for (const key of requiredEnvKeys) {
  if (!publish.includes(key)) {
    missing.push(`publish env missing ${key}`);
  }
}

if (/\bDCC_SIGNATURE_EVIDENCE_HMAC_SECRET=(?:changeme|placeholder|secret|test)\b/i.test(publish)) {
  missing.push('publish env uses an unsafe placeholder HMAC secret');
}

if (missing.length > 0) {
  console.error(missing.join('\n'));
  process.exit(1);
}

console.log('DCC_DEPLOY_CONFIG_PASS');
