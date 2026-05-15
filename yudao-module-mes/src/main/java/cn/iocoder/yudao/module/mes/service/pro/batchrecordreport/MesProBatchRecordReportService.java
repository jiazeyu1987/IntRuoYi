package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.batchrecordreport.vo.BatchRecordReportPageReqVO;
import org.springframework.web.multipart.MultipartFile;

public interface MesProBatchRecordReportService {

    MesProBatchRecordImportResult importPilotDoc(MultipartFile file);

    MesProBatchRecordImportResult importImage(MultipartFile file);

    PageResult<MesProBatchRecordReportView> getGeneratedReportPage(BatchRecordReportPageReqVO pageReqVO);

    String getDesignerPath(String reportId);

    void deleteGeneratedReport(String reportId);
}
