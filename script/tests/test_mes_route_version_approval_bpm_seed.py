from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
SEED = ROOT / "sql" / "mysql" / "20260717_mes_route_version_approval_bpm_seed.sql"


def test_route_version_approval_bpm_seed_exists_and_is_tenant_scoped():
    sql = SEED.read_text(encoding="utf-8")

    assert "mes-route-version-approval-v1" in sql
    assert "工艺路线版本审批" in sql
    assert "routeVersionApprove" in sql
    assert "<flowable:candidateStrategy>10</flowable:candidateStrategy>" in sql
    assert "<flowable:candidateParam>', @route_version_admin_role_id_tenant_1, '</flowable:candidateParam>" in sql
    assert "<flowable:candidateParam>', @route_version_admin_role_id_tenant_122, '</flowable:candidateParam>" in sql
    assert 'flowable:assignee="${submittedBy}"' not in sql
    assert "xmlns:bpmndi=\"http://www.omg.org/spec/BPMN/20100524/DI\"" in sql
    assert "<bpmndi:BPMNDiagram" in sql
    assert "<bpmndi:BPMNShape" in sql
    assert "<bpmndi:BPMNEdge" in sql

    assert "mes_route_version_admin" in sql
    assert "工艺路线版本管理员" in sql
    assert "system_role" in sql
    assert "system_user_role" in sql
    assert "u.`username` IN ('admin', 'aoteman')" not in sql
    assert "(u.tenant_id = 1 AND u.`username` = 'admin')" in sql
    assert "(u.tenant_id = 122 AND u.`username` = 'aoteman')" in sql
    assert "@route_version_admin_user_id_tenant_1" in sql
    assert "@route_version_admin_user_id_tenant_122" in sql
    assert '"managerUserIds":[\', @route_version_admin_user_id_tenant_1, \']' in sql
    assert '"managerUserIds":[\', @route_version_admin_user_id_tenant_122, \']' in sql

    assert "'1' AS tenant_id_text" in sql
    assert "'122' AS tenant_id_text" in sql
    assert "1 AS tenant_id" in sql
    assert "122 AS tenant_id" in sql

    assert "bpm_process_definition_info" in sql
    assert "act_re_procdef" in sql
    assert "act_ge_bytearray" in sql
    assert "ROUTE-VERSION-" not in sql
    assert "brv-" not in sql
    assert "mes-route-version-approval-v1:1:rv-admin" in sql
    assert "mes-route-version-approval-v1:1:rv-test" in sql
    assert "'914520' AS manager_user_ids" not in sql
    assert "'1' AS manager_user_ids" not in sql
    assert "@route_version_admin_user_id_tenant_1 AS manager_user_ids" in sql
    assert "@route_version_admin_user_id_tenant_122 AS manager_user_ids" in sql
