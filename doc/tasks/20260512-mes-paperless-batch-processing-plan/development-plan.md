# MES Paperless Batch Processing Development Plan

> **For agentic workers:** REQUIRED SUB-SKILL: use `superpowers:subagent-driven-development` or `superpowers:executing-plans` task-by-task.

**Goal:** migrate IntBatchRecord-style batch-processing capability into `IntRuoyi` so batch production can run paperlessly from document intake to execution, signoff, audit, and export.

**Architecture:** split the solution into two tracks. Track A reuses existing `MES` and `BPM` forms for structured documents that can be mapped to current business objects. Track B adds a new `MES` electronic batch-record subdomain for layout-preserving production records that require template parsing, execution pages, signatures, review, traceability, and export packaging.

**Tech Stack:** `yudao-module-mes`, `yudao-module-bpm`, existing `yudao-module-infra` file storage, Vue 3 admin pages, existing permission/menu patterns, and the current MyBatis-based service layout.

---

## 1. Problem Statement

The current `IntRuoyi` system already supports:

- editable BPM dynamic forms
- structured MES business forms with create/update/save behavior
- process variables and approval tasks
- file upload and storage

It does not yet provide a layout-preserving electronic batch-record workspace for multi-table production records with signoff, review, traceability, and export.

The PP pressure pump production record sample proves the gap:

- it is a multi-table `.doc` production record
- it contains product information plus multiple operation tables
- it includes operator, reviewer, and inspection text fields
- it is not a simple approval form

This makes it a proper pilot for a new `MES` electronic batch-record subdomain.

## 2. Reuse Matrix

### Reusable as-is

- `MES` work orders, routes, tasks, cards, process content, production calendars, and batch traceability
- `MES` quality templates and QC execution forms
- `BPM` dynamic forms for approval-oriented structured documents
- `BPM` process instance variables and task approval payloads
- `Infra` file upload, file config, and storage

### Reusable with mapping

- product information blocks -> work order / batch / item master data
- SOP / SIP style fields -> existing MES process content or product instruction forms
- standard inspection items -> QC templates or inspection records
- approval-related fields -> BPM process form variables

### New capability required

- layout-preserving batch-record template parsing
- template versioning and preview
- execution-instance workspace
- operator/reviewer/signature workflow
- deviation/release/export package chain
- traceability from work order or batch to record bundle

## 3. Pilot Sample

The first pilot sample is:

`C:\Users\BJB110\Desktop\2\2\RE-PP-ID-01（A 1）球囊扩张压力泵生产记录(1).doc`

Observed structure:

- table count: `10`
- table 1: product information
- tables 2 to 10: operation records for different production steps
- common fields: production batch, product spec, production basis, pre-check, check requirement, result, operator/date, reviewer/date

Conclusion:

This sample must be treated as a batch-record template, not as a generic BPM form.

## 4. Target Architecture

### 4.1 Entry model

Primary entry:

- `MES > 生产管理 > 电子批记录`

Secondary entry points:

- production work order detail
- flow card / production task detail
- batch traceability detail

### 4.2 Backend module boundary

New backend package namespace under `yudao-module-mes`:

- `controller.admin.pro.batchrecord`
- `service.pro.batchrecord`
- `dal.dataobject.pro.batchrecord`
- `dal.mysql.pro.batchrecord`

### 4.3 Data model layers

Layer 1, intake:

- document metadata
- source file reference
- parsing status
- unresolved items

Layer 2, template:

- template code
- template version
- table layout
- operation sections
- field mapping

Layer 3, execution:

- work order id
- batch code
- template id
- filled values
- operation progress
- signoff status

Layer 4, evidence:

- operator history
- reviewer history
- signature history
- deviation history
- export package history

### 4.4 Frontend model

New frontend workspace:

- template list
- template preview
- execution list
- execution editor
- signature/review drawer
- export result panel

The workspace should follow the existing IntPP production-order-list style and remain utilitarian, dense, and work-focused.

## 5. Delivery Phases

### Phase 1: Scope freeze and classification

Output:

- document classification matrix
- reusable capability matrix
- pilot sample table map
- first rollout boundary

Exit criteria:

- every incoming sample can be assigned to Track A or Track B
- the pilot sample is explicitly assigned to Track B

### Phase 2: Structured reuse

Output:

- reuse existing MES/BPM forms for structured documents
- map direct fields into existing business objects
- preserve edit/save/submit behavior

Exit criteria:

- at least one structured sample can be saved into an existing current-system form without building the new batch-record workspace

### Phase 3: Electronic batch-record template import

Output:

- template parsing
- template persistence
- versioning
- preview
- table-to-section mapping

Exit criteria:

- the pilot `.doc` can be parsed into reusable table data
- the template can be stored in the new MES batch-record subdomain

### Phase 4: Execution workspace

Output:

- work order / batch binding
- page-by-page fill
- partial save
- reopen/edit
- submit

Exit criteria:

- a batch record can be created from a work order and batch
- at least one operation page can be saved and reopened

### Phase 5: Signoff and review chain

Output:

- operator signoff
- reviewer signoff
- review comments
- status transitions

Exit criteria:

- signoff state is visible on the execution page
- the record cannot bypass required review states

### Phase 6: Traceability, deviation, and export

Output:

- batch trace link
- deviation handling
- release package
- export bundle
- audit trail

Exit criteria:

- one batch can be traced from work order to final export package

## 6. Verification Plan

Static verification:

- compare the sample document against the reuse matrix
- confirm BPM/MES reuse coverage
- confirm the new batch-record boundary is isolated from infra-only file handling

Implementation verification:

- import the pilot document
- create one template
- create one execution instance
- save partial data
- complete signoff
- export the record bundle

Release gate:

- scanning/OCR support must be added only if required by later samples and must not be silently assumed
- if a required precondition is missing, fail fast and report it explicitly

## 7. Risks and Open Questions

- Whether the first release needs OCR for scanned PDFs
- Whether the pilot sample should be normalized into one execution template or multiple operation templates
- Whether signoff needs to integrate with the existing BPM approval center or remain local to the MES batch-record subdomain
- Whether export must be PDF-only or include an archive package with source file, template JSON, and audit trail

## 8. Recommended First Build Slice

The first build slice should be:

1. one pilot template import
2. one execution instance bound to a work order and batch
3. one editable operation page
4. one signoff step
5. one export result

This is the smallest slice that proves the paperless batch-processing direction without pretending the entire batch-record system is already done.
