package cn.iocoder.yudao.module.mes.service.pro.route.importer;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.MesProRouteSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.process.MesProRouteProcessSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.product.MesProRouteProductSaveReqVO;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.productbom.MesProRouteProductBomSaveReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationMachineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMachineMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProcessService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProductBomService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteProductService;
import cn.iocoder.yudao.module.mes.service.pro.route.MesProRouteService;
import jakarta.annotation.Resource;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_IMPORT_FILE_EMPTY;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_IMPORT_INVALID_EXCEL;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_IMPORT_ROUTE_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_IMPORT_ROUTE_EXISTS;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_IMPORT_WORKBOOK_CELL_REQUIRED;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_IMPORT_WORKBOOK_DUPLICATE;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_IMPORT_WORKBOOK_HEADERS_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_IMPORT_WORKBOOK_MASTER_MISSING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_IMPORT_WORKBOOK_RESOURCE_INVALID;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_IMPORT_WORKBOOK_SHEET_MISSING;
import static cn.iocoder.yudao.module.mes.enums.ErrorCodeConstants.PRO_ROUTE_IMPORT_WORKBOOK_STATUS_INVALID;
import static cn.iocoder.yudao.module.mes.service.pro.route.importer.MesProRouteWorkbookConstants.BOM_HEADERS;
import static cn.iocoder.yudao.module.mes.service.pro.route.importer.MesProRouteWorkbookConstants.BOM_SHEET;
import static cn.iocoder.yudao.module.mes.service.pro.route.importer.MesProRouteWorkbookConstants.PROCESS_HEADERS;
import static cn.iocoder.yudao.module.mes.service.pro.route.importer.MesProRouteWorkbookConstants.PROCESS_SHEET;
import static cn.iocoder.yudao.module.mes.service.pro.route.importer.MesProRouteWorkbookConstants.PRODUCT_HEADERS;
import static cn.iocoder.yudao.module.mes.service.pro.route.importer.MesProRouteWorkbookConstants.PRODUCT_SHEET;
import static cn.iocoder.yudao.module.mes.service.pro.route.importer.MesProRouteWorkbookConstants.RESOURCE_HEADERS;
import static cn.iocoder.yudao.module.mes.service.pro.route.importer.MesProRouteWorkbookConstants.RESOURCE_SHEET;
import static cn.iocoder.yudao.module.mes.service.pro.route.importer.MesProRouteWorkbookConstants.ROUTE_HEADERS;
import static cn.iocoder.yudao.module.mes.service.pro.route.importer.MesProRouteWorkbookConstants.ROUTE_SHEET;

@Service
@Validated
public class MesProRouteWorkbookImportServiceImpl implements MesProRouteWorkbookImportService {

