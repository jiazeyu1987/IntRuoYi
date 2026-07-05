-- Manual decision template for remaining showroom product_* to INT-* mappings.
-- Do not execute directly. Fill product/name decisions first; uncomment only reviewed UPDATE lines.
-- Strict rule: before setting legacy_product_code, product name and INT current product name must be made equal by approved data change.

-- tenant_id=1 product=product_001 product_name_cn=一次性使用三通旋塞
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-1|三通旋塞|legacy=|score=100|strictCn=NO; INT-164|三通旋塞|legacy=product_163|score=100|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_001' WHERE tenant_id = 1 AND product_code = 'INT-1' AND deleted = 0;

-- tenant_id=1 product=product_015 product_name_cn=按压式球囊扩充压力泵
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-14|按压式球囊扩张压力泵|legacy=product_014|score=80|strictCn=NO; INT-15|按压式球囊扩张压力泵|legacy=|score=80|strictCn=NO; INT-12|球囊扩张压力泵|legacy=product_012|score=60|strictCn=NO; INT-13|数显球囊扩张压力泵|legacy=product_013|score=50|strictCn=NO; INT-64|按压式球囊扩张压力泵40ml/40atm|legacy=|score=47|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_015' WHERE tenant_id = 1 AND product_code = 'INT-14' AND deleted = 0;

-- tenant_id=1 product=product_049 product_name_cn=经导管主动脉瓣膜输送系统
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=

-- tenant_id=1 product=product_066 product_name_cn=血栓抽吸导管
-- reason=同名数量不一致或已被更严格同名组占用: INT-67,INT-97
-- candidates=INT-67|血栓抽吸导管|legacy=|score=100|strictCn=YES; INT-97|血栓抽吸导管|legacy=|score=100|strictCn=YES; INT-140|颅内血栓抽吸导管|legacy=product_139|score=100|strictCn=NO; INT-9|一次性使用亲水涂层导管鞘套装|legacy=product_009|score=15|strictCn=NO; INT-6|穿刺针|legacy=product_006|score=0|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_066' WHERE tenant_id = 1 AND product_code = 'INT-67' AND deleted = 0;

-- tenant_id=1 product=product_080 product_name_cn=可降解耳鼻止血绵
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-81|可吸收耳鼻止血海绵|legacy=|score=55|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_080' WHERE tenant_id = 1 AND product_code = 'INT-81' AND deleted = 0;

-- tenant_id=1 product=product_081 product_name_cn=输送导管
-- reason=同名数量不一致或已被更严格同名组占用: INT-82
-- candidates=INT-82|输送导管|legacy=|score=100|strictCn=YES; INT-82|输送导管|legacy=|score=100|strictCn=YES; INT-146|心内输送导丝微导管|legacy=product_145|score=50|strictCn=NO; INT-146|心内输送导丝微导管|legacy=product_145|score=50|strictCn=NO; INT-8|一次性使用导管鞘套装|legacy=product_008|score=28|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_081' WHERE tenant_id = 1 AND product_code = 'INT-82' AND deleted = 0;

-- tenant_id=1 product=product_085 product_name_cn=球囊导引导管
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-31|导引导管|legacy=product_030|score=80|strictCn=NO; INT-86|带球囊指引导管|legacy=|score=71|strictCn=NO; INT-122|输尿管球囊导管|legacy=product_121|score=57|strictCn=NO; INT-133|肠道球囊导管|legacy=product_132|score=57|strictCn=NO; INT-30|指引导管|legacy=product_029|score=50|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_085' WHERE tenant_id = 1 AND product_code = 'INT-31' AND deleted = 0;

-- tenant_id=1 product=product_086 product_name_cn=一次性使用支撑导管
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-87|支撑导管(支持导管)|legacy=|score=80|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_086' WHERE tenant_id = 1 AND product_code = 'INT-87' AND deleted = 0;

-- tenant_id=1 product=product_095 product_name_cn=可吸收止血流体明胶
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-96|可吸收流体明胶基质|legacy=|score=50|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_095' WHERE tenant_id = 1 AND product_code = 'INT-96' AND deleted = 0;

-- tenant_id=1 product=product_096 product_name_cn=颅内血栓抽吸导管
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-67|血栓抽吸导管|legacy=|score=100|strictCn=NO; INT-97|血栓抽吸导管|legacy=|score=100|strictCn=NO; INT-140|颅内血栓抽吸导管|legacy=product_139|score=100|strictCn=YES
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_096' WHERE tenant_id = 1 AND product_code = 'INT-67' AND deleted = 0;

-- tenant_id=1 product=product_128 product_name_cn=魔芋水凝胶微球
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-132|水凝胶|legacy=product_131|score=80|strictCn=NO; INT-129|水凝胶饱腹微球|legacy=|score=55|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_128' WHERE tenant_id = 1 AND product_code = 'INT-132' AND deleted = 0;

-- tenant_id=1 product=product_149 product_name_cn=可调弯导管
-- reason=同名数量不一致或已被更严格同名组占用: INT-83,INT-150
-- candidates=INT-83|可调弯导管|legacy=|score=100|strictCn=YES; INT-150|可调弯导管|legacy=|score=100|strictCn=YES; INT-44|可调弯导管鞘|legacy=product_043|score=80|strictCn=NO; INT-84|可调弯造影导管|legacy=product_083|score=71|strictCn=NO; INT-8|一次性使用导管鞘套装|legacy=product_008|score=25|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_149' WHERE tenant_id = 1 AND product_code = 'INT-83' AND deleted = 0;

