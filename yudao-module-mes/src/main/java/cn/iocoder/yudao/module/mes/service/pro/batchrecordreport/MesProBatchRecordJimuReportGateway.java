package cn.iocoder.yudao.module.mes.service.pro.batchrecordreport;

public interface MesProBatchRecordJimuReportGateway {

    String ensureElectronicBatchRecordCategoryId();

    MesProBatchRecordGeneratedReport saveOrUpdateReport(MesProBatchRecordJimuReportSaveReq saveReq);

    MesProBatchRecordReportInfo getReportInfo(String reportId);

    void deleteReport(String reportId);

    String buildDesignerPath(String reportId);
}
