const fs = require('fs');
const path = require('path');

const repoRoot = path.resolve(__dirname, '..', '..', '..', '..');
const doRoot = path.join(repoRoot, 'yudao-module-erp', 'src', 'main', 'java', 'cn', 'iocoder', 'yudao', 'module', 'erp', 'dal', 'dataobject');
const schemaFiles = [
  path.join(repoRoot, 'sql', 'mysql', '20260512_erp_base_schema.sql'),
  path.join(repoRoot, 'sql', 'mysql', '20260512_erp_kingdee_purchase_order_sync.sql'),
];

const baseColumns = ['create_time', 'update_time', 'creator', 'updater', 'deleted', 'tenant_id'];

function walk(dir) {
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const fullPath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      return walk(fullPath);
    }
    return entry.isFile() && entry.name.endsWith('DO.java') ? [fullPath] : [];
  });
}

function camelToSnake(value) {
  return value.replace(/([a-z0-9])([A-Z])/g, '$1_$2').toLowerCase();
}

function parseTableName(source) {
  const match = source.match(/@TableName\s*\(\s*(?:value\s*=\s*)?"([^"]+)"/);
  return match && match[1].startsWith('erp_') ? match[1] : null;
}

function parseColumns(source) {
  const columns = [];
  const fieldPattern = /^\s*private\s+(?!static)(?:final\s+)?(?:[\w<>?,\s]+\s+)([a-zA-Z][a-zA-Z0-9_]*)\s*;/gm;
  let match;
  while ((match = fieldPattern.exec(source)) !== null) {
    columns.push(camelToSnake(match[1]));
  }
  for (const column of baseColumns) {
    if (!columns.includes(column)) {
      columns.push(column);
    }
  }
  return columns;
}

function loadSchemas() {
  return schemaFiles.map((file) => {
    if (!fs.existsSync(file)) {
      throw new Error(`Missing schema file: ${path.relative(repoRoot, file)}`);
    }
    return fs.readFileSync(file, 'utf8');
  }).join('\n');
}

function findCreateBlock(schema, table) {
  const escaped = table.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const pattern = new RegExp(`CREATE\\s+TABLE\\s+IF\\s+NOT\\s+EXISTS\\s+\`?${escaped}\`?\\s*\\(([^;]+?)\\)\\s*ENGINE`, 'ims');
  const match = schema.match(pattern);
  return match ? match[1] : null;
}

function assertNoDestructiveSql(schema) {
  const forbidden = [
    /\bDROP\s+TABLE\b/i,
    /\bTRUNCATE\s+TABLE\b/i,
    /\bDELETE\s+FROM\s+`?erp_/i,
  ];
  for (const pattern of forbidden) {
    if (pattern.test(schema)) {
      throw new Error(`Destructive SQL is not allowed for this repair: ${pattern}`);
    }
  }
}

const tableSpecs = walk(doRoot)
  .map((file) => {
    const source = fs.readFileSync(file, 'utf8');
    const table = parseTableName(source);
    return table ? { file, table, columns: parseColumns(source) } : null;
  })
  .filter(Boolean)
  .sort((a, b) => a.table.localeCompare(b.table));

const schema = loadSchemas();
assertNoDestructiveSql(schema);

const failures = [];
for (const spec of tableSpecs) {
  const block = findCreateBlock(schema, spec.table);
  if (!block) {
    failures.push(`Missing idempotent CREATE TABLE for ${spec.table} (${path.relative(repoRoot, spec.file)})`);
    continue;
  }
  for (const column of spec.columns) {
    const columnPattern = new RegExp('`' + column.replace(/[.*+?^${}()|[\]\\]/g, '\\$&') + '`\\s+', 'i');
    if (!columnPattern.test(block)) {
      failures.push(`Missing column ${spec.table}.${column}`);
    }
  }
}

if (failures.length > 0) {
  console.error(`ERP schema validation failed with ${failures.length} issue(s):`);
  for (const failure of failures) {
    console.error(`- ${failure}`);
  }
  process.exit(1);
}

console.log(`ERP schema validation passed: ${tableSpecs.length} table(s) covered by ${schemaFiles.length} schema file(s).`);
