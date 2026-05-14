# Database Schema Evidence: BPM 报销流程后端交付

## Engine And Scope

- Engine: MySQL runtime behind the local Yudao backend
- Scope: no schema migration required for this task because the existing BPM tables already support process categories, forms, definitions, tasks, and instances.

## RED

- Initial assessment assumed a custom reimbursement table might be required.
- Repository/runtime inspection showed that the existing BPM dynamic-form path can satisfy the requested workflow without new schema objects.

## GREEN

- No DDL or migration was needed.
- The runtime process definition, form, users, and department were provisioned using existing tables and APIs only.

## Rollback And Risk

- Rollback, if desired, is operational rather than structural: remove or suspend process key `oa_expense`, delete verification users `expenseuser1` and `expenselead1`, and delete verification department `Expense Verify Dept`.
