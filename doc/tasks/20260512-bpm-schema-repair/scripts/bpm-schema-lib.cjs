const fs = require('fs');
const path = require('path');

const repoRoot = path.resolve(__dirname, '..', '..', '..', '..');
const doRoot = path.join(
  repoRoot,
  'yudao-module-bpm',
  'src',
  'main',
  'java',
  'cn',
  'iocoder',
  'yudao',
  'module',
  'bpm',
  'dal',
  'dataobject'
);
const schemaFile = path.join(repoRoot, 'sql', 'mysql', '20260512_bpm_base_schema.sql');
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
  return match && match[1].startsWith('bpm_') ? match[1] : null;
}

function parseClassName(file) {
  return path.basename(file, '.java');
}

function parseFields(source) {
  const fields = [];
  const fieldPattern =
    /((?:\s*@.*\n)*)\s*private\s+(?!static)(?:final\s+)?([\w<>?,.\s]+?)\s+([a-zA-Z][a-zA-Z0-9_]*)\s*;/gm;
  let match;
  while ((match = fieldPattern.exec(source)) !== null) {
    const annotations = match[1] || '';
    fields.push({
      annotations,
      javaType: match[2].replace(/\s+/g, ' ').trim(),
      name: match[3],
      column: camelToSnake(match[3]),
      usesJacksonTypeHandler: annotations.includes('JacksonTypeHandler'),
      usesLongListTypeHandler: annotations.includes('LongListTypeHandler'),
    });
  }
  return fields;
}

function bpmSpecs() {
  return walk(doRoot)
    .map((file) => {
      const source = fs.readFileSync(file, 'utf8');
      const table = parseTableName(source);
      if (!table) {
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
}

function expectedColumns(spec) {
  const columns = spec.fields.map((field) => field.column);
  for (const column of baseColumns) {
    if (!columns.includes(column)) {
      columns.push(column);
    }
  }
  return columns;
}

function assertNoDestructiveSql(schema) {
  const forbidden = [
    /\bDROP\s+TABLE\b/i,
    /\bTRUNCATE\s+TABLE\b/i,
    /\bDELETE\s+FROM\s+`?bpm_/i,
  ];
  for (const pattern of forbidden) {
    if (pattern.test(schema)) {
      throw new Error(`Destructive SQL is not allowed for this repair: ${pattern}`);
    }
  }
}

function findCreateBlock(schema, table) {
  const escaped = table.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const pattern = new RegExp(
    `CREATE\\s+TABLE\\s+IF\\s+NOT\\s+EXISTS\\s+\`?${escaped}\`?\\s*\\(([^;]+?)\\)\\s*ENGINE`,
    'ims'
  );
  const match = schema.match(pattern);
  return match ? match[1] : null;
}

module.exports = {
  repoRoot,
  doRoot,
  schemaFile,
  baseColumns,
  bpmSpecs,
  expectedColumns,
  assertNoDestructiveSql,
  findCreateBlock,
};
