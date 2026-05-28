package cn.iocoder.yudao.module.dcc.service.download;

public record DccDownloadPolicyDecision(
        boolean allowed,
        String reason
) {

    public static DccDownloadPolicyDecision allow() {
        return new DccDownloadPolicyDecision(true, "OK");
    }

    public static DccDownloadPolicyDecision deny(String reason) {
        return new DccDownloadPolicyDecision(false, reason);
    }
}
