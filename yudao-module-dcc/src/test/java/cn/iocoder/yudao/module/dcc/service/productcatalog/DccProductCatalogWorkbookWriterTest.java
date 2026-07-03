package cn.iocoder.yudao.module.dcc.service.productcatalog;

import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogSaveReqVO;
import cn.iocoder.yudao.module.dcc.controller.admin.productcatalog.vo.DccProductCatalogUpdateReqVO;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DccProductCatalogWorkbookWriterTest {

    private static final List<String> HEADERS = List.of(
            "产品类别 I", "产品类别 II", "产品序号", "产品", "产品编码",
            "注册证名称", "注册证号", "持证人", "注册地", "生效日期",
            "有效期至", "分类", "注册证信息链接", "产品状态 （在研N/在售S/已取消C）", "备注");
    private static final DataFormatter FORMATTER = new DataFormatter();

    @TempDir
    Path tempDir;

    private final DccProductCatalogWorkbookWriter writer = new DccProductCatalogWorkbookWriter();

    @Test
    void createProductCatalogShouldAppendToSelectedSheet() throws Exception {
        Path workbookPath = writeWorkbook("create.xlsx");
        DccProductCatalogSaveReqVO reqVO = request("子公司产品", "新增产品");
        reqVO.setProductCode("NEW-001");

        DccProductCatalogRespVO created = writer.createProductCatalog(workbookPath, reqVO);

        assertEquals("子公司产品", created.getDataSource());
        assertEquals(4, created.getOriginalRowNo());
        assertEquals("新增产品", readCell(workbookPath, "子公司产品", 3, 3));
        assertEquals("NEW-001", readCell(workbookPath, "子公司产品", 3, 4));
    }

    @Test
    void updateProductCatalogShouldRewriteTargetRow() throws Exception {
        Path workbookPath = writeWorkbook("update.xlsx");
        DccProductCatalogUpdateReqVO reqVO = new DccProductCatalogUpdateReqVO();
        copy(request("瑛泰产品", "更新产品"), reqVO);
        reqVO.setOriginalRowNo(2);
        reqVO.setProductCode("UP-001");

        writer.updateProductCatalog(workbookPath, reqVO);

        assertEquals("更新产品", readCell(workbookPath, "瑛泰产品（含璞慧、七木）", 1, 3));
        assertEquals("UP-001", readCell(workbookPath, "瑛泰产品（含璞慧、七木）", 1, 4));
    }

    @Test
    void deleteProductCatalogShouldRemoveTargetRowAndShiftFollowingRows() throws Exception {
        Path workbookPath = writeWorkbook("delete.xlsx");

        writer.deleteProductCatalog(workbookPath, "子公司产品", 2);

        assertEquals("第二行产品", readCell(workbookPath, "子公司产品", 1, 3));
    }

    private Path writeWorkbook(String fileName) throws Exception {
        Path workbookPath = tempDir.resolve(fileName);
        try (Workbook workbook = new XSSFWorkbook()) {
            createSheet(workbook, "子公司产品", List.of("第一行产品", "第二行产品"));
            createSheet(workbook, "瑛泰产品（含璞慧、七木）", List.of("瑛泰产品一"));
            try (OutputStream outputStream = Files.newOutputStream(workbookPath)) {
                workbook.write(outputStream);
            }
        }
        return workbookPath;
    }

    private void createSheet(Workbook workbook, String sheetName, List<String> productNames) {
        Sheet sheet = workbook.createSheet(sheetName);
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < HEADERS.size(); i++) {
            headerRow.createCell(i).setCellValue(HEADERS.get(i));
        }
        for (int i = 0; i < productNames.size(); i++) {
            Row row = sheet.createRow(i + 1);
            row.createCell(0).setCellValue("分类 I");
            row.createCell(1).setCellValue("分类 II");
            row.createCell(2).setCellValue(String.valueOf(i + 1));
            row.createCell(3).setCellValue(productNames.get(i));
            row.createCell(13).setCellValue("S");
        }
    }

    private DccProductCatalogSaveReqVO request(String dataSource, String product) {
        DccProductCatalogSaveReqVO reqVO = new DccProductCatalogSaveReqVO();
        reqVO.setDataSource(dataSource);
        reqVO.setCategoryLevel1("分类 I");
        reqVO.setCategoryLevel2("分类 II");
        reqVO.setProductSequence("1");
        reqVO.setProduct(product);
        reqVO.setProductStatus("S");
        return reqVO;
    }

    private void copy(DccProductCatalogSaveReqVO source, DccProductCatalogUpdateReqVO target) {
        target.setDataSource(source.getDataSource());
        target.setCategoryLevel1(source.getCategoryLevel1());
        target.setCategoryLevel2(source.getCategoryLevel2());
        target.setProductSequence(source.getProductSequence());
        target.setProduct(source.getProduct());
        target.setProductCode(source.getProductCode());
        target.setRegistrationCertificateName(source.getRegistrationCertificateName());
        target.setRegistrationCertificateNumber(source.getRegistrationCertificateNumber());
        target.setCertificateHolder(source.getCertificateHolder());
        target.setRegistrationPlace(source.getRegistrationPlace());
        target.setEffectiveDate(source.getEffectiveDate());
        target.setExpiryDate(source.getExpiryDate());
        target.setClassification(source.getClassification());
        target.setRegistrationInfoLink(source.getRegistrationInfoLink());
        target.setProductStatus(source.getProductStatus());
        target.setRemark(source.getRemark());
    }

    private String readCell(Path workbookPath, String sheetName, int rowIndex, int cellIndex) throws Exception {
        try (InputStream inputStream = Files.newInputStream(workbookPath);
             Workbook workbook = WorkbookFactory.create(inputStream)) {
            Cell cell = workbook.getSheet(sheetName).getRow(rowIndex).getCell(cellIndex);
            return FORMATTER.formatCellValue(cell);
        }
    }
}
