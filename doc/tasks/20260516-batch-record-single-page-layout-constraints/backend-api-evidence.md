# Backend API Evidence

## Scope

- Add compact single-page layout constraints and visible editable placeholders to the local electronic batch record parser output so the recognized sheet layout carries those rules forward.

## Contract

- `MesProBatchRecordWordParser` continues returning the same `ParsedTable` list shape.
- `sheetLayoutJson` is extended with compact display constraint metadata and blank-cell placeholder metadata.

## Validation

- Recognized blank cells carry a visible placeholder marker.
- Recognized layout JSON carries compact row-height, width, and font-size constraints.
- Existing parse/session/commit behavior remains unchanged apart from the richer layout JSON payload.

BDD: generated local batch-record template layouts should carry compact single-page constraints -> Given a recognized Word table is converted into local `sheetLayoutJson`, When the parser serializes the layout, Then the JSON includes constrained row height, effective width, and font size metadata for single-page browser rendering.
BDD: recognized blank cells should carry a visible editable placeholder -> Given a recognized cell is empty, When the parser serializes local `sheetLayoutJson`, Then the cell is marked with a visible placeholder so downstream previews and fills can show a text hint.

## RED

- Pending.

## GREEN

- Pending.

## Verification

- Pending.

## Blockers

- Pending.
