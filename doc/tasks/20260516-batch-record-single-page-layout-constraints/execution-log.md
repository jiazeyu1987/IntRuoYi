# Execution Log: Batch Record Single-Page Layout Constraints

BDD: generated batch-record reports should fit on one browser page -> Given a recognized batch-record table is converted into a JimuReport sheet, When the shared layout pipeline calibrates and serializes the report, Then the final report width, row heights, and font sizes should be constrained so the report can render within a single browser page view without the legacy oversized blank padding.

BDD: recognized empty cells should show a visible text placeholder -> Given a recognized cell is empty and is intended to be filled by an operator, When the report JSON is built, Then the generated cell should contain a visible text placeholder instead of an invisible blank so the form remains clearly fillable in the browser.

RED: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportJsonBuilderTest -Dsurefire.failIfNoSpecifiedTests=false test` -> FAIL, new single-page assertions expected the legacy 92-row footer padding to disappear, expected default font size `9`, expected blank recognized cells to render `请填写`, and expected constrained row-height / font limits that the old implementation did not yet provide.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordReportLayoutCalibratorTest,MesProBatchRecordReportJsonBuilderTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS after:
- removing the legacy footer-padding expansion in `MesProBatchRecordReportLayoutCalibrator`
- capping shared font size and row height in `MesProBatchRecordReportShapeRules`
- switching recognized empty-cell text to `请填写`
- keeping fully synthetic spacer rows blank
- applying placeholders to missing cells inside otherwise populated rows

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package` -> PASS, rebuilt the backend fat jar with the shared single-page constraint changes.

GREEN: live regeneration against the rebuilt runtime succeeded for representative routes:
- `A` -> `importedCount=15`, `createdCount=0`, `updatedCount=15`
- `B` -> `importedCount=15`, `createdCount=0`, `updatedCount=15`
- `C` -> `importedCount=15`, `createdCount=0`, `updatedCount=15`
- `D` -> `importedCount=15`, `createdCount=0`, `updatedCount=15`
- `F` -> `importedCount=15`, `createdCount=0`, `updatedCount=15`

GREEN: fresh clean-view screenshots were recaptured through `/jmreport/view` for `A/B/C/D/F`, and the first-page image sizes are:
- `A` -> `548 x 1638`
- `B` -> `548 x 1638`
- `C` -> `800 x 1556`
- `D` -> `728 x 1502`
- `F` -> `548 x 1638`

GREEN: visual spot checks confirmed both goals on the repaired runtime:
- the forms now stay within a single browser-page image instead of the earlier oversized long page
- recognized empty cells show a visible `请填写` placeholder for operator fill-in

ASSUMPTION: this task intentionally kept placeholder text visible only for recognized empty cells and missing cells inside otherwise populated rows, while leaving pure synthetic spacer rows blank to avoid turning structural padding into a wall of placeholders.
