# Backend API Evidence

## Scope

- Improve the local batch-record template recognition output so it preserves merged cell structure that currently diverges from the target image.

## Contract

- The local parser still returns the same `ParsedTable` list shape.
- `sheetLayoutJson.rows[].cells[]` should now contain real `rowSpan` / `colSpan` values when the Word source contains merged cells.

## Validation

- Parser tests must prove merged horizontal and vertical spans are preserved.
- The live frontend preview should consume the richer layout JSON without breaking import flow.

BDD: local parser should preserve merged table structure -> Given the source Word table contains merged header or section cells, When the local parser serializes `sheetLayoutJson`, Then the JSON should preserve the corresponding `rowSpan` and `colSpan`.
BDD: local parser output should better match the target rough-wash image -> Given the rough-wash source document is parsed, When the preview renders the local layout JSON, Then major merged regions from the image are preserved instead of being flattened into repeated 1x1 cells.

## RED

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Result: FAIL before implementation
- Expected reason: the old local parser flattened Word merged cells into repeated 1x1 cells, so merged header/section structure from the source image was lost.

## GREEN

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Result: PASS
- Evidence:
  - `MesProBatchRecordWordParserTest` now proves horizontal `colSpan=4` and vertical `rowSpan=3` are preserved for a merged sample table.
  - `MesProBatchRecordTemplateServiceImplTest` still passes, proving local parse/commit flow remains compatible with the richer layout JSON.

## Verification

- Direct compare result against the target rough-wash image:
  - Fixed: merged title row is now preserved instead of split into 1x1 cells.
  - Fixed: tall left-side section cells now carry real `rowSpan` values instead of being flattened.
  - Remaining by design: the top standalone product-info table is still a separate recognized template, not merged into the rough-wash template.

## Blockers

- None for the backend-owned scope after implementation.
