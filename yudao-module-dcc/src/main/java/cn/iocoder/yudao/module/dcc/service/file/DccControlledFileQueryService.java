package cn.iocoder.yudao.module.dcc.service.file;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePageReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFilePreviewMetadataRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadDirectoryTreeRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.file.vo.DccControlledFileUploadNameOptionRespVO;
import cn.iocoder.yudao.module.dcc.service.download.DccDownloadFileBinary;

import java.util.List;

public interface DccControlledFileQueryService {

    PageResult<DccControlledFileRespVO> getControlledFilePage(Long userId, DccControlledFilePageReqVO reqVO);

    DccControlledFileRespVO getControlledFile(Long userId, Long id);

    DccControlledFileUploadDirectoryTreeRespVO getUploadDirectoryTree(Long categoryId);

    List<DccControlledFileUploadNameOptionRespVO> listUploadNameOptions(Long categoryId);

    DccControlledFilePreviewMetadataRespVO getPreviewMetadata(Long userId, Long id);

    DccControlledFileBinary readPreviewFile(Long userId, Long id, String viewerToken, String accessEventCode,
                                            String watermarkTraceCode, String viewerTokenId,
                                            String viewerTokenNonce);

    DccDownloadFileBinary readDownloadFile(Long userId, Long id, Boolean nonControlledWarningConfirmed,
                                           String downloadRequestId);

    DccControlledFileBinary readOnlyOfficePreviewFile(Long id, String token) throws Exception;

    DccControlledFileScope identifyControlledFileScope(Long infraFileId);
}
