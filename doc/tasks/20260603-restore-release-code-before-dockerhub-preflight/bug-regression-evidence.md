# 回归证据：恢复发布构建代码到 DockerHub 前置检查之前

## Bug Summary And Expected Behavior

用户点击“构建发布包”后失败，近期相关提交把发布构建路径改为先执行 `docker manifest inspect` 检查 Docker Hub metadata。用户已证明 `docker pull eclipse-temurin:21-jre-noble` 可成功，因此这道 preflight 与实际 Docker daemon 拉取/构建路径不一致。期望按用户要求恢复到 `de99474db6` 之前的相关代码状态：不执行 Docker Hub metadata 前置检查，后端 Dockerfile 恢复到 `eclipse-temurin:21-jre` 与原 CMD。

## Reproduction

- 运行控制台点击“构建发布包”失败，日志出现 `DOCKERHUB_PREFLIGHT_FAILED`。
- 本机命令 `docker manifest inspect eclipse-temurin:21-jre-noble` 在当前 shell 中仍可复现 registry 超时，而用户命令 `docker pull eclipse-temurin:21-jre-noble` 成功。

## Root Cause

`7f4159dafa` 在发布脚本中新增 `Assert-DockerBaseImageMetadataAvailable`，使用 `docker manifest inspect` 作为构建前置检查；`05efa35099` 将该失败提示改为 `DOCKERHUB_PREFLIGHT_FAILED`。这改变了“构建发布包”的失败边界，使发布按钮在真实 `docker build` 前被额外 metadata 检查阻断。

## Regression Test Added Or Updated

- 更新 `script/tests/test_publish_int_ruoyi_to_test_tooling.py`，要求发布脚本不包含 Docker Hub metadata preflight，并要求 Dockerfile 恢复旧基础镜像与 CMD。

## RED

RED: `python -X utf8 -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py -k "publish_dockerfiles_point_at_current_workspace_artifacts or publish_script_does_not_preflight_dockerhub_base_image_metadata" -q` -> FAIL，预期原因：当前代码仍包含 `FROM eclipse-temurin:21-jre-noble`、JSON CMD 与 `docker manifest inspect` metadata 前置检查。

## GREEN

GREEN: `python -X utf8 -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py -k "publish_dockerfiles_point_at_current_workspace_artifacts or publish_script_does_not_preflight_dockerhub_base_image_metadata" -q` -> PASS，`2 passed, 51 deselected`。

GREEN: `python -X utf8 -m pytest script/tests/test_publish_int_ruoyi_to_test_tooling.py -q` -> PASS，`53 passed`。

Verification: `rg -n "DOCKERHUB_PREFLIGHT_FAILED|Cannot read Docker base image metadata|Assert-DockerBaseImageMetadataAvailable|Get-DockerfileBaseImages|manifest', 'inspect|docker manifest inspect" script/deploy/publish-int-ruoyi.ps1 script/deploy/int-ruoyi-test/Dockerfile.backend` -> PASS，无残留匹配。

## Risk And Regression Scope

范围仅限发布脚本静态契约和后端发布 Dockerfile。不会修改 NAS、运行控制台 API、前端页面、数据库、测试服或正式服。

## Blockers And Follow-Up Actions

- none.
