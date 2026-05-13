from pathlib import Path
import sys


TARGET = Path(r"D:\ProjectPackage\Int\IntRuoyi\ruoyi-vue-pro\yudao-server\src\main\resources\application-local.yaml")

text = TARGET.read_text(encoding="utf-8")

checks = {
    "spring.config.import IntPP env": "spring:\n  config:\n    import: optional:file:D:/ProjectPackage/Int/IntPP/backend/.env[.properties]" in text,
    "kingdee base-url bridge": "base-url: ${PRODUCTION_PLAN_ERP_K3CLOUD_BASE_URL:" in text,
    "kingdee acct-id bridge": "acct-id: ${PRODUCTION_PLAN_ERP_K3CLOUD_ACCT_ID:" in text,
    "kingdee username bridge": "username: ${PRODUCTION_PLAN_ERP_K3CLOUD_USERNAME:" in text,
    "kingdee password bridge": "password: ${PRODUCTION_PLAN_ERP_K3CLOUD_PASSWORD:" in text,
    "kingdee purchase org bridge": "purchase-org-number: ${PRODUCTION_PLAN_ERP_K3CLOUD_PURCHASE_ORDERS_ORG_NO:" in text,
}

missing = [name for name, ok in checks.items() if not ok]
if missing:
    print("Local Kingdee config verification failed:")
    for name in missing:
        print(f"- missing {name}")
    sys.exit(1)

print("Local Kingdee config verification passed.")
