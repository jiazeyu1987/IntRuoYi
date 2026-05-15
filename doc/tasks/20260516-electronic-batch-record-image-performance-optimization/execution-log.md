BDD: the exact screenshot remains the benchmark input -> Given this task is an optimization pass, When experiments run, Then they must use the exact screenshot file `C:\Users\BJB110\AppData\Local\Temp\ScreenShot_2026-05-15_170551_614.png` so elapsed-time comparisons stay meaningful.

BDD: a faster configuration must still return structured JSON -> Given a candidate model or prompt change is tested, When `Codex CLI` finishes, Then the result must still satisfy the existing output schema instead of trading away structural validity for speed.

BDD: backend defaults change only when an experiment is measurably better -> Given multiple `Codex CLI` configurations are compared, When one option is both faster and structurally valid, Then only that option should be promoted into the backend parser configuration.

RED: temp-dir baseline without repo `-C` and without `--ephemeral` -> PASS for structural validity but slow, the exact screenshot returned a valid `item.completed` JSON payload after about `313537 ms`, so the baseline remained materially slower than necessary.

RED: temp-dir run with repo-root `-C D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro` -> FAIL, the process exited after about `178121 ms` without any final `agent_message` or `turn.completed`, and stderr showed unexpected repo-task/tool errors instead of a structured image-recognition result.

GREEN: temp-dir run with `--ephemeral` and no repo `-C` -> PASS, the exact screenshot returned a valid structured JSON payload after about `210810 ms` with `confidence=0.78`, improving the baseline by about `102727 ms`.

GREEN: `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-module-mes -am -Dtest=MesProBatchRecordCodexCliImageParserTest,MesProBatchRecordReportControllerTest,MesProBatchRecordReportServiceImplDbTest -Dsurefire.failIfNoSpecifiedTests=false test` -> PASS, `Tests run: 15, Failures: 0, Errors: 0, Skipped: 0`.
