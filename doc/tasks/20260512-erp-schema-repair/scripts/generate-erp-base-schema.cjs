const fs = require('fs');
const path = require('path');

const repoRoot = path.resolve(__dirname, '..', '..', '..', '..');
const doRoot = path.join(repoRoot, 'yudao-module-erp', 'src', 'main', 'java', 'cn', 'iocoder', 'yudao', 'module', 'erp', 'dal', 'dataobject');
const outputFile = path.join(repoRoot, 'sql', 'mysql', '20260512_erp_base_schema.sql');
const excludedTables = new Set(['erp_kingdee_purchase_order_sync_record']);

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

function parseClassName(file) {
  return path.basename(file, '.java');
}

function parseFields(source) {
  const fields = [];
  const fieldPattern = /^\s*private\s+(?!static)(?:final\s+)?([\w<>?,]+)\s+([a-zA-Z][a-zA-Z0-9_]*)\s*;/gm;
  let match;
  while ((match = fieldPattern.exec(source)) !== null) {
    fields.push({ javaType: match[1], name: match[2], column: camelToSnake(match[2]) });
  }
  return fields;
}

function sqlType(field) {
  if (field.name === 'id') {
    return 'bigint NOT NULL AUTO_INCREMENT';
  }
  switch (field.javaType) {
    case 'Long':
      return 'bigint DEFAULT NULL';
    case 'Integer':
      return 'int DEFAULT NULL';
    case 'Boolean':
      return 'bit(1) DEFAULT NULL';
    case 'BigDecimal':
      return 'decimal(24,6) DEFAULT NULL';
    case 'LocalDateTime':
      return 'datetime DEFAULT NULL';
    case 'LocalDate':
      return 'date DEFAULT NULL';
    case 'String':
      return `${stringColumnType(field.column)} DEFAULT NULL`;
    default:
      throw new Error(`Unsupported Java field type ${field.javaType} for ${field.name}`);
  }
}

function stringColumnType(column) {
  if (column === 'file_url') {
    return 'varchar(1024)';
  }
  if (column.endsWith('_url')) {
    return 'varchar(512)';
  }
  if (column === 'remark' || column === 'address') {
    return 'varchar(512)';
  }
  if (column.includes('email')) {
    return 'varchar(128)';
  }
  if (column.includes('mobile') || column.includes('phone') || column === 'telephone') {
    return 'varchar(32)';
  }
  if (column === 'no' || column.endsWith('_no') || column.endsWith('_code') || column === 'bar_code') {
    return 'varchar(64)';
  }
  if (column.includes('name') || column.includes('contact')) {
    return 'varchar(128)';
  }
  return 'varchar(255)';
}

function baseColumns() {
  return [
    '`creator` varchar(64) DEFAULT \'\'',
    '`create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP',
    '`updater` varchar(64) DEFAULT \'\'',
    '`update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP',
    '`deleted` bit(1) NOT NULL DEFAULT b\'0\'',
    '`tenant_id` bigint NOT NULL DEFAULT 0',
  ];
}

function renderTable(spec) {
  const columns = [];
  for (const field of spec.fields) {
    columns.push(`  \`${field.column}\` ${sqlType(field)}`);
  }
  for (const column of baseColumns()) {
    columns.push(`  ${column}`);
  }
  columns.push('  PRIMARY KEY (`id`)');
  columns.push(`  KEY \`idx_${spec.table}_tenant_id\` (\`tenant_id\`)`);

  return [
    `CREATE TABLE IF NOT EXISTS \`${spec.table}\` (`,
    columns.map((line, index) => `${line}${index === columns.length - 1 ? '' : ','}`).join('\n'),
    `) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='${spec.className}';`,
    '',
  ].join('\n');
}

const specs = walk(doRoot)
  .map((file) => {
    const source = fs.readFileSync(file, 'utf8');
    const table = parseTableName(source);
    if (!table || excludedTables.has(table)) {
      return null;
    }
    return {
      file,
      table,
      className: parseClassName(file),
      fields: parseFields(source),
    };
  })
  .filter(Boolean)
  .sort((a, b) => a.table.localeCompare(b.table));

for (const spec of specs) {
  if (!spec.fields.some((field) => field.name === 'id')) {
    throw new Error(`Missing id field for ${spec.table}`);
  }
}

const sql = [
  '-- ERP base schema repair for MySQL.',
  '-- Generated from yudao-module-erp DO annotations and fields.',
  '-- Safe to run repeatedly: creates missing tables only and does not delete data.',
  '',
  ...specs.map(renderTable),
].join('\n');

fs.writeFileSync(outputFile, sql, 'utf8');
console.log(`Generated ${path.relative(repoRoot, outputFile)} with ${specs.length} table(s).`);