    @Resource
    private MesProRouteMapper routeMapper;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesMdItemMapper itemMapper;
    @Resource
    private MesMdWorkstationMapper workstationMapper;
    @Resource
    private MesMdWorkstationMachineMapper workstationMachineMapper;
    @Resource
    private MesDvMachineryMapper machineryMapper;
    @Resource
    private MesProRouteService routeService;
    @Resource
    private MesProRouteProcessService routeProcessService;
    @Resource
    private MesProRouteProductService routeProductService;
    @Resource
    private MesProRouteProductBomService routeProductBomService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MesProRouteWorkbookImportResult importWorkbook(MultipartFile file) {
        validateFile(file);
        ParsedWorkbook workbook = parse(file);
        ResolvedWorkbook resolved = resolveAndValidate(workbook);

        Map<String, Long> routeIdByCode = new LinkedHashMap<>();
        Map<String, Long> processIdByCode = new HashMap<>();
        for (RouteProcessRow processRow : workbook.processes()) {
            processIdByCode.put(processRow.processCode(), resolved.processByCode().get(processRow.processCode()).getId());
        }

        for (RouteRow routeRow : workbook.routes()) {
            MesProRouteSaveReqVO reqVO = new MesProRouteSaveReqVO();
            reqVO.setCode(routeRow.code());
            reqVO.setName(routeRow.name());
            reqVO.setOwnerName(routeRow.ownerName());
            reqVO.setDescription(routeRow.description());
            reqVO.setRemark(routeRow.remark());
            routeIdByCode.put(routeRow.code(), routeService.createRoute(reqVO));
        }
        for (RouteProcessRow row : workbook.processes()) {
            MesProRouteProcessSaveReqVO reqVO = new MesProRouteProcessSaveReqVO();
            reqVO.setRouteId(routeIdByCode.get(row.routeCode()));
            reqVO.setProcessId(processIdByCode.get(row.processCode()));
            reqVO.setSort(row.sort());
            reqVO.setLinkType(row.linkType());
            reqVO.setPrepareTime(row.prepareTime());
            reqVO.setWaitTime(row.waitTime());
            reqVO.setColorCode(row.colorCode());
            reqVO.setKeyFlag(row.keyFlag());
            reqVO.setCheckFlag(row.checkFlag());
            reqVO.setBatchRecordReportId(row.batchRecordReportId());
            reqVO.setRemark(row.remark());
            routeProcessService.createRouteProcess(reqVO);
        }
        for (RouteProductRow row : workbook.products()) {
            MesProRouteProductSaveReqVO reqVO = new MesProRouteProductSaveReqVO();
            reqVO.setRouteId(routeIdByCode.get(row.routeCode()));
            reqVO.setItemId(resolved.itemByCode().get(row.productCode()).getId());
            reqVO.setQuantity(row.quantity());
            reqVO.setProductionTime(row.productionTime());
            reqVO.setTimeUnitType(row.timeUnitType());
            reqVO.setRemark(row.remark());
            routeProductService.createRouteProduct(reqVO);
        }
        for (RouteBomRow row : workbook.boms()) {
            MesProRouteProductBomSaveReqVO reqVO = new MesProRouteProductBomSaveReqVO();
            reqVO.setRouteId(routeIdByCode.get(row.routeCode()));
            reqVO.setProcessId(resolved.processByCode().get(row.processCode()).getId());
            reqVO.setProductId(resolved.itemByCode().get(row.productCode()).getId());
            reqVO.setItemId(resolved.itemByCode().get(row.bomItemCode()).getId());
            reqVO.setQuantity(row.quantity());
            reqVO.setRemark(row.remark());
            routeProductBomService.createRouteProductBom(reqVO);
        }
        for (RouteRow routeRow : workbook.routes()) {
            if (CommonStatusEnum.ENABLE.getStatus().equals(routeRow.status())) {
                routeService.updateRouteStatus(routeIdByCode.get(routeRow.code()), routeRow.status());
            }
        }

        MesProRouteWorkbookImportResult result = new MesProRouteWorkbookImportResult();
        result.setRouteCount(workbook.routes().size());
        result.setRouteProcessCount(workbook.processes().size());
        result.setRouteProductCount(workbook.products().size());
        result.setRouteProductBomCount(workbook.boms().size());
        result.setResourceCount(workbook.resources().size());
        result.setRouteCodes(new ArrayList<>(routeIdByCode.keySet()));
        return result;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw exception(PRO_ROUTE_IMPORT_FILE_EMPTY);
        }
    }

    private ParsedWorkbook parse(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(inputStream)) {
            DataFormatter formatter = new DataFormatter();
            return new ParsedWorkbook(
                    parseRoutes(requiredSheet(workbook, ROUTE_SHEET), formatter),
                    parseProcesses(requiredSheet(workbook, PROCESS_SHEET), formatter),
                    parseProducts(requiredSheet(workbook, PRODUCT_SHEET), formatter),
                    parseBoms(requiredSheet(workbook, BOM_SHEET), formatter),
                    parseResources(requiredSheet(workbook, RESOURCE_SHEET), formatter));
        } catch (ServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            throw exception(PRO_ROUTE_IMPORT_INVALID_EXCEL);
        }
    }

    private Sheet requiredSheet(Workbook workbook, String sheetName) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            throw exception(PRO_ROUTE_IMPORT_WORKBOOK_SHEET_MISSING, sheetName);
        }
        return sheet;
    }

    private List<RouteRow> parseRoutes(Sheet sheet, DataFormatter formatter) {
        validateHeaders(sheet, ROUTE_SHEET, ROUTE_HEADERS, formatter);
        List<RouteRow> rows = new ArrayList<>();
        Set<String> routeCodes = new LinkedHashSet<>();
        for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (isBlankRow(row, ROUTE_HEADERS.size(), formatter)) {
                continue;
            }
            String routeCode = requiredCell(sheet, row, 0, "路线编码", formatter);
            if (!routeCodes.add(routeCode)) {
                throw exception(PRO_ROUTE_IMPORT_ROUTE_DUPLICATE, routeCode);
            }
            Integer status = parseStatus(requiredCell(sheet, row, 2, "状态", formatter));
            rows.add(new RouteRow(routeCode, requiredCell(sheet, row, 1, "路线名称", formatter), status,
                    cell(row, 3, formatter), cell(row, 4, formatter), cell(row, 5, formatter)));
        }
        return rows;
    }

    private List<RouteProcessRow> parseProcesses(Sheet sheet, DataFormatter formatter) {
        validateHeaders(sheet, PROCESS_SHEET, PROCESS_HEADERS, formatter);
        List<RouteProcessRow> rows = new ArrayList<>();
        Set<String> routeSortKeys = new LinkedHashSet<>();
        Set<String> routeProcessKeys = new LinkedHashSet<>();
        for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (isBlankRow(row, PROCESS_HEADERS.size(), formatter)) {
                continue;
            }
            String routeCode = requiredCell(sheet, row, 0, "路线编码", formatter);
            Integer sort = parseInteger(requiredCell(sheet, row, 1, "序号", formatter), PROCESS_SHEET, row);
            String processCode = requiredCell(sheet, row, 2, "工序编码", formatter);
            if (!routeSortKeys.add(routeCode + ":" + sort)) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_DUPLICATE, routeCode + " 工序序号 " + sort);
            }
            if (!routeProcessKeys.add(routeCode + ":" + processCode)) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_DUPLICATE, routeCode + " 工序 " + processCode);
            }
            rows.add(new RouteProcessRow(routeCode, sort, processCode, cell(row, 4, formatter),
                    parseIntegerOrNull(cell(row, 5, formatter), PROCESS_SHEET, row),
                    parseIntegerOrNull(cell(row, 6, formatter), PROCESS_SHEET, row),
                    parseIntegerOrNull(cell(row, 7, formatter), PROCESS_SHEET, row),
                    cell(row, 8, formatter), parseBoolean(cell(row, 9, formatter)),
                    parseBoolean(cell(row, 10, formatter)), cell(row, 11, formatter), cell(row, 12, formatter)));
        }
        return rows;
    }

    private List<RouteProductRow> parseProducts(Sheet sheet, DataFormatter formatter) {
        validateHeaders(sheet, PRODUCT_SHEET, PRODUCT_HEADERS, formatter);
        List<RouteProductRow> rows = new ArrayList<>();
        Set<String> keys = new LinkedHashSet<>();
        for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (isBlankRow(row, PRODUCT_HEADERS.size(), formatter)) {
                continue;
            }
            String routeCode = requiredCell(sheet, row, 0, "路线编码", formatter);
            String productCode = requiredCell(sheet, row, 1, "产品编码", formatter);
            if (!keys.add(routeCode + ":" + productCode)) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_DUPLICATE, routeCode + " 产品 " + productCode);
            }
            rows.add(new RouteProductRow(routeCode, productCode, parseIntegerOrNull(cell(row, 4, formatter), PRODUCT_SHEET, row),
                    parseBigDecimalOrNull(cell(row, 5, formatter)), cell(row, 6, formatter), cell(row, 7, formatter)));
        }
        return rows;
    }

    private List<RouteBomRow> parseBoms(Sheet sheet, DataFormatter formatter) {
        validateHeaders(sheet, BOM_SHEET, BOM_HEADERS, formatter);
        List<RouteBomRow> rows = new ArrayList<>();
        Set<String> keys = new LinkedHashSet<>();
        for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (isBlankRow(row, BOM_HEADERS.size(), formatter)) {
                continue;
            }
            String routeCode = requiredCell(sheet, row, 0, "路线编码", formatter);
            String processCode = requiredCell(sheet, row, 1, "工序编码", formatter);
            String productCode = requiredCell(sheet, row, 2, "产品编码", formatter);
            String bomItemCode = requiredCell(sheet, row, 3, "BOM物料编码", formatter);
            if (!keys.add(routeCode + ":" + processCode + ":" + productCode + ":" + bomItemCode)) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_DUPLICATE,
                        routeCode + " 工序 " + processCode + " 产品 " + productCode + " BOM " + bomItemCode);
            }
            rows.add(new RouteBomRow(routeCode, processCode, productCode, bomItemCode,
                    parseBigDecimalOrNull(cell(row, 6, formatter)), cell(row, 7, formatter)));
        }
        return rows;
    }

    private List<RouteResourceRow> parseResources(Sheet sheet, DataFormatter formatter) {
        validateHeaders(sheet, RESOURCE_SHEET, RESOURCE_HEADERS, formatter);
        List<RouteResourceRow> rows = new ArrayList<>();
        for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (isBlankRow(row, RESOURCE_HEADERS.size(), formatter)) {
                continue;
            }
            rows.add(new RouteResourceRow(
                    requiredCell(sheet, row, 0, "路线编码", formatter),
                    requiredCell(sheet, row, 1, "工序编码", formatter),
                    requiredCell(sheet, row, 2, "工作站编码", formatter),
                    cell(row, 8, formatter)));
        }
        return rows;
    }

    private ResolvedWorkbook resolveAndValidate(ParsedWorkbook workbook) {
        Map<String, RouteRow> routeByCode = new LinkedHashMap<>();
        for (RouteRow route : workbook.routes()) {
            if (routeMapper.selectByCode(route.code()) != null) {
                throw exception(PRO_ROUTE_IMPORT_ROUTE_EXISTS, route.code());
            }
            routeByCode.put(route.code(), route);
        }
        Map<String, MesProProcessDO> processByCode = new HashMap<>();
        Map<String, MesMdItemDO> itemByCode = new HashMap<>();
        validateProcesses(workbook, routeByCode, processByCode);
        validateProducts(workbook, routeByCode, itemByCode);
        validateBoms(workbook, routeByCode, processByCode, itemByCode);
        validateResources(workbook, routeByCode, processByCode);
        return new ResolvedWorkbook(processByCode, itemByCode);
    }

    private void validateProcesses(ParsedWorkbook workbook, Map<String, RouteRow> routeByCode,
                                   Map<String, MesProProcessDO> processByCode) {
        for (RouteProcessRow row : workbook.processes()) {
            requireRoute(routeByCode, row.routeCode());
            MesProProcessDO process = processByCode.computeIfAbsent(row.processCode(), code -> processMapper.selectByCode(code));
            if (process == null) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_MASTER_MISSING, "工序 " + row.processCode());
            }
            if (row.nextProcessCode() != null) {
                MesProProcessDO nextProcess = processByCode.computeIfAbsent(row.nextProcessCode(),
                        code -> processMapper.selectByCode(code));
                if (nextProcess == null) {
                    throw exception(PRO_ROUTE_IMPORT_WORKBOOK_MASTER_MISSING, "下一工序 " + row.nextProcessCode());
                }
            }
        }
        validateProcessChain(workbook.processes());
    }

    private void validateProcessChain(List<RouteProcessRow> processRows) {
        Map<String, List<RouteProcessRow>> processRowsByRoute = new LinkedHashMap<>();
        for (RouteProcessRow row : processRows) {
            processRowsByRoute.computeIfAbsent(row.routeCode(), key -> new ArrayList<>()).add(row);
        }
        for (Map.Entry<String, List<RouteProcessRow>> entry : processRowsByRoute.entrySet()) {
            List<RouteProcessRow> sortedRows = entry.getValue().stream()
                    .sorted(Comparator.comparing(RouteProcessRow::sort))
                    .toList();
            for (int i = 0; i < sortedRows.size(); i++) {
                RouteProcessRow row = sortedRows.get(i);
                String expectedNextProcessCode = i + 1 < sortedRows.size() ? sortedRows.get(i + 1).processCode() : null;
                if (!Objects.equals(row.nextProcessCode(), expectedNextProcessCode)) {
                    throw exception(PRO_ROUTE_IMPORT_WORKBOOK_RESOURCE_INVALID,
                            "路线 " + entry.getKey() + " 序号 " + row.sort() + " 下一工序编码应为 "
                                    + (expectedNextProcessCode == null ? "空" : expectedNextProcessCode));
                }
            }
        }
    }

    private void validateProducts(ParsedWorkbook workbook, Map<String, RouteRow> routeByCode,
                                  Map<String, MesMdItemDO> itemByCode) {
        for (RouteProductRow row : workbook.products()) {
            requireRoute(routeByCode, row.routeCode());
            MesMdItemDO item = itemByCode.computeIfAbsent(row.productCode(), code -> itemMapper.selectByCode(code));
            if (item == null) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_MASTER_MISSING, "产品 " + row.productCode());
            }
        }
    }

    private void validateBoms(ParsedWorkbook workbook, Map<String, RouteRow> routeByCode,
                              Map<String, MesProProcessDO> processByCode, Map<String, MesMdItemDO> itemByCode) {
        for (RouteBomRow row : workbook.boms()) {
            requireRoute(routeByCode, row.routeCode());
            if (processByCode.computeIfAbsent(row.processCode(), code -> processMapper.selectByCode(code)) == null) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_MASTER_MISSING, "工序 " + row.processCode());
            }
            if (itemByCode.computeIfAbsent(row.productCode(), code -> itemMapper.selectByCode(code)) == null) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_MASTER_MISSING, "产品 " + row.productCode());
            }
            if (itemByCode.computeIfAbsent(row.bomItemCode(), code -> itemMapper.selectByCode(code)) == null) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_MASTER_MISSING, "BOM物料 " + row.bomItemCode());
            }
        }
    }

    private void validateResources(ParsedWorkbook workbook, Map<String, RouteRow> routeByCode,
                                   Map<String, MesProProcessDO> processByCode) {
        for (RouteResourceRow row : workbook.resources()) {
            requireRoute(routeByCode, row.routeCode());
            MesProProcessDO process = processByCode.computeIfAbsent(row.processCode(), code -> processMapper.selectByCode(code));
            if (process == null) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_MASTER_MISSING, "工序 " + row.processCode());
            }
            MesMdWorkstationDO workstation = workstationMapper.selectByCode(row.workstationCode());
            if (workstation == null) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_MASTER_MISSING, "工作站 " + row.workstationCode());
            }
            if (!process.getId().equals(workstation.getProcessId())) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_RESOURCE_INVALID,
                        "工作站 " + row.workstationCode() + " 未绑定工序 " + row.processCode());
            }
            if (row.machineryCode() == null) {
                continue;
            }
            MesDvMachineryDO machinery = machineryMapper.selectByCode(row.machineryCode());
            if (machinery == null) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_MASTER_MISSING, "设备 " + row.machineryCode());
            }
            MesMdWorkstationMachineDO binding = workstationMachineMapper
                    .selectByWorkstationIdAndMachineryId(workstation.getId(), machinery.getId());
            if (binding == null) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_RESOURCE_INVALID,
                        "工作站 " + row.workstationCode() + " 未绑定设备 " + row.machineryCode());
            }
        }
    }

    private void requireRoute(Map<String, RouteRow> routeByCode, String routeCode) {
        if (!routeByCode.containsKey(routeCode)) {
            throw exception(PRO_ROUTE_IMPORT_WORKBOOK_MASTER_MISSING, "路线 " + routeCode);
        }
    }

    private void validateHeaders(Sheet sheet, String sheetName, List<String> headers, DataFormatter formatter) {
        Row row = sheet.getRow(0);
        if (row == null) {
            throw exception(PRO_ROUTE_IMPORT_WORKBOOK_HEADERS_INVALID, sheetName);
        }
        for (int i = 0; i < headers.size(); i++) {
            if (!headers.get(i).equals(cell(row, i, formatter))) {
                throw exception(PRO_ROUTE_IMPORT_WORKBOOK_HEADERS_INVALID, sheetName);
            }
        }
    }

    private boolean isBlankRow(Row row, int columnCount, DataFormatter formatter) {
        if (row == null) {
            return true;
        }
        for (int i = 0; i < columnCount; i++) {
            String value = cell(row, i, formatter);
            if (value != null && !value.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String requiredCell(Sheet sheet, Row row, int index, String label, DataFormatter formatter) {
        String value = cell(row, index, formatter);
        if (value == null || value.isBlank()) {
            throw exception(PRO_ROUTE_IMPORT_WORKBOOK_CELL_REQUIRED, sheet.getSheetName(), row.getRowNum() + 1, label);
        }
        return value;
    }

    private String cell(Row row, int index, DataFormatter formatter) {
        if (row == null) {
            return "";
        }
        String value = formatter.formatCellValue(row.getCell(index));
        return value == null || value.isBlank() ? null : value.trim();
    }

    private Integer parseStatus(String value) {
        Integer status = parseInteger(value, ROUTE_SHEET, null);
        if (!CommonStatusEnum.ENABLE.getStatus().equals(status) && !CommonStatusEnum.DISABLE.getStatus().equals(status)) {
            throw exception(PRO_ROUTE_IMPORT_WORKBOOK_STATUS_INVALID, value);
        }
        return status;
    }

    private Integer parseIntegerOrNull(String value, String sheetName, Row row) {
        return value == null ? null : parseInteger(value, sheetName, row);
    }

    private Integer parseInteger(String value, String sheetName, Row row) {
        try {
            return new BigDecimal(value).intValueExact();
        } catch (Exception ex) {
            String location = row == null ? sheetName : sheetName + " 第 " + (row.getRowNum() + 1) + " 行";
            throw exception(PRO_ROUTE_IMPORT_WORKBOOK_RESOURCE_INVALID, location + " 数字无效：" + value);
        }
    }

    private BigDecimal parseBigDecimalOrNull(String value) {
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (Exception ex) {
            throw exception(PRO_ROUTE_IMPORT_WORKBOOK_RESOURCE_INVALID, "数字无效：" + value);
        }
    }

    private Boolean parseBoolean(String value) {
        if (value == null) {
            return Boolean.FALSE;
        }
        return "true".equalsIgnoreCase(value) || "是".equals(value) || "1".equals(value);
    }

    private record ParsedWorkbook(List<RouteRow> routes,
                                  List<RouteProcessRow> processes,
                                  List<RouteProductRow> products,
                                  List<RouteBomRow> boms,
                                  List<RouteResourceRow> resources) {
    }

    private record ResolvedWorkbook(Map<String, MesProProcessDO> processByCode,
                                    Map<String, MesMdItemDO> itemByCode) {
    }

    private record RouteRow(String code, String name, Integer status, String ownerName, String description, String remark) {
    }

    private record RouteProcessRow(String routeCode, Integer sort, String processCode, String nextProcessCode,
                                   Integer linkType, Integer prepareTime, Integer waitTime, String colorCode,
                                   Boolean keyFlag, Boolean checkFlag, String batchRecordReportId, String remark) {
    }

    private record RouteProductRow(String routeCode, String productCode, Integer quantity, BigDecimal productionTime,
                                   String timeUnitType, String remark) {
    }

    private record RouteBomRow(String routeCode, String processCode, String productCode, String bomItemCode,
                               BigDecimal quantity, String remark) {
    }

    private record RouteResourceRow(String routeCode, String processCode, String workstationCode, String machineryCode) {
    }
}
