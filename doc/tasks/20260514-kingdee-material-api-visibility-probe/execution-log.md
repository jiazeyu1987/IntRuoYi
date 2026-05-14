# Execution Log: Probe Kingdee material API visibility

BDD: Targeted Kingdee material probe explains PTCA mismatch -> Given PTCA material codes are visible in the Kingdee UI, When the local integration account queries `BD_MATERIAL` directly for those codes, Then we can determine whether the current API account/query can see them and why local sync differs from the UI.

RED: pending -> Current local explanation is only inferred from synced rows; no direct targeted Kingdee API probe result has been collected yet.

BLOCKED: current priority switched to branch cleanup and scoped commits before M3 started, so the real `BD_MATERIAL` probe remains unrun.
