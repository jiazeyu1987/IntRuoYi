# Phase 2 API Contract: Single-Template Execution

## Scope assumption

Phase 2 creates and edits execution instances for **one saved template row at a time**.

It does **not** yet build a multi-template batch bundle, signoff chain, or export package.

## Endpoints

### `POST /mes/pro/batch-record-execution/create`

Create one draft execution instance from one saved template.

Request:

```json
{
  "templateId": 2001,
  "workOrderId": 3001,
  "batchCode": "BATCH-20260513-01"
}
```

Response:

```json
{
  "id": 4001,
  "executionCode": "BRE202605130001",
  "status": 0
}
```

Rules:

- `templateId` must exist
- `workOrderId` must exist
- `batchCode` is required and must not be silently derived
- the created execution stores a snapshot of the template layout and metadata

### `GET /mes/pro/batch-record-execution/page`

Request query:

- `pageNo`
- `pageSize`
- `templateId` optional
- `workOrderId` optional
- `batchCode` optional
- `status` optional

Response item:

```json
{
  "id": 4001,
  "executionCode": "BRE202605130001",
  "templateId": 2001,
  "templateCode": "BRI20260513195244557-001",
  "templateName": "产品信息",
  "workOrderId": 3001,
  "workOrderCode": "MO-20260513-001",
  "batchCode": "BATCH-20260513-01",
  "status": 0,
  "createTime": "2026-05-13 20:10:00",
  "updateTime": "2026-05-13 20:12:00"
}
```

### `GET /mes/pro/batch-record-execution/get?id=4001`

Response:

```json
{
  "id": 4001,
  "executionCode": "BRE202605130001",
  "templateId": 2001,
  "templateCode": "BRI20260513195244557-001",
  "templateName": "产品信息",
  "workOrderId": 3001,
  "workOrderCode": "MO-20260513-001",
  "batchCode": "BATCH-20260513-01",
  "status": 0,
  "sheetLayoutJson": "{...template snapshot...}",
  "metaJson": "{...template snapshot meta...}",
  "cellValues": [
    {
      "rowIndex": 1,
      "columnIndex": 1,
      "value": "球囊扩张压力泵"
    },
    {
      "rowIndex": 2,
      "columnIndex": 1,
      "value": "BATCH-20260513-01"
    }
  ],
  "remark": "draft note"
}
```

### `PUT /mes/pro/batch-record-execution/save-draft`

Request:

```json
{
  "id": 4001,
  "cellValues": [
    {
      "rowIndex": 2,
      "columnIndex": 1,
      "value": "BATCH-20260513-01"
    },
    {
      "rowIndex": 2,
      "columnIndex": 3,
      "value": "120"
    }
  ],
  "remark": "draft note"
}
```

Response:

```json
true
```

Rules:

- only draft executions can be saved
- the request replaces the current execution cell-value set for that execution

### `PUT /mes/pro/batch-record-execution/submit`

Request:

```json
{
  "id": 4001
}
```

Response:

```json
true
```

Rules:

- only draft executions can be submitted
- submit changes status from `0=draft` to `1=submitted`
- after submit, `save-draft` must fail fast
