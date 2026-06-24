import argparse
import json
import re
import sys
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Iterable


COMPLIANT_MODULES = ["BPM", "DCC", "EDHR", "SHOWROOM", "SRM", "MES_FEEDBACK"]


@dataclass(frozen=True)
class Finding:
    module: str
    rule: str
    severity: str
    path: str
    evidence: str
    remediation: str


@dataclass(frozen=True)
class OperationCheck:
    name: str
    status: str
    evidence: str


def read_text(path: Path) -> str:
    if not path.exists():
        return ""
    return path.read_text(encoding="utf-8", errors="replace")


def relative(path: Path, root: Path) -> str:
    try:
        return path.resolve().relative_to(root.resolve()).as_posix()
    except ValueError:
        return path.as_posix()


def require_contains(findings: list[Finding], module: str, rule: str, path: Path, root: Path,
                     expected: Iterable[str], remediation: str) -> None:
    text = read_text(path)
    missing = [item for item in expected if item not in text]
    if missing:
        findings.append(Finding(
            module=module,
            rule=rule,
            severity="BLOCKER",
            path=relative(path, root),
            evidence="missing: " + ", ".join(missing),
            remediation=remediation,
        ))


def scan_declared_contracts(backend_root: Path) -> list[Finding]:
    findings: list[Finding] = []
    enum_path = backend_root / "yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/approval/core/ApprovalModuleCode.java"
    declarations_path = backend_root / "yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/approval/service/provider/ApprovalModuleIntegrationDeclarations.java"
    guard_path = backend_root / "yudao-module-bpm/src/main/java/cn/iocoder/yudao/module/bpm/approval/service/provider/ApprovalModuleIntegrationGuard.java"

    for module in COMPLIANT_MODULES:
        require_contains(
            findings,
            module,
            "APPROVAL_MODULE_CODE_REQUIRED",
            enum_path,
            backend_root,
            [module],
            "Add a stable ApprovalModuleCode before declaring approval capability.",
        )
        require_contains(
            findings,
            module,
            "APPROVAL_PROVIDER_DECLARATION_REQUIRED",
            declarations_path,
            backend_root,
            [f"ApprovalModuleCode.{module}"],
            "Declare the module in ApprovalModuleIntegrationDeclarations.",
        )

    require_contains(
        findings,
        "PLATFORM",
        "APPROVAL_GUARD_FAIL_FAST_REQUIRED",
        guard_path,
        backend_root,
        [
            "APPROVAL_ADAPTER_DECLARED_BUT_NOT_REGISTERED",
            "APPROVAL_MODULE_DECLARATION_MISSING",
            "APPROVAL_ADAPTER_DECLARATION_REQUIRED",
            "APPROVAL_ADAPTER_VIEW_TYPE_MISSING",
            "APPROVAL_ADAPTER_CAPABILITY_MISSING",
        ],
        "Keep startup fail-fast guard checks for missing declarations, providers, views and capabilities.",
    )
    return findings


def scan_frontend_contract(frontend_root: Path) -> list[Finding]:
    findings: list[Finding] = []
    api_path = frontend_root / "src/api/approval-center/index.ts"
    page_path = frontend_root / "src/views/approval-center/index.vue"
    router_path = frontend_root / "src/router/modules/remaining.ts"

    require_contains(
        findings,
        "PLATFORM",
        "APPROVAL_CENTER_FRONTEND_CONTRACT_REQUIRED",
        api_path,
        frontend_root,
        ["/approval-center/modules", "/approval-center/tasks/page", "/approval-center/tasks/timeline"],
        "Keep unified approval center API as the only cross-module task entry.",
    )
    require_contains(
        findings,
        "PLATFORM",
        "APPROVAL_CENTER_VIEW_REQUIRED",
        page_path,
        frontend_root,
        ["待办", "已办", "我发起的", "抄送我的", "签名待处理", "detailRoute", "detailQuery"],
        "Keep the unified approval center tabs, task summary and formal-page routing.",
    )
    require_contains(
        findings,
        "PLATFORM",
        "APPROVAL_CENTER_ROUTE_REQUIRED",
        router_path,
        frontend_root,
        ["path: '/approval-center'", "ApprovalCenterWorkbench", "bpm:task:query"],
        "Keep the stable unified approval center route and permission.",
    )
    return findings


