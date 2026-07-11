from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]

TASK_OWNED_TEXT_FILES = [
    ROOT / "yudao-module-erp/src/main/java/cn/iocoder/yudao/module/erp/controller/admin/finance/FenbeitongVoucherController.java",
    ROOT / "yudao-module-erp/src/main/java/cn/iocoder/yudao/module/erp/controller/admin/finance/vo/fenbeitong/FenbeitongVoucherConfigSaveReqVO.java",
    ROOT / "yudao-module-erp/src/main/java/cn/iocoder/yudao/module/erp/controller/admin/finance/vo/fenbeitong/FenbeitongVoucherConfigRespVO.java",
    ROOT / "yudao-module-erp/src/main/java/cn/iocoder/yudao/module/erp/service/finance/fenbeitong/FenbeitongVoucherConfigServiceImpl.java",
    ROOT / "yudao-ui/yudao-ui-admin-vue3/src/api/erp/finance/fenbeitong-voucher/index.ts",
    ROOT / "yudao-ui/yudao-ui-admin-vue3/src/views/erp/finance/fenbeitong-voucher/index.vue",
]

MOJIBAKE_MARKERS = [
    "\ufffd",
    "\u951f\u65a4\u62f7",
    "\u9e7f\u813a",
    "\u810c\u94c6",
    "\u8def\u8130",
    "\u5364\u9e93",
    "\u8125\u7bd3",
    "\u9646\u5192",
    "\u788c\u6ca1",
    "\u811d\u620e",
    "\u8130\u9647",
    "\u812d\u9647",
    "\u810c\u810c",
    "\u8121\u7164",
    "\u9c81\u8121",
    "\u811b\u62e2",
    "\u811b\u8292",
    "\u812e\u8123",
    "\u5364\u813f",
    "\u8117\u6bdb",
    "\u864f\u7984",
    "\u811b\u813a",
    "\u8126\u964b",
    "\u9a74\u812e",
    "\u812a\u8129",
    "\u8122\u811f",
    "\u8def\u5e3d",
    "\u9346",
    "\u95ab",
    "\u95be",
    "\u9420",
    "\u7f01",
    "\u6fe1",
    "\u745c",
    "\u5a11",
    "\u95ba",
    "\u940e",
    "\u5a62",
    "\u7f02",
    "\u6fee",
    "\u95b9",
]

EXPECTED_READABLE_COPY = [
    "分贝通 OpenAPI",
    "access-token",
    "报销单状态",
    "每页数量",
    "真实拉取任务默认暂停",
    "保存到金蝶",
    "只保存草稿凭证",
]


def test_copy_contract_test_itself_has_readable_expected_copy():
    text = Path(__file__).read_text(encoding="utf-8")

    for marker in MOJIBAKE_MARKERS:
        assert marker not in text

    for expected_copy in EXPECTED_READABLE_COPY:
        assert expected_copy in text


def test_fenbeitong_voucher_user_visible_copy_has_no_mojibake():
    failures = []
    for path in TASK_OWNED_TEXT_FILES:
        text = path.read_text(encoding="utf-8")
        for marker in MOJIBAKE_MARKERS:
            if marker in text:
                failures.append(f"{path.relative_to(ROOT)} contains mojibake marker {marker!r}")
                break

    assert not failures, "\n".join(failures)


def test_fenbeitong_voucher_frontend_exposes_token_ready_pull_configuration():
    api_text = (
        ROOT / "yudao-ui/yudao-ui-admin-vue3/src/api/erp/finance/fenbeitong-voucher/index.ts"
    ).read_text(encoding="utf-8")
    vue_text = (
        ROOT / "yudao-ui/yudao-ui-admin-vue3/src/views/erp/finance/fenbeitong-voucher/index.vue"
    ).read_text(encoding="utf-8")

    required_fields = [
        "fenbeitongBaseUrl",
        "fenbeitongAccessToken",
        "fenbeitongReimbursementApplyState",
        "fenbeitongReimbursementPageSize",
    ]
    for field in required_fields:
        assert field in api_text
        assert field in vue_text

    for expected_copy in EXPECTED_READABLE_COPY:
        assert expected_copy in vue_text