-- tenant_id=122 product=product_001 product_name_cn=一次性使用三通旋塞
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-1|三通旋塞|legacy=|score=100|strictCn=NO; INT-164|三通旋塞|legacy=product_163|score=100|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_001' WHERE tenant_id = 122 AND product_code = 'INT-1' AND deleted = 0;

-- tenant_id=122 product=product_015 product_name_cn=按压式球囊扩充压力泵
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-14|按压式球囊扩张压力泵|legacy=product_014|score=80|strictCn=NO; INT-15|按压式球囊扩张压力泵|legacy=|score=80|strictCn=NO; INT-12|球囊扩张压力泵|legacy=product_012|score=60|strictCn=NO; INT-13|数显球囊扩张压力泵|legacy=product_013|score=50|strictCn=NO; INT-64|按压式球囊扩张压力泵40ml/40atm|legacy=|score=47|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_015' WHERE tenant_id = 122 AND product_code = 'INT-14' AND deleted = 0;

-- tenant_id=122 product=product_049 product_name_cn=经导管主动脉瓣膜输送系统
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=

-- tenant_id=122 product=product_066 product_name_cn=血栓抽吸导管
-- reason=同名数量不一致或已被更严格同名组占用: INT-67,INT-97
-- candidates=INT-67|血栓抽吸导管|legacy=|score=100|strictCn=YES; INT-97|血栓抽吸导管|legacy=|score=100|strictCn=YES; INT-140|颅内血栓抽吸导管|legacy=product_139|score=100|strictCn=NO; INT-9|一次性使用亲水涂层导管鞘套装|legacy=product_009|score=15|strictCn=NO; INT-6|穿刺针|legacy=product_006|score=0|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_066' WHERE tenant_id = 122 AND product_code = 'INT-67' AND deleted = 0;

-- tenant_id=122 product=product_080 product_name_cn=可降解耳鼻止血绵
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-81|可吸收耳鼻止血海绵|legacy=|score=55|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_080' WHERE tenant_id = 122 AND product_code = 'INT-81' AND deleted = 0;

-- tenant_id=122 product=product_081 product_name_cn=输送导管
-- reason=同名数量不一致或已被更严格同名组占用: INT-82
-- candidates=INT-82|输送导管|legacy=|score=100|strictCn=YES; INT-82|输送导管|legacy=|score=100|strictCn=YES; INT-146|心内输送导丝微导管|legacy=product_145|score=50|strictCn=NO; INT-146|心内输送导丝微导管|legacy=product_145|score=50|strictCn=NO; INT-8|一次性使用导管鞘套装|legacy=product_008|score=28|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_081' WHERE tenant_id = 122 AND product_code = 'INT-82' AND deleted = 0;

-- tenant_id=122 product=product_085 product_name_cn=球囊导引导管
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-31|导引导管|legacy=product_030|score=80|strictCn=NO; INT-86|带球囊指引导管|legacy=|score=71|strictCn=NO; INT-122|输尿管球囊导管|legacy=product_121|score=57|strictCn=NO; INT-133|肠道球囊导管|legacy=product_132|score=57|strictCn=NO; INT-30|指引导管|legacy=product_029|score=50|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_085' WHERE tenant_id = 122 AND product_code = 'INT-31' AND deleted = 0;

-- tenant_id=122 product=product_086 product_name_cn=一次性使用支撑导管
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-87|支撑导管(支持导管)|legacy=|score=80|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_086' WHERE tenant_id = 122 AND product_code = 'INT-87' AND deleted = 0;

-- tenant_id=122 product=product_095 product_name_cn=可吸收止血流体明胶
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-96|可吸收流体明胶基质|legacy=|score=50|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_095' WHERE tenant_id = 122 AND product_code = 'INT-96' AND deleted = 0;

-- tenant_id=122 product=product_096 product_name_cn=颅内血栓抽吸导管
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-67|血栓抽吸导管|legacy=|score=100|strictCn=NO; INT-97|血栓抽吸导管|legacy=|score=100|strictCn=NO; INT-140|颅内血栓抽吸导管|legacy=product_139|score=100|strictCn=YES
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_096' WHERE tenant_id = 122 AND product_code = 'INT-67' AND deleted = 0;

-- tenant_id=122 product=product_128 product_name_cn=魔芋水凝胶微球
-- reason=INT 当前产品中没有未使用的完全相同中文名
-- candidates=INT-132|水凝胶|legacy=product_131|score=80|strictCn=NO; INT-129|水凝胶饱腹微球|legacy=|score=55|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_128' WHERE tenant_id = 122 AND product_code = 'INT-132' AND deleted = 0;

-- tenant_id=122 product=product_149 product_name_cn=可调弯导管
-- reason=同名数量不一致或已被更严格同名组占用: INT-83,INT-150
-- candidates=INT-83|可调弯导管|legacy=|score=100|strictCn=YES; INT-150|可调弯导管|legacy=|score=100|strictCn=YES; INT-44|可调弯导管鞘|legacy=product_043|score=80|strictCn=NO; INT-84|可调弯造影导管|legacy=product_083|score=71|strictCn=NO; INT-8|一次性使用导管鞘套装|legacy=product_008|score=25|strictCn=NO
-- REVIEW ONLY: UPDATE showroom_product SET legacy_product_code = 'product_149' WHERE tenant_id = 122 AND product_code = 'INT-83' AND deleted = 0;
