# Request Analysis

## Summary

Create complete task documentation for the eDHR archive WORM database gate slice under `doc/tasks/20260528-edhr-archive-worm-guard`.

## Hard Constraints

- Edit only documentation in this task directory.
- Do not modify production code.
- Do not modify SQL.
- Do not modify test code.
- Do not claim tests were run.
- Use BDD Given/When/Then.
- Make strict TDD order explicit.
- Keep status as `ready_for_execution` or equivalent.

## Required Behavior To Plan

- `mes_pro_batch_record_execution_archive_event`: append-only; UPDATE/DELETE rejected by database.
- `mes_pro_batch_record_execution_archive`: if `OLD.archive_status = 'SEALED'`, UPDATE/DELETE rejected by database.
- Non-SEALED rows: existing necessary service-layer changes remain allowed.
- Migration: fail-fast check for required table existence; no mock, fallback, silent skip, or data deletion.
- Verifier: real database behavior using only test tenant/test rows or transaction cleanup.

## Current Baseline

- DomainTrace snapshot/item append-only guards already exist.
- Archive schema exists.
- Archive WORM guards are pending.

## Non-Goals

- API shape changes.
- UI changes.
- Historical data rewrite.
- Mock verifier.
- Production tenant test data mutation.
