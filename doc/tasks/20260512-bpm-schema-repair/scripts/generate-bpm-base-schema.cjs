const fs = require('fs');
const path = require('path');

const { repoRoot, schemaFile, bpmSpecs } = require('./bpm-schema-lib.cjs');

function sqlType(field) {
  if (field.name === 'id') {
    return 'bigint NOT NULL AUTO_INCREMENT';
  }
  if (field.usesJacksonTypeHandler) {
    return 'longtext';
  }
  if (field.usesLongListTypeHandler) {
    return 'varchar(1024) DEFAULT NULL';
  }
  switch (field.javaType) {
    case 'Long':
      return 'bigint DEFAULT NULL';
    case 'Integer':
      return 'int DEFAULT NULL';
    case 'Boolean':
      return 'bit(1) DEFAULT NULL';
    case 'LocalDateTime':
      return 'datetime DEFAULT NULL';
    case 'LocalDate':
      return 'date DEFAULT NULL';
    case 'String':
      return `${stringColumnType(field.column)} DEFAULT NULL`;
    default:
      return 'longtext';
  }
}

function stringColumnType(column) {
  if (
    column === 'conf' ||
    column === 'form_conf' ||
    column === 'simple_model' ||
    column === 'expression'
  ) {
    return 'longtext';
  }
  if (column.endsWith('_path') || column.endsWith('_url')) {
    return 'varchar(512)';
  }
  if (column.endsWith('_ids')) {
    return 'varchar(1024)';
  }
  if (column === 'description' || column === 'remark' || column === 'reason') {
    return 'varchar(512)';
  }
  if (column.endsWith('_id') || column.endsWith('_name') || column === 'category') {
    return 'varchar(128)';
  }
  if (column === 'event' || column === 'type' || column === 'value_type') {
    return 'varchar(64)';
  }
  if (column === 'value') {
    return 'varchar(255)';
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

const specs = bpmSpecs();
for (const spec of specs) {
  if (!spec.fields.some((field) => field.name === 'id')) {
    throw new Error(`Missing id field for ${spec.table}`);
  }
}

const sql = [
  '-- BPM base schema repair for MySQL.',
  '-- Generated from yudao-module-bpm DO annotations and fields.',
  '-- Safe to run repeatedly: creates missing tables only and does not delete data.',
  '',
  ...specs.map(renderTable),
].join('\n');

fs.writeFileSync(schemaFile, sql, 'utf8');
console.log(`Generated ${path.relative(repoRoot, schemaFile)} with ${specs.length} table(s).`);
