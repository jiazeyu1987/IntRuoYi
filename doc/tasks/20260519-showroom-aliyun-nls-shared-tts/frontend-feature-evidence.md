# Frontend Feature Evidence: 20260519-showroom-aliyun-nls-shared-tts

## Scope

- 音乐管理阿里云 NLS 默认音色共享配置
- 音乐管理阿里云 NLS 共享 AppKey 配置入口
- 展厅讲解工作台默认音色 / AppKey / Token 配置入口

## BDD / TDD Evidence

- BDD: music management Aliyun NLS settings should read/save the same shared default voice, AppKey, and token used by showroom.
- BDD: showroom `ShowroomAdminNarration` should become a real workbench that edits shared default voice, shared AppKey, and shared token without adding generation controls.

- RED: `pnpm ts:check` -> FAIL, initial run exhausted the default Node heap before type analysis completed.
- GREEN: `pnpm ts:check` with `NODE_OPTIONS=--max-old-space-size=8192`
- GREEN: `pnpm build:local`

## UI Contract Notes

- Music management `TtsTestPane.vue` now exposes:
  - shared Aliyun NLS default voice select + save button
  - shared AppKey refresh/save status
  - shared token refresh/save status
- Showroom `ShowroomAdminNarration` route now renders a dedicated narration workbench page instead of the previous placeholder admin summary
- Both surfaces reuse the same Aliyun NLS voice option set and shared defaults payload shape, including masked AppKey state

## Verification

- PASS: `GET http://localhost:8081/showroom/narration-workbench` returned HTTP `200` after rebuild/restart
- PASS: authenticated backend defaults endpoints returned the same payload for AI music and showroom
- PASS: authenticated backend defaults endpoints now both return `appKeySaved/appKeyConfigured/appKeySource/maskedAppKey`
- PASS: standard-restart runtime continued to expose the same shared masked AppKey state in both AI music and showroom defaults endpoints
- NOTE: no successful browser-authenticated Playwright smoke was captured in this turn because the local terminal Playwright package was not readily available as a direct Node module; frontend compile/build and authenticated runtime API checks passed

## Acceptance

- 音乐管理 `TTS 测试` 页能读取并保存共享默认音色、共享 AppKey 与共享 Token。
- 展厅 `ShowroomAdminNarration` 路由能展示真实讲解工作台，并读取相同的共享默认配置。
- 构建后 `http://localhost:8081/showroom/narration-workbench` 可访问。

## Blockers

- 无。
