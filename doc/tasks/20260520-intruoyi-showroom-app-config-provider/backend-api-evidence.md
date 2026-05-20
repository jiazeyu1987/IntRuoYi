# Backend API Evidence: IntRuoyi Showroom App Config Provider

## Scope

- Public endpoint: `GET /showroom/display/app-config`
- Owned runtime aggregation:
  - company live revision
  - hall list and ordered hall-product mappings
  - product live revisions
  - published preview assets
  - published ZH/EN narration text and audio URLs

## API Contract

- Response shape is frozen in [app-config-contract.json](D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\doc\tasks\20260520-intruoyi-showroom-app-config-provider\app-config-contract.json).
- Runtime payload shape:
  - `company`
  - `showrooms[]`
  - `showrooms[].products[]`

## Data Contract

- `company.name` -> `showroom_company.display_name`
- `company.homeImageUrl` -> latest published `showroom_preview_asset_version` for `COMPANY`
- `company.subtitleZh/audioZhUrl` -> latest published `showroom_narration_version` for `COMPANY + PUBLIC + ZH`
- `company.subtitleEn/audioEnUrl` -> latest published `showroom_narration_version` for `COMPANY + PUBLIC + EN`
- `showrooms[]` -> ordered `showroom_hall`
- `showrooms[].products[]` -> ordered by `showroom_hall_product.display_order`
- product fields -> live `showroom_product_revision`
- preview URLs -> `fileUrl(...)` built from infra file records

## Auth And Access

- Endpoint is exposed from the public display controller under `/showroom/display/app-config`.
- Only frontstage-required public fields are returned.

## Validation And Fail-Fast Rules

- Missing live company revision -> fail
- Missing published company preview asset -> fail
- Missing published company ZH/EN narration or audio -> fail
- Missing hall preview asset -> fail
- Missing hall product mappings -> fail
- Missing live product revision -> fail
- Missing published product preview asset -> fail
- Missing published product ZH/EN narration or audio -> fail
- Live narration / preview asset source revision mismatch with the live company or product revision -> fail
- No fallback to product `cover_image` inside `app-config`

## Required Dependencies

- Existing showroom persistent content service
- Existing preview asset mapper / file mapper
- Existing persistent narration service
- Existing showroom real tables and live data

## BDD

- BDD: app-config aggregates frontstage showroom data -> Given showroom company, hall, product, preview asset, and narration data exist in IntRuoyi / When Website requests the showroom app-config endpoint / Then the backend must return a single payload with company, hall, product, bilingual text, and bilingual audio URLs.
- BDD: app-config fails fast on missing live prerequisites -> Given required live company, product, narration, or preview data is missing / When the app-config endpoint is requested / Then the backend must return an explicit failure instead of fake defaults.
- BDD: app-config contract freeze -> Given Website consumer tests already target `company + showrooms[].products[]` / When IntRuoyi freezes the backend payload / Then both repos must share the same stable JSON contract without runtime fallback.

## TDD Evidence

- RED: `mvn -pl yudao-module-showroom "-Dtest=ShowroomHttpApiIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> FAIL, `ShowroomDisplayController.AppConfigPayload` and `getAppConfig()` were missing.
- GREEN: `mvn -pl yudao-module-showroom "-Dtest=ShowroomHttpApiIntegrationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test` -> PASS

## Contract And Integration Verification

- `ShowroomHttpApiIntegrationTest.appConfigShouldAggregateCompanyHallProductAndBilingualMedia`
- `ShowroomHttpApiIntegrationTest.appConfigShouldFailFastWhenLiveProductPreviewAssetIsMissingInsteadOfFallingBackToCoverImage`

## Observability Touchpoints

- Fail-fast errors remain explicit `IllegalStateException` messages with showroom-specific prefixes.
- File URL generation stays centralized in `ShowroomApiRuntime.fileUrl(...)`.

## Blockers

- Cross-repo browser integration with `D:\ProjectPackage\Website` is pending the Website consumer task and was not executed from this repository.
