# Backend API Evidence: 20260519-showroom-aliyun-nls-shared-tts

## Scope

- AI shared Aliyun NLS defaults
- Showroom narration audio generation adapter
- Infra file persistence helper for server-side generated audio
- Shared Aliyun NLS AppKey save/read/resolve path

## BDD / TDD Evidence

- BDD: shared Aliyun NLS defaults must be reusable across AI music and showroom narration.
- BDD: shared Aliyun NLS AppKey must be reusable across AI music and showroom narration, and still work after a standard restart.
- BDD: showroom `generate-audio` must use shared Aliyun NLS defaults, store audio in `infra_file`, and return `audioFileId/audioDurationSeconds/voice`.
- BDD: non-WAV output, missing token/appkey/voice, unsupported voice, and file persistence failure must fail fast without fallback.

- RED: `mvn -pl yudao-module-ai "-Dtest=AiTtsServiceImplTest,AiTtsAliyunNlsCredentialServiceTest" test`
- RED: `mvn -pl yudao-module-infra "-Dtest=FileServiceImplTest" test`
- RED: `mvn -pl yudao-module-showroom "-Dtest=ShowroomAliyunNlsAudioGenerationAdapterTest,ShowroomPersistentNarrationServiceTest,ShowroomHttpApiIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`

- GREEN: `mvn -pl yudao-module-ai "-Dtest=AiTtsServiceImplTest,AiTtsAliyunNlsCredentialServiceTest" test`
- GREEN: `mvn -pl yudao-module-infra "-Dtest=FileServiceImplTest" test`
- GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomAliyunNlsAudioGenerationAdapterTest,ShowroomPersistentNarrationServiceTest,ShowroomHttpApiIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`
- GREEN: `mvn -pl yudao-module-showroom -am "-Dtest=ShowroomAliyunNlsAudioGenerationAdapterTest,ShowroomPersistentNarrationServiceTest,ShowroomHttpApiIntegrationTest,AliyunNlsTtsSynthesizerTest,AiTtsServiceImplTest,AiTtsAliyunNlsCredentialServiceTest" "-Dsurefire.failIfNoSpecifiedTests=false" test`

## Changed Contracts

- AI shared defaults:
  - added shared default voice config key `yudao.ai.tts.aliyun-nls.voice`
  - added shared AppKey config key `yudao.ai.tts.aliyun-nls.appkey`
  - added AI defaults read/save endpoints for shared Aliyun NLS voice and AppKey
- Infra file service:
  - added server-side helper to persist bytes and return `audioFileId`
- Showroom admin:
  - added `GET /showroom/narration/tts-defaults`
  - added `PUT /showroom/narration/tts-default-voice`
  - added `PUT /showroom/narration/tts-default-appkey`
  - added `PUT /showroom/narration/tts-default-token`
- Showroom narration:
  - registered production `ShowroomAliyunNlsAudioGenerationAdapter`
  - `generate-audio` now uses shared Aliyun NLS defaults and returns persisted voice metadata

## Verification

- PASS: authenticated runtime `GET /admin-api/showroom/narration/tts-defaults` on `48081`
- PASS: authenticated runtime `GET /admin-api/ai/tts-test/aliyun-nls-defaults` on `48081`
- PASS: `mvn -pl yudao-server -am -DskipTests package`
- PASS: `cmd /c restart-ruoyi.bat`
- PASS: authenticated real `PUT /admin-api/ai/tts-test/aliyun-nls-appkey` saved shared AppKey
- PASS: authenticated real defaults reads from AI music and showroom both returned `appKeySource=saved`
- PASS: after shared AppKey save, authenticated real `POST /admin-api/ai/tts-test/generate` with `provider=aliyun_nls` returned `audio/wav`
- PASS: after shared AppKey save, authenticated real `POST /admin-api/showroom/narration/generate-audio` returned `code=0` and persisted audio metadata
- PASS: after standard restart with no runtime appkey injection, authenticated real `POST /admin-api/ai/tts-test/generate` still returned `audio/wav`
- PASS: after the same standard restart, authenticated real `POST /admin-api/showroom/narration/generate-audio` still returned `code=0` and persisted `audioFileId=2275`, `voice=xiaoyun`, `audioDurationSeconds=22`
- PASS: final standard-restart verification still returned shared defaults with `appKeySaved=true` and both AI music plus showroom generation succeeded again

## Validation

- `python C:\Users\BJB110\.codex\skills\backend-api-delivery\scripts\validate_backend_api.py --evidence D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260519-showroom-aliyun-nls-shared-tts\backend-api-evidence.md`

## Blockers

- 无。
