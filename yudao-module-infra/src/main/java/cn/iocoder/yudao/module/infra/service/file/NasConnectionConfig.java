package cn.iocoder.yudao.module.infra.service.file;

import cn.hutool.core.util.StrUtil;

/**
 * NAS 连接配置
 */
public record NasConnectionConfig(
        String server,
        String share,
        String username,
        String password
) {

    public NasConnectionConfig {
        server = StrUtil.trimToEmpty(server);
        share = StrUtil.trimToEmpty(share);
        username = StrUtil.trimToEmpty(username);
        password = StrUtil.trimToEmpty(password);
    }

    public String rootUnc() {
        return "\\\\" + server + "\\" + share;
    }
}
