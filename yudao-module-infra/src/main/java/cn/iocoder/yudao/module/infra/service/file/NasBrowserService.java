package cn.iocoder.yudao.module.infra.service.file;

import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasListRespVO;

/**
 * NAS 浏览 Service
 */
public interface NasBrowserService {

    /**
     * 浏览 NAS 共享目录
     *
     * @param path 相对共享根目录的路径，允许为空
     * @return 目录列表
     */
    FileNasListRespVO listFiles(String path);
}
