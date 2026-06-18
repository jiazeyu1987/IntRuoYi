package cn.iocoder.yudao.module.dcc.service.projectcode;

import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeExportExcelVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeImportPreviewRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodeImportRowRespVO;
import cn.iocoder.yudao.module.dcc.controller.admin.projectcode.vo.DccProjectCodePageReqVO;
import cn.iocoder.yudao.module.dcc.dal.dataobject.projectcode.DccProjectCodeDO;
import cn.iocoder.yudao.module.dcc.dal.mysql.projectcode.DccProjectCodeImportBatchMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.projectcode.DccProjectCodeImportRowMapper;
import cn.iocoder.yudao.module.dcc.dal.mysql.projectcode.DccProjectCodeMapper;
import cn.iocoder.yudao.module.dcc.enums.DccProjectCodeImportActionConstants;
import cn.iocoder.yudao.module.dcc.enums.DccProjectCodeImportStatusConstants;
import cn.iocoder.yudao.module.dcc.enums.DccProjectCodeStatusConstants;
import cn.iocoder.yudao.module.dcc.service.file.DccControlledFileQueryService;
import jakarta.annotation.Resource;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;

import cn.idev.excel.annotation.ExcelProperty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(DccProjectCodeServiceImpl.class)
class DccProjectCodeServiceImplTest extends BaseDbUnitTest {

    private static final List<String> EXPECTED_HEADERS = List.of(
            "文控", "项目名称", "项目代码", "类别", "委托生产",
            "项目组负责人", "项目工程师", "存放位置", "优先级");

    @Resource
    private DccProjectCodeService projectCodeService;
    @Resource
    private DccProjectCodeMapper projectCodeMapper;
    @Resource
    private DccProjectCodeImportBatchMapper importBatchMapper;
    @Resource
    private DccProjectCodeImportRowMapper importRowMapper;
    @MockitoBean
    private DccControlledFileQueryService controlledFileQueryService;

    @Test
    void previewAndConfirmShouldPreserveDisplayValuesAllowDuplicateCodeAndDisableMissingRows() throws Exception {
        DccProjectCodeDO legacy = DccProjectCodeDO.builder()
                .docControlNo("旧文控")
                .projectName("旧项目")
                .projectCode("OLD")
                .category("旧类别")
                .commissionedProduction("否")
                .projectLeader("旧负责人")
                .projectEngineer("旧工程师")
                .storageLocation("旧柜")
                .priority("旧")
                .status(DccProjectCodeStatusConstants.ENABLE)
                .build();
        projectCodeMapper.insert(legacy);

        MockMultipartFile file = workbook(
                row("√", "项目A", "DUP", "类别1", "/", "负责人A", "工程师A", 9, "新1"),
                row("文控B", "项目B", "DUP", "类别2", "√", "负责人B", "工程师B", "新2", "中"),
                row("文控C", "项目C", "", "类别3", "", "负责人C", "工程师C", 3, "√")
        );

        DccProjectCodeImportPreviewRespVO preview = projectCodeService.previewImport(file);

        assertEquals(DccProjectCodeImportStatusConstants.PREVIEWED, preview.getStatus());
        assertEquals(4, preview.getTotalCount());
        assertEquals(3, preview.getCreateCount());
        assertEquals(1, preview.getDisableCount());
        assertEquals(0, preview.getFailureCount());
        assertEquals(List.of(
                DccProjectCodeImportActionConstants.CREATE,
                DccProjectCodeImportActionConstants.CREATE,
                DccProjectCodeImportActionConstants.CREATE,
                DccProjectCodeImportActionConstants.DISABLE),
                preview.getRows().stream().map(DccProjectCodeImportRowRespVO::getImportAction).toList());

        projectCodeService.confirmImport(preview.getBatchId());

        DccProjectCodeDO projectA = projectCodeMapper.selectByProjectNameAndProjectCode("项目A", "DUP");
        assertNotNull(projectA);
        assertEquals("√", projectA.getDocControlNo());
        assertEquals("/", projectA.getCommissionedProduction());
        assertEquals("9", projectA.getStorageLocation());
        assertEquals(DccProjectCodeStatusConstants.ENABLE, projectA.getStatus());

        DccProjectCodeDO projectB = projectCodeMapper.selectByProjectNameAndProjectCode("项目B", "DUP");
        assertNotNull(projectB, "项目代码单列重复必须允许");

        DccProjectCodeDO blankCode = projectCodeMapper.selectByProjectNameAndProjectCode("项目C", "");
        assertNotNull(blankCode, "空项目代码应以空字符串参与匹配");
        assertEquals("3", blankCode.getStorageLocation());
        assertEquals("√", blankCode.getPriority());

        DccProjectCodeDO disabledLegacy = projectCodeMapper.selectById(legacy.getId());
        assertEquals(DccProjectCodeStatusConstants.DISABLE, disabledLegacy.getStatus());
    }

