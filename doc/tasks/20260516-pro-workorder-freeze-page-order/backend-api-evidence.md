# Backend API Evidence: 生产工单冻结分页排序支持

## Scope

- `MesProWorkOrderMapper.selectPage` 排序规则调整
- 对应数据库测试与联动验证

## RED / GREEN

- RED:
  - Real frontend page 1 still showed only frozen work orders before the backend order fix.
  - Targeted MES module tests were blocked by unrelated existing missing test classes in other packages, so the new `MesProWorkOrderMapperTest` could not reach execution.
- GREEN:
  - `MesProWorkOrderMapper.selectPage` now orders by `temporaryFrozen asc, id desc`.
  - Added `MesProWorkOrderMapperTest` to lock the expected ordering contract once the broader MES test baseline is repaired.
  - `mvn --% -f D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\pom.xml -pl yudao-server -am -Dmaven.test.skip=true package`
    - PASS
  - `D:\ProjectPackage\Int\IntRuoyi\restart-ruoyi.bat`
    - PASS
  - Real page verification through the frontend
    - PASS, non-frozen work orders now appear before frozen work orders on page 1.

## Blockers

- Existing unrelated MES test-source compile failures block execution of the new mapper test under the normal `test` lifecycle.
