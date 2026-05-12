BDD: paperless batch processing plan separates reuse from new batch-record work -> Given the current `IntRuoyi` MES/BPM capabilities and the PP pressure pump production record sample, When the plan is written, Then reusable forms, new paperless batch-record work, rollout phases, and verification gates are all assigned explicitly.

RED: current code inspection and sample analysis -> FAIL, `IntRuoyi` has editable BPM dynamic forms and MES business forms, but no dedicated electronic batch-record execution workspace or layout-preserving batch-record editor.

GREEN: static capability review and sample parsing summary -> PASS, the pressure pump production record sample is a multi-table batch record suitable for a new MES electronic batch-record subdomain, while simpler structured forms can reuse existing BPM/MES entry points.

GREEN: plan draft written -> PASS

GREEN: `git diff --check` on `ruoyi-vue-pro` -> PASS for the new task documents; unrelated branch work remains outside this task scope and was not staged.

GREEN: backend plan relocation -> PASS, the canonical plan document now lives at `pichuli/mes-paperless-batch-processing/backend-development-plan.md` while task-policy evidence remains under `doc/tasks/20260512-mes-paperless-batch-processing-plan/`.
