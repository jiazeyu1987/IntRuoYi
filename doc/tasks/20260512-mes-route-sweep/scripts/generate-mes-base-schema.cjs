const fs = require('fs');
const path = require('path');

const { repoRoot, schemaFile, mesSpecs } = require('./mes-schema-lib.cjs');

function sqlType(field) {
  if (field.name === 'id') {
    return 'bigint NOT NULL AUTO_INCREMENT';
  }
  if (field.usesIntegerListTypeHandler || field.javaType.startsWith('List<')) {
    return 'varchar(1024) DEFAULT NULL';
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
  if (
    column === 'types' ||
    column.endsWith('_ids') ||
    column.endsWith('_id_list') ||
    column.includes('json')
  ) {
    return 'varchar(1024)';
  }
  if (
    column === 'content' ||
    column.endsWith('_content') ||
    column === 'description' ||
    column === 'remark' ||
    column.endsWith('_remark') ||
    column === 'reason' ||
    column === 'specification' ||
    column.includes('address')
  ) {
    return 'varchar(512)';
  }
  if (column.endsWith('_path') || column.endsWith('_url')) {
    return 'varchar(512)';
  }
  if (column.includes('mobile') || column.includes('phone') || column === 'telephone') {
    return 'varchar(32)';
  }
  if (
    column === 'code' ||
    column.endsWith('_code') ||
    column.endsWith('_no') ||
    column === 'no' ||
    column.includes('barcode') ||
    column.includes('batch_code') ||
    column.includes('lot_number')
  ) {
    return 'varchar(64)';
  }
  if (column.includes('name') || column === 'brand' || column === 'channel') {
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

const specs = mesSpecs();
for (const spec of specs) {
  if (!spec.fields.some((field) => field.name === 'id')) {
    throw new Error(`Missing id field for ${spec.table}`);
  }
}

const sql = [
  '-- MES base schema repair for MySQL.',
  '-- Generated from yudao-module-mes DO annotations and fields.',
  '-- Safe to run repeatedly: creates missing tables only and does not delete data.',
  '',
  ...specs.map(renderTable),
].join('\n');

fs.writeFileSync(schemaFile, sql, 'utf8');
console.log(`Generated ${path.relative(repoRoot, schemaFile)} with ${specs.length} table(s).`);
