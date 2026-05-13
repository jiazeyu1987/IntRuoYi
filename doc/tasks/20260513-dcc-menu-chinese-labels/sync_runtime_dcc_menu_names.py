import json
import requests

BASE = "http://127.0.0.1:48081/admin-api"
TENANT_ID = "1"
USERNAME = "admin"
PASSWORD = "admin123"

MENU_NAME_MAP = {
    6800: "DCC文控中心",
    6801: "DCC目录管理",
    6802: "DCC访问规则",
    6803: "DCC文件类别",
    6804: "DCC岗位分配",
    6805: "DCC审批路线",
    6806: "DCC受控上传",
    6807: "DCC受控浏览",
    6810: "DCC受控预览",
    6811: "DCC受控下载",
    6812: "DCC盖章重试",
    6813: "DCC我的文件",
    6814: "DCC审批任务",
}


def login():
    response = requests.post(
        f"{BASE}/system/auth/login",
        headers={"tenant-id": TENANT_ID, "Content-Type": "application/json"},
        data=json.dumps(
            {
                "username": USERNAME,
                "password": PASSWORD,
                "captchaVerification": "",
            }
        ),
        timeout=20,
    )
    response.raise_for_status()
    payload = response.json()
    if payload.get("code") != 0:
        raise RuntimeError(payload)
    return payload["data"]["accessToken"]


def update_menu_names(token: str):
    headers = {
        "Authorization": f"Bearer {token}",
        "tenant-id": TENANT_ID,
        "Content-Type": "application/json; charset=utf-8",
    }
    for menu_id, menu_name in MENU_NAME_MAP.items():
        current = requests.get(
            f"{BASE}/system/menu/get",
            params={"id": menu_id},
            headers=headers,
            timeout=20,
        )
        current.raise_for_status()
        payload = current.json()
        if payload.get("code") != 0 or payload.get("data") is None:
            raise RuntimeError((menu_id, payload))
        body = payload["data"]
        body["name"] = menu_name
        result = requests.put(
            f"{BASE}/system/menu/update",
            headers=headers,
            data=json.dumps(body, ensure_ascii=False).encode("utf-8"),
            timeout=20,
        )
        result.raise_for_status()
        result_json = result.json()
        if result_json.get("code") != 0:
            raise RuntimeError((menu_id, result_json))


def verify(token: str):
    headers = {"Authorization": f"Bearer {token}", "tenant-id": TENANT_ID}
    response = requests.get(
        f"{BASE}/system/auth/get-permission-info",
        headers=headers,
        timeout=20,
    )
    response.raise_for_status()
    payload = response.json()
    if payload.get("code") != 0:
        raise RuntimeError(payload)
    menus = payload["data"]["menus"]
    dcc_menu = next((menu for menu in menus if menu.get("path") == "/dcc"), None)
    if not dcc_menu:
        raise RuntimeError("Missing /dcc in permission info")
    print(json.dumps(dcc_menu, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    access_token = login()
    update_menu_names(access_token)
    verify(access_token)
