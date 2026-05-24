from pathlib import Path


def _workspace_root() -> Path:
    return Path(__file__).resolve().parents[2].parent


def _release_doc_text() -> str:
    return (
        _workspace_root()
        / "docs"
        / "releases"
        / "20260524-int-ruoyi-ops-go-no-go.md"
    ).read_text(encoding="utf-8")


def test_go_no_go_doc_defines_g8_g9_trigger_and_target_contracts() -> None:
    text = _release_doc_text()

    required_markers = [
        "## G8-G11 Confirmation Interfaces",
        "### G8 rollback-app confirmation",
        "rollbackTriggerId",
        "rollbackTriggerCondition",
        "SelectedImageTag",
        "imageTagSelectionRule",
        "releaseOwnerApproval",
        "backupRecoveryOperatorApproval",
        "rollbackValidationEvidence",
        "只更新 `IMAGE_TAG`",
        "不恢复 MySQL、MinIO 或 Redis",
        "### G9 restore-data confirmation",
        "restoreTriggerId",
        "restoreTriggerCondition",
        "SelectedBackupId",
        "backupIdSelectionRule",
        "preRestoreSnapshotId",
        "dataOwnerApproval",
        "businessImpactScope",
        "same `backupId`",
    ]

    for marker in required_markers:
        assert marker in text


def test_go_no_go_doc_defines_g10_alert_route_contract() -> None:
    text = _release_doc_text()

    required_markers = [
        "### G10 alert route confirmation",
        "notify.enabled=true",
        "notify.channel=webhook",
        "notify.webhook.url",
        "alertOwner",
        "alertTarget",
        "notificationStatus=sent",
        "sendEvidencePath",
        "disabled、pending、unsupported 或 failed",
    ]

    for marker in required_markers:
        assert marker in text


def test_go_no_go_doc_defines_g11_owner_matrix_contract() -> None:
    text = _release_doc_text()

    required_markers = [
        "### G11 owner matrix confirmation",
        "releaseOwner",
        "backupRecoveryOperator",
        "dataOwner",
        "acceptanceOwner",
        "releaseGateReviewer",
        "ownerName",
        "contact",
        "approvalTime",
        "未指定（BLOCKED）",
    ]

    for marker in required_markers:
        assert marker in text
