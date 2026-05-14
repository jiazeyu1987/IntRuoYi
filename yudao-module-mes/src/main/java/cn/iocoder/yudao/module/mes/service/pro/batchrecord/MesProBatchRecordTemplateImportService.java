package cn.iocoder.yudao.module.mes.service.pro.batchrecord;

import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportCommitRespVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecord.vo.MesProBatchRecordTemplateImportParseRespVO;
import org.springframework.web.multipart.MultipartFile;

public interface MesProBatchRecordTemplateImportService {

    MesProBatchRecordTemplateImportParseRespVO parseImportPreview(MultipartFile file) throws Exception;

    MesProBatchRecordTemplateImportParseRespVO parseImportPreview(String originalFileName, byte[] content);

    MesProBatchRecordTemplateImportCommitRespVO commitImport(MesProBatchRecordTemplateImportCommitReqVO reqVO);
}
