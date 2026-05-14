# Backend API Evidence: BPM 报销流程后端交付

## Scope

Reuse the existing BPM dynamic form and process-definition APIs to create a real reimbursement approval flow in the running environment, instead of adding a new custom OA module.

## RED

- `rg -n "BpmOAExpense|oa_expense|bpm_oa_expense|报销" -S yudao-module-bpm\\src\\main sql\\mysql`
- Result: no existing reimbursement runtime definition, business table, or API-specific reimbursement integration was present.

## GREEN

- Active process definition:
  - key: `oa_expense`
  - active id: `oa_expense:2:6f8f51f8-4f44-11f1-8763-00155db32d8f`
- Dynamic form:
  - id: `1`
  - name: `Expense Reimbursement Form`
- Verification identities:
  - submitter: `expenseuser1`
  - leader: `expenselead1`
  - department: `Expense Verify Dept`
- Live runtime checks:
  - `POST /admin-api/bpm/process-instance/create` created instance `8d5e3e20-4f44-11f1-8912-00155db32d8f`
  - `GET /admin-api/bpm/process-instance/get?id=8d5e3e20-4f44-11f1-8912-00155db32d8f` returned status `2`
  - leader todo queue returned `total=0` after cleanup and approval completion

## Remaining Blockers

- None for the created runtime workflow.
