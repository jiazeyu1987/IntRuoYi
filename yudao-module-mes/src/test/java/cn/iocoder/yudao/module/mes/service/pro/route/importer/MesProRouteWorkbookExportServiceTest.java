package cn.iocoder.yudao.module.mes.service.pro.route.importer;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.mes.controller.admin.pro.route.vo.MesProRoutePageReqVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.item.MesMdItemDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationMachineDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationWorkerDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProcessDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductBomDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.route.MesProRouteProductDO;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.item.MesMdItemMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMachineMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationWorkerMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductBomMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.route.MesProRouteProductMapper;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MesProRouteWorkbookExportServiceTest {

    @Mock
    private MesProRouteMapper routeMapper;
    @Mock
    private MesProRouteProcessMapper routeProcessMapper;
    @Mock
    private MesProRouteProductMapper routeProductMapper;
    @Mock
    private MesProRouteProductBomMapper routeProductBomMapper;
    @Mock
    private MesProProcessMapper processMapper;
    @Mock
    private MesMdItemMapper itemMapper;
    @Mock
    private MesMdWorkstationMapper workstationMapper;
    @Mock
    private MesMdWorkstationMachineMapper workstationMachineMapper;
    @Mock
    private MesMdWorkstationWorkerMapper workstationWorkerMapper;
    @Mock
    private MesDvMachineryMapper machineryMapper;
    @Mock
    private MesDvMachineryProcessMapper machineryProcessMapper;

    @InjectMocks
    private MesProRouteWorkbookExportServiceImpl exportService;

    @Test
    void exportWorkbook_writesFiveImportableSheetsWithRouteChildrenAndResources() throws Exception {
        MesProRouteDO route = MesProRouteDO.builder()
                .id(10L).code("ROUTE-001").name("标准路线").status(0)
                .description("路线说明").remark("[owner]张三[/owner]\n路线备注").build();
        MesProRouteProcessDO routeProcess = MesProRouteProcessDO.builder()
                .id(20L).routeId(10L).processId(30L).sort(1).linkType(0).prepareTime(5)
                .waitTime(3).colorCode("#1677ff").keyFlag(true).checkFlag(false)
                .batchRecordReportId("report-001").remark("工序备注").build();
        MesProProcessDO process = MesProProcessDO.builder()
                .id(30L).code("PROC-001").name("裁切").build();
        MesMdItemDO product = MesMdItemDO.builder()
                .id(40L).code("ITEM-P").name("产品").specification("P-SPEC").build();
        MesMdItemDO bom = MesMdItemDO.builder()
                .id(41L).code("ITEM-B").name("BOM物料").specification("B-SPEC").build();
        MesProRouteProductDO routeProduct = MesProRouteProductDO.builder()
                .id(50L).routeId(10L).itemId(40L).quantity(100)
                .productionTime(new BigDecimal("60.50")).timeUnitType("MINUTE").remark("产品备注").build();
        MesProRouteProductBomDO routeProductBom = MesProRouteProductBomDO.builder()
                .id(60L).routeId(10L).processId(30L).productId(40L).itemId(41L)
                .quantity(new BigDecimal("1.25")).remark("BOM备注").build();
        MesMdWorkstationDO workstation = MesMdWorkstationDO.builder()
                .id(70L).code("WS-001").name("工作站").processId(30L)
                .shiftHours(new BigDecimal("10.5"))
                .singleStandardHourlyCapacity(new BigDecimal("12.5")).build();
        MesMdWorkstationMachineDO workstationMachine = MesMdWorkstationMachineDO.builder()
                .id(80L).workstationId(70L).machineryId(90L).quantity(2).build();
        MesMdWorkstationWorkerDO worker = MesMdWorkstationWorkerDO.builder()
                .id(81L).workstationId(70L).quantity(3).build();
        MesDvMachineryDO machinery = MesDvMachineryDO.builder()
                .id(90L).code("M-001").name("设备").build();
        MesDvMachineryProcessDO machineryProcess = MesDvMachineryProcessDO.builder()
                .id(91L).machineryId(90L).processId(30L)
                .standardHourlyCapacity(new BigDecimal("25.5")).build();

        when(routeMapper.selectPage(any(MesProRoutePageReqVO.class)))
                .thenReturn(new PageResult<>(List.of(route), 1L));
        when(routeProcessMapper.selectListByRouteIds(eq(Set.of(10L)))).thenReturn(List.of(routeProcess));
        when(routeProductMapper.selectListByRouteIds(eq(Set.of(10L)))).thenReturn(List.of(routeProduct));
        when(routeProductBomMapper.selectList(eq(10L), eq(null), eq(null))).thenReturn(List.of(routeProductBom));
        when(processMapper.selectListByIds(eq(Set.of(30L)))).thenReturn(List.of(process));
        when(itemMapper.selectListByIds(eq(Set.of(40L, 41L)))).thenReturn(List.of(product, bom));
        when(workstationMapper.selectListByProcessIds(eq(Set.of(30L)))).thenReturn(List.of(workstation));
        when(workstationMachineMapper.selectListByWorkstationIds(eq(Set.of(70L))))
                .thenReturn(List.of(workstationMachine));
        when(workstationWorkerMapper.selectListByWorkstationIds(eq(Set.of(70L)))).thenReturn(List.of(worker));
        when(machineryMapper.selectBatchIds(eq(Set.of(90L)))).thenReturn(List.of(machinery));
        when(machineryProcessMapper.selectListByMachineryIds(eq(Set.of(90L)))).thenReturn(List.of(machineryProcess));

        byte[] bytes = exportService.exportWorkbook(new MesProRoutePageReqVO());

        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            assertEquals(5, workbook.getNumberOfSheets());
            assertEquals("工艺路线", workbook.getSheetName(0));
            assertEquals("路线工序", workbook.getSheetName(1));
            assertEquals("产品绑定", workbook.getSheetName(2));
            assertEquals("工序BOM", workbook.getSheetName(3));
            assertEquals("工序资源", workbook.getSheetName(4));
            assertEquals("路线编码", workbook.getSheet("工艺路线").getRow(0).getCell(0).getStringCellValue());
            assertEquals("ROUTE-001", workbook.getSheet("工艺路线").getRow(1).getCell(0).getStringCellValue());
            assertEquals("PROC-001", workbook.getSheet("路线工序").getRow(1).getCell(2).getStringCellValue());
            assertEquals("ITEM-P", workbook.getSheet("产品绑定").getRow(1).getCell(1).getStringCellValue());
            assertEquals("ITEM-B", workbook.getSheet("工序BOM").getRow(1).getCell(3).getStringCellValue());
            assertEquals("M-001", workbook.getSheet("工序资源").getRow(1).getCell(8).getStringCellValue());
        }
    }
}
