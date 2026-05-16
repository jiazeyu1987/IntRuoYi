# Backend API Evidence

## Scope

- Extend local batch-record template parser output with compact display constraints and blank-cell placeholder metadata.

## Contract

- `MesProBatchRecordWordParser` still returns the same `ParsedTable` list.
- `sheetLayoutJson` gains a `displayConstraints` root object and blank-cell placeholder fields.

## Validation

- The local parser emits constrained width/height/font-size metadata.
- Blank local cells carry placeholder metadata.
- The main backend code compiles successfully.
- The live electronic batch record import page can consume the richer layout JSON.

BDD: local template parser should emit compact single-page constraints -> Given a Word table is recognized into local `sheetLayoutJson`, When the parser serializes the layout, Then the JSON carries constrained row height, effective width, and font size metadata for compact browser rendering.
BDD: local template parser should mark blank cells with a visible placeholder -> Given a recognized local template cell is empty, When the parser serializes `sheetLayoutJson`, Then the cell remains text-empty but carries visible placeholder metadata indicating the field is fillable.

## RED

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -Dtest=MesProBatchRecordWordParserTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Result: FAIL before implementation
- Expected reason: parser assertions for `displayConstraints` and blank-cell placeholder metadata were not yet satisfied by the old local `sheetLayoutJson`.

## GREEN

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -Dtest=MesProBatchRecordWordParserTest,MesProBatchRecordTemplateServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`
- Result: PASS
- Evidence:
  - `MesProBatchRecordWordParserTest` now confirms `displayConstraints` and blank editable placeholders exist in local `sheetLayoutJson`.
  - `MesProBatchRecordTemplateServiceImplTest` still passes, proving the local parse/commit session flow remains compatible.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -DskipTests package`
- Result: PASS
- Evidence:
  - rebuilt backend jar for the live runtime that powers the frontend import page

## Verification

- Focused backend unit tests passed.
- Main server jar rebuild passed.
- The live frontend real-DOC verification later consumed the richer local layout JSON successfully.

## Blockers

- None for the backend-owned scope after implementation.
