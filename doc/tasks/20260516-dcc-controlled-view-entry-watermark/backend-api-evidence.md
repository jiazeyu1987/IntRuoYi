# Backend API Evidence

- Feature: DCC controlled preview watermark metadata
- Endpoints:
  - `POST /dcc/controlled-files/upload-preview`
  - `GET /dcc/controlled-files/{id}/preview`
- GREEN:
  - upload-preview now returns watermark metadata
  - preview now returns `X-DCC-Preview-Watermark`
  - preview now exposes `X-DCC-Preview-Watermark` to browser JavaScript via `Access-Control-Expose-Headers`
  - pending approval preview can read `originalFileId` for authorized requester/review flows
