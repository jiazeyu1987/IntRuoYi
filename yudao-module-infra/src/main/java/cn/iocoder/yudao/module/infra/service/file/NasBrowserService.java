package cn.iocoder.yudao.module.infra.service.file;

import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasListRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasConfigTestRespVO;
import cn.iocoder.yudao.module.infra.controller.admin.file.vo.file.FileNasDirectoryTreeRespVO;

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

    /**
     * 使用指定 NAS 配置浏览共享目录
     *
     * @param config NAS 连接配置
     * @param path 相对共享根目录的路径，允许为空
     * @return 目录列表
     */
    FileNasListRespVO listFiles(NasConnectionConfig config, String path);

    /**
     * 使用指定配置测试 NAS 连接
     *
     * @param config NAS 连接配置
     * @return 测试结果
     */
    FileNasConfigTestRespVO testConnection(NasConnectionConfig config);

    /**
     * 读取 NAS 目录树
     *
     * @return 目录树
     */
    FileNasDirectoryTreeRespVO getDirectoryTree();

    /**
     * 读取 NAS 文件字节和元信息
     *
     * @param path 相对共享根目录的文件路径
     * @return 文件内容与类型
     */
    NasFileReadResult readFile(String path);

    /**
     * 使用指定 NAS 配置读取 NAS 文件字节和元信息
     *
     * @param config NAS 连接配置
     * @param path 相对共享根目录的文件路径
     * @return 文件内容与类型
     */
    NasFileReadResult readFile(NasConnectionConfig config, String path);

    /**
     * 读取 NAS 目录 ACL
     *
     * @param path 相对共享根目录的目录路径，允许为空
     * @return 目录 ACL 信息
     */
    NasAclReadResult readDirectoryAcl(String path);
}
