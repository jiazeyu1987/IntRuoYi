# Phase 1 API Contract: MES Batch Record Template Import

## Phase 1 Scope

This contract is locked before implementation.

Phase 1 includes:

- import button
- `.doc/.docx` upload
- parse preview
- save selected templates
- template list
- template base-information update
- template delete

Phase 1 excludes:

- execution instances
- signoff
- review
- release
- export bundle

## Endpoint 1: Parse import preview

`POST /mes/pro/batch-record-template/import/parse`

Request:

- `multipart/form-data`
- field: `file`

Response body:

```json
{
  "importId": 1001,
  "importNo": "BRI202605130001",
  "sourceFileName": "RE-PP-ID-01.doc",
  "sourceExtension": ".doc",
  "tableCount": 3,
  "candidates": [
    {
      "id": null,
      "templateCode": "BR-PP-001",
      "templateName": "产品信息",
      "importId": 1001,
      "sort": 1,
      "status": 0,
      "processId": null,
      "processName": null,
      "productName": "球囊扩张压力泵",
      "sourceTableIndex": 1,
      "tableTitle": "产品信息",
      "rowCount": 46,
      "columnCount": 10,
      "sheetLayoutJson": "{}",
      "metaJson": "{}"
    }
  ]
}
```

Rules:

- parse preview does not create official template rows
- parse must support the pilot `.doc` sample without manual pre-conversion
- on the current verified pilot sample, the system returns `3` candidate templates

## Endpoint 2: Commit selected templates

`POST /mes/pro/batch-record-template/import/commit`

Request body:

```json
{
  "importId": 1001,
  "selectedTableIndexes": [1, 2]
}
```

Response body:

```json
{
  "createdIds": [2001, 2002],
  "createdCount": 2
}
```

Rules:

- only selected source-table indexes are persisted
- template code and template name defaults come from the parse result

## Endpoint 3: Template page

`GET /mes/pro/batch-record-template/page`

Query:

- `pageNo`
- `pageSize`
- `templateCode`
- `templateName`
- `status`
- `processId`
- `importId`

Response rows:

- `id`
- `templateCode`
- `templateName`
- `importId`
- `sort`
- `status`
- `processId`
- `processName`
- `productName`
- `sourceTableIndex`
- `tableTitle`
- `remark`
- `createTime`

## Endpoint 4: Template detail

`GET /mes/pro/batch-record-template/get?id=2001`

Response:

- all page-row fields
- `sheetLayoutJson`
- `metaJson`

## Endpoint 5: Template update

`PUT /mes/pro/batch-record-template/update`

Request body:

```json
{
  "id": 2001,
  "templateCode": "BR-PP-001",
  "templateName": "产品信息",
  "sort": 1,
  "status": 1,
  "processId": 3001,
  "remark": "updated"
}
```

Rule:

- Phase 1 updates base information only
- allowed update fields are `templateCode`, `templateName`, `sort`, `status`, `processId`, `productName`, and `remark`

## Endpoint 6: Template delete

`DELETE /mes/pro/batch-record-template/delete?id=2001`

## Shared Contract Notes

- parser output structure is normalized by top-level table
- `.doc` and `.docx` use the same preview response shape
- frontend preview modal must consume `candidates[]` exactly as returned by the parse endpoint
