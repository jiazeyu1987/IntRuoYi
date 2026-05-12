const fs = require('fs');
const path = require('path');

const {
  repoRoot,
  schemaFile,
  bpmSpecs,
  expectedColumns,
  assertNoDestructiveSql,
  findCreateBlock,
} = require('./bpm-schema-lib.cjs');

if (!fs.existsSync(schemaFile)) {
  console.error(`Missing schema file: ${path.relative(repoRoot, schemaFile)}`);
  process.exit(1);
}

const schema = fs.readFileSync(schemaFile, 'utf8');
assertNoDestructiveSql(schema);

const failures = [];
for (const spec of bpmSpecs()) {
  const block = findCreateBlock(schema, spec.table);
  if (!block) {
    failures.push(`Missing idempotent CREATE TABLE for ${spec.table} (${path.relative(repoRoot, spec.file)})`);
    continue;
  }
  for (const column of expectedColumns(spec)) {
    const columnPattern = new RegExp('`' + column.replace(/[.*+?^${}()|[\]\\]/g, '\\$&') + '`\\s+', 'i');
    if (!columnPattern.test(block)) {
      failures.push(`Missing column ${spec.table}.${column}`);
    }
  }
}

if (failures.length > 0) {
  console.error(`BPM schema validation failed with ${failures.length} issue(s):`);
  for (const failure of failures) {
    console.error(`- ${failure}`);
  }
  process.exit(1);
}

console.log(
  `BPM schema validation passed: ${bpmSpecs().length} table(s) covered by ${path.relative(repoRoot, schemaFile)}.`
);