    @Test
    void previewAndConfirmShouldUpdateExistingByProjectNameAndProjectCode() throws Exception {
        DccProjectCodeDO existing = DccProjectCodeDO.builder()
                .docControlNo("旧文控")
                .projectName("项目A")
                .projectCode("CODE-A")
                .category("旧类别")
                .commissionedProduction("否")
                .projectLeader("旧负责人")
                .projectEngineer("旧工程师")
                .storageLocation("旧柜")
                .priority("低")
                .status(DccProjectCodeStatusConstants.DISABLE)
                .build();
        projectCodeMapper.insert(existing);

        MockMultipartFile file = workbook(
                row("新文控", "项目A", "CODE-A", "新类别", "√", "新负责人", "新工程师", "新N", "高")
        );

        DccProjectCodeImportPreviewRespVO preview = projectCodeService.previewImport(file);

        assertEquals(DccProjectCodeImportStatusConstants.PREVIEWED, preview.getStatus());
        assertEquals(1, preview.getUpdateCount());
        assertEquals(0, preview.getCreateCount());
        assertEquals(0, preview.getDisableCount());

        projectCodeService.confirmImport(preview.getBatchId());

        DccProjectCodeDO updated = projectCodeMapper.selectById(existing.getId());
        assertEquals("新文控", updated.getDocControlNo());
        assertEquals("新类别", updated.getCategory());
        assertEquals("√", updated.getCommissionedProduction());
        assertEquals("新N", updated.getStorageLocation());
        assertEquals(DccProjectCodeStatusConstants.ENABLE, updated.getStatus());
    }

    @Test
    void previewShouldRejectHeaderMismatchEmptyFileAndDuplicateMatchKey() throws Exception {
        MockMultipartFile wrongHeader = workbook(List.of("文控", "项目名称", "错误列"), row("DCC", "项目A", "A"));
        IllegalStateException headerException = assertThrows(IllegalStateException.class,
                () -> projectCodeService.previewImport(wrongHeader));
        assertTrue(headerException.getMessage().contains("DCC_PROJECT_CODE_IMPORT_HEADER_INVALID"));

        MockMultipartFile emptyFile = workbook();
        IllegalStateException emptyException = assertThrows(IllegalStateException.class,
                () -> projectCodeService.previewImport(emptyFile));
        assertTrue(emptyException.getMessage().contains("DCC_PROJECT_CODE_IMPORT_EMPTY"));

        MockMultipartFile duplicateKeyFile = workbook(
                row("文控A", "项目A", "CODE-A", "类别", "", "", "", "", ""),
                row("文控B", "项目A", "CODE-A", "类别", "", "", "", "", "")
        );
        DccProjectCodeImportPreviewRespVO preview = projectCodeService.previewImport(duplicateKeyFile);

        assertEquals(DccProjectCodeImportStatusConstants.FAILED, preview.getStatus());
        assertEquals(1, preview.getFailureCount());
        assertEquals(DccProjectCodeImportActionConstants.INVALID, preview.getRows().get(1).getImportAction());
        assertTrue(preview.getRows().get(1).getFailureReason().contains("项目名称+项目代码"));

        IllegalStateException confirmException = assertThrows(IllegalStateException.class,
                () -> projectCodeService.confirmImport(preview.getBatchId()));
        assertTrue(confirmException.getMessage().contains("DCC_PROJECT_CODE_IMPORT_BATCH_NOT_CONFIRMABLE"));
    }

    @Test
    void exportShouldUseRequiredHeaderOrderAndOriginalValues() throws Exception {
        projectCodeMapper.insert(DccProjectCodeDO.builder()
                .docControlNo("/")
                .projectName("项目A")
                .projectCode("")
                .category("类别")
                .commissionedProduction("√")
                .projectLeader("负责人")
                .projectEngineer("工程师")
                .storageLocation("新N")
                .priority("高")
                .status(DccProjectCodeStatusConstants.ENABLE)
                .build());

        DccProjectCodePageReqVO reqVO = new DccProjectCodePageReqVO();
        List<DccProjectCodeExportExcelVO> exports = projectCodeService.getExportList(reqVO);

        assertEquals(1, exports.size());
        assertEquals("/", exports.get(0).getDocControlNo());
        assertEquals("", exports.get(0).getProjectCode());
        assertEquals("√", exports.get(0).getCommissionedProduction());
        assertEquals("新N", exports.get(0).getStorageLocation());
        assertEquals(EXPECTED_HEADERS, readExcelHeaders(DccProjectCodeExportExcelVO.class));
    }

    @Test
    void importRowsShouldPersistPreviewEvidence() throws Exception {
        DccProjectCodeImportPreviewRespVO preview = projectCodeService.previewImport(workbook(
                row("文控A", "项目A", "CODE-A", "类别", "", "", "", "", "")
        ));

        assertNotNull(importBatchMapper.selectById(preview.getBatchId()));
        assertEquals(1, importRowMapper.selectListByBatchId(preview.getBatchId()).size());
    }

    private static List<String> readExcelHeaders(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
                .map(DccProjectCodeServiceImplTest::excelHeader)
                .toList();
    }

    private static String excelHeader(Field field) {
        ExcelProperty annotation = field.getAnnotation(ExcelProperty.class);
        assertNotNull(annotation, field.getName() + " must declare @ExcelProperty");
        return annotation.value()[0];
    }

    private static MockMultipartFile workbook(Object[]... rows) throws Exception {
        return workbook(EXPECTED_HEADERS, rows);
    }

    private static MockMultipartFile workbook(List<String> headers, Object[]... rows) throws Exception {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Sheet1");
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                headerRow.createCell(i).setCellValue(headers.get(i));
            }
            for (int rowIndex = 0; rowIndex < rows.length; rowIndex++) {
                Row sheetRow = sheet.createRow(rowIndex + 1);
                Object[] values = rows[rowIndex];
                for (int colIndex = 0; colIndex < values.length; colIndex++) {
                    Cell cell = sheetRow.createCell(colIndex);
                    Object value = values[colIndex];
                    if (value instanceof Number number) {
                        cell.setCellValue(number.doubleValue());
                    } else {
                        cell.setCellValue(value == null ? "" : String.valueOf(value));
                    }
                }
            }
            workbook.write(outputStream);
            return new MockMultipartFile("file", "项目代码.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    outputStream.toByteArray());
        }
    }

    private static Object[] row(Object... values) {
        return values;
    }
}
