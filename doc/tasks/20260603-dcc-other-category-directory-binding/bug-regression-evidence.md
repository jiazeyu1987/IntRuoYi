# 缺陷回归证据：DCC 其他类别未绑定目录

## Bug

前端“转移到 DCC”弹窗选择模板类别 `其他(906104)` 并提交时，后端返回 `selected category is not bound to a directory: 906104`。

## Expected

本机 tenant `1` 的启用类别 `其他(906104)` 应有唯一有效目录绑定；选择 NAS 根目录 `1. QMS documents` 转移时，后端能找到类别绑定的 DCC 根目录并继续执行后续目录覆盖校验。

## Reproduction

RED: 本机只读 SQL -> FAIL, `906104` exists as active `其他`, but `active_dirs=0`, `active_qms_roots=0`, and `active_bindings_906104=0`。

## Root Cause

本机 DCC 目录树已被清空，`906104` 虽然作为 `其他` 文件类别存在且治理数据已补齐，但未创建对应 DCC 根目录绑定。最新后端已加载类别绑定校验，所以在新建 NAS 转移任务前按设计暴露该数据缺口。

## GREEN

GREEN: `apply-local-other-qms-binding.sql` -> PASS, created active DCC root directory `906306 / 1. QMS documents` and active binding `906254` for `category_id=906104 -> directory_id=906306`。

## Verification

Verification: post-fix read-only SQL -> PASS, tenant `1` active DCC directory count is `1`, active binding count for `906104` is `1`, and the binding points to active directory `906306`。

Verification: idempotency rerun -> PASS, returned the same `directory_id=906306` and did not create duplicate active rows。

## Blockers

none.