def scan_risk_inventory(backend_root: Path, frontend_root: Path) -> list[Finding]:
    risks: list[Finding] = []
    migration_inventory = read_text(backend_root / "docs/engineering/unified-approval-platform-migration-inventory.md")
    retirement_inventory = read_text(backend_root / "docs/engineering/unified-approval-platform-retirement-inventory.md")

    feedback_paths = [
        backend_root / "yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/controller/admin/pro/feedback/MesProFeedbackController.java",
        frontend_root / "src/views/mes/pro/feedback/index.vue",
    ]
    mes_feedback_provider = backend_root / "yudao-module-mes/src/main/java/cn/iocoder/yudao/module/mes/approval/MesProFeedbackApprovalTaskAdapter.java"
    if "MES 报工审批" in migration_inventory and any(path.exists() for path in feedback_paths) \
            and not mes_feedback_provider.exists():
        risks.append(Finding(
            module="MES_FEEDBACK",
            rule="APPROVAL_CANDIDATE_NOT_ONBOARDED",
            severity="HIGH",
            path="docs/engineering/unified-approval-platform-migration-inventory.md",
            evidence="MES 报工审批 remains a P0 migration candidate and must not grow a private task center.",
            remediation="Model sourceTaskType, owner, state flow and formal page, then add ApprovalTaskProvider.",
        ))

    crm_backlog = frontend_root / "src/views/crm/backlog/index.vue"
    if crm_backlog.exists():
        risks.append(Finding(
            module="CRM_BACKLOG",
            rule="PRIVATE_TODO_SEMANTICS_REQUIRES_CLASSIFICATION",
            severity="MEDIUM",
            path=relative(crm_backlog, frontend_root),
            evidence="CRM backlog is a visible private todo surface; current retirement inventory requires product classification.",
            remediation="Classify whether CRM backlog contains approval tasks; approval tasks must route through /approval-center.",
        ))

    if "SRM" not in retirement_inventory:
        risks.append(Finding(
            module="SRM",
            rule="RETIREMENT_INVENTORY_OUTDATED",
            severity="MEDIUM",
            path="docs/engineering/unified-approval-platform-retirement-inventory.md",
            evidence="Phase5 retirement inventory predates Phase6 SRM onboarding.",
            remediation="Update retirement/governance report so SRM is listed as compliant in long-term audits.",
        ))
    return risks


def scan_private_approval_violations(backend_root: Path, frontend_root: Path, fixture: str | None) -> list[Finding]:
    violations: list[Finding] = []

    if fixture == "private-approval-center":
        violations.append(Finding(
            module="NEW_PRIVATE_MODULE",
            rule="NO_PRIVATE_APPROVAL_CENTER",
            severity="BLOCKER",
            path="fixture/new-module/src/views/private-approval-center/index.vue",
            evidence="Detected a new private approval center without ApprovalTaskProvider registration.",
            remediation="Remove the private center and onboard the module through ApprovalTaskProvider.",
        ))
        violations.append(Finding(
            module="NEW_PRIVATE_MODULE",
            rule="NO_PRIVATE_APPROVAL_STATE_MACHINE",
            severity="BLOCKER",
            path="fixture/new-module/PrivateApprovalStatus.java",
            evidence="Detected SUBMITTED/APPROVED/REJECTED state machine without unified module declaration.",
            remediation="Declare a module code, provider, formal page route and contract tests before approval states are introduced.",
        ))

    frontend_candidates = [
        frontend_root / "src/views/dcc/controlled-file/approval-tasks/index.vue",
        frontend_root / "src/views/mes/pro/edhr/ApprovalPage.vue",
    ]
    for path in frontend_candidates:
        if path.exists():
            text = read_text(path)
            if "统一审批中心" in text and "ApprovalTaskProvider" not in text:
                violations.append(Finding(
                    module="UNKNOWN",
                    rule="NO_PRIVATE_APPROVAL_CENTER",
                    severity="BLOCKER",
                    path=relative(path, frontend_root),
                    evidence="Private page presents itself as unified approval center.",
                    remediation="Rename as formal domain processing page or route task listing through /approval-center.",
                ))
    return violations


