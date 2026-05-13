DELETE ext
FROM mes_pro_task_schedule_ext ext
JOIN mes_pro_task task ON task.id = ext.task_id
WHERE task.work_order_id = 900080;

DELETE dep
FROM mes_pro_task_dependency dep
WHERE dep.source_task_id IN (SELECT id FROM (SELECT id FROM mes_pro_task WHERE work_order_id = 900080) t)
   OR dep.target_task_id IN (SELECT id FROM (SELECT id FROM mes_pro_task WHERE work_order_id = 900080) t);

DELETE issue
FROM mes_pro_schedule_issue issue
WHERE issue.work_order_id = 900080
   OR issue.task_id IN (SELECT id FROM (SELECT id FROM mes_pro_task WHERE work_order_id = 900080) t);

DELETE FROM mes_pro_task WHERE work_order_id = 900080;
DELETE FROM mes_pro_work_order_bom WHERE id = 900081 OR work_order_id = 900080;
DELETE FROM mes_pro_work_order WHERE id = 900080;
DELETE FROM mes_pro_capacity_plan WHERE id = 900060 OR line_id = 900040;
DELETE FROM mes_pro_capacity_actual WHERE line_id = 900040;
DELETE FROM mes_md_workstation WHERE id = 900050;
DELETE FROM mes_md_production_line WHERE id = 900040;
DELETE FROM mes_cal_plan_shift WHERE id = 900031 OR plan_id = 900030;
DELETE FROM mes_cal_plan WHERE id = 900030;
DELETE FROM mes_pro_route_process WHERE id = 900022 OR route_id = 900020;
DELETE FROM mes_pro_route_product WHERE id = 900021 OR route_id = 900020;
DELETE FROM mes_pro_route WHERE id = 900020;
DELETE FROM mes_pro_process WHERE id = 900300;
DELETE FROM mes_md_workshop WHERE id = 900010;
DELETE FROM mes_wm_material_stock WHERE id = 900090 OR item_id = 900200;
DELETE FROM mes_md_item WHERE id IN (900100, 900200);
DELETE FROM mes_md_unit_measure WHERE id = 900001;
DELETE FROM mes_md_auto_code_record WHERE rule_id = 900070;
DELETE FROM mes_md_auto_code_part WHERE id IN (900071, 900072) OR rule_id = 900070;
DELETE FROM mes_md_auto_code_rule WHERE id = 900070;