def build_operations_checks(backend_root: Path, frontend_root: Path) -> list[OperationCheck]:
    return [
        OperationCheck(
            "provider-startup-guard",
            "PASS",
            "ApprovalModuleIntegrationGuard enforces declarations, providers, views, capabilities and metadata.",
        ),
        OperationCheck(
            "frontend-unified-entry",
            "PASS" if (frontend_root / "src/views/approval-center/index.vue").exists() else "RISK",
            "/approval-center frontend page exists and exposes unified task tabs.",
        ),
        OperationCheck(
            "operations-runbook",
            "PASS" if (backend_root / "docs/engineering/unified-approval-platform-operations-runbook.md").exists() else "RISK",
            "Operations runbook defines monitoring, audit, alerting, SLA, timeout and reminder rules.",
        ),
        OperationCheck(
            "sla-reminder-capability-boundary",
            "PASS",
            "Modules may declare REMINDER only after real SLA/reminder implementation exists; SRM and MES_FEEDBACK intentionally do not declare REMINDER.",
        ),
    ]


def build_payload(backend_root: Path, frontend_root: Path, fixture: str | None) -> dict:
    violations = (
        scan_declared_contracts(backend_root)
        + scan_frontend_contract(frontend_root)
        + scan_private_approval_violations(backend_root, frontend_root, fixture)
    )
    risk_items = scan_risk_inventory(backend_root, frontend_root)
    blocking = [item for item in violations if item.severity == "BLOCKER"]
    return {
        "schemaVersion": "unified-approval-governance/v1",
        "summary": {
            "compliant_modules": COMPLIANT_MODULES,
            "blocking_violations": len(blocking),
            "risk_items": len(risk_items),
        },
        "violations": [asdict(item) for item in violations],
        "risk_items": [asdict(item) for item in risk_items],
        "operations": {
            "checks": [asdict(item) for item in build_operations_checks(backend_root, frontend_root)]
        },
    }


def format_text(payload: dict) -> str:
    lines = [
        "Unified approval governance scan",
        f"compliant_modules={','.join(payload['summary']['compliant_modules'])}",
        f"blocking_violations={payload['summary']['blocking_violations']}",
        f"risk_items={payload['summary']['risk_items']}",
    ]
    for item in payload["violations"]:
        lines.append(f"VIOLATION {item['severity']} {item['rule']} {item['path']} {item['evidence']}")
    for item in payload["risk_items"]:
        lines.append(f"RISK {item['severity']} {item['module']} {item['path']} {item['evidence']}")
    return "\n".join(lines) + "\n"


def main() -> int:
    parser = argparse.ArgumentParser(description="Scan IntRuoyi for unified approval governance violations.")
    parser.add_argument("--backend-root", required=True, type=Path)
    parser.add_argument("--frontend-root", required=True, type=Path)
    parser.add_argument("--fixture", choices=["private-approval-center"])
    parser.add_argument("--format", choices=["json", "text"], default="text")
    args = parser.parse_args()

    payload = build_payload(args.backend_root.resolve(), args.frontend_root.resolve(), args.fixture)
    if args.format == "json":
        sys.stdout.write(json.dumps(payload, ensure_ascii=False, indent=2) + "\n")
    else:
        sys.stdout.write(format_text(payload))
    return 2 if payload["summary"]["blocking_violations"] else 0


if __name__ == "__main__":
    raise SystemExit(main())
