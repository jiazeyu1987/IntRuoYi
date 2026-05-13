package cn.iocoder.yudao.module.mes.service.md.workstation.importer;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.mes.controller.admin.md.workstation.vo.BalloonProcessDeviceMappingImportRespVO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.dv.machinery.MesDvMachineryTypeDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkshopDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.md.workstation.MesMdWorkstationDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.pro.process.MesProProcessDO;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryProcessMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.dv.machinery.MesDvMachineryTypeMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMachineMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkstationMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.md.workstation.MesMdWorkshopMapper;
import cn.iocoder.yudao.module.mes.dal.mysql.pro.process.MesProProcessMapper;
import cn.iocoder.yudao.module.mes.dal.dataobject.wm.warehouse.MesWmWarehouseAreaDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.wm.warehouse.MesWmWarehouseDO;
import cn.iocoder.yudao.module.mes.dal.dataobject.wm.warehouse.MesWmWarehouseLocationDO;
import cn.iocoder.yudao.module.mes.service.dv.machinery.Sheet1MachineryProcessExcelParser;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkshopService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationMachineService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationServiceImpl;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationToolService;
import cn.iocoder.yudao.module.mes.service.md.workstation.MesMdWorkstationWorkerService;
import cn.iocoder.yudao.module.mes.service.pro.process.MesProProcessService;
import cn.iocoder.yudao.module.mes.service.wm.barcode.MesWmBarcodeService;
import cn.iocoder.yudao.module.mes.service.wm.warehouse.MesWmWarehouseAreaService;
import cn.iocoder.yudao.module.mes.service.wm.warehouse.MesWmWarehouseLocationService;
import cn.iocoder.yudao.module.mes.service.wm.warehouse.MesWmWarehouseService;
import jakarta.annotation.Resource;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@Import({
        BalloonProcessDeviceMappingImportServiceImpl.class,
        MesMdWorkstationServiceImpl.class,
        Sheet1MachineryProcessExcelParser.class
})
class BalloonProcessDeviceMappingImportServiceImplTest extends BaseDbUnitTest {

    @Resource
    private BalloonProcessDeviceMappingImportServiceImpl importService;
    @Resource
    private MesProProcessMapper processMapper;
    @Resource
    private MesMdWorkshopMapper workshopMapper;
    @Resource
    private MesMdWorkstationMapper workstationMapper;
    @Resource
    private MesDvMachineryMapper machineryMapper;
    @Resource
    private MesDvMachineryTypeMapper machineryTypeMapper;
    @Resource
    private MesDvMachineryProcessMapper machineryProcessMapper;
    @Resource
    private MesMdWorkstationMachineMapper workstationMachineMapper;

    @MockitoBean
    private MesMdWorkshopService workshopService;
    @MockitoBean
    private MesMdWorkstationMachineService workstationMachineService;
    @MockitoBean
    private MesMdWorkstationToolService workstationToolService;
    @MockitoBean
    private MesMdWorkstationWorkerService workstationWorkerService;
    @MockitoBean
    private MesWmWarehouseService warehouseService;
    @MockitoBean
    private MesWmWarehouseLocationService locationService;
    @MockitoBean
    private MesWmWarehouseAreaService areaService;
    @MockitoBean
    private MesWmBarcodeService barcodeService;
    @MockitoBean
    private MesProProcessService processService;

    @Test
    void importMapping_reusesExistingWorkstation_createsMissingWorkstation_andBuildsBindings() throws Exception {
        workshopMapper.insert(MesMdWorkshopDO.builder()
                .id(900010L).code("AUTO-WSHOP").name("AutoScheduleWorkshop").status(CommonStatusEnum.ENABLE.getStatus()).build());
        workshopMapper.insert(MesMdWorkshopDO.builder()
                .id(900011L).code("WS-20260513-01").name("车间1").status(CommonStatusEnum.ENABLE.getStatus()).build());
        machineryTypeMapper.insert(MesDvMachineryTypeDO.builder()
                .id(910001L).code("DEFAULT-MACHINERY-TYPE").name("默认设备类型")
                .parentId(0L).status(CommonStatusEnum.ENABLE.getStatus()).sort(1).build());
        processMapper.insert(MesProProcessDO.builder()
                .id(800001L).code("P001").name("吹球囊成型").status(CommonStatusEnum.ENABLE.getStatus()).build());
        processMapper.insert(MesProProcessDO.builder()
                .id(800002L).code("P002").name("球囊裁剪").status(CommonStatusEnum.ENABLE.getStatus()).build());
        processMapper.insert(MesProProcessDO.builder()
                .id(800003L).code("P003").name("穿显影环").status(CommonStatusEnum.ENABLE.getStatus()).build());
        workstationMapper.insert(MesMdWorkstationDO.builder()
                .id(820001L).code("WS-P001").name("吹球囊成型-工位")
                .workshopId(900011L).processId(800001L).status(CommonStatusEnum.ENABLE.getStatus()).build());
        machineryMapper.insert(MesDvMachineryDO.builder()
                .id(830001L).code("A03190").name("旧球囊成型机")
                .machineryTypeId(910001L).workshopId(900010L).status(2).build());
        machineryMapper.insert(MesDvMachineryDO.builder()
                .id(830002L).code("B09262").name("球囊切管工装")
                .machineryTypeId(910001L).workshopId(900010L).status(2).build());

        when(workshopService.getWorkshop(900011L))
                .thenReturn(MesMdWorkshopDO.builder().id(900011L).name("车间1").build());
        doNothing().when(processService).validateProcessExistsAndEnable(org.mockito.ArgumentMatchers.anyLong());
        when(warehouseService.getWarehouseByCode(MesWmWarehouseDO.WIP_VIRTUAL_WAREHOUSE))
                .thenReturn(MesWmWarehouseDO.builder().id(840001L).code(MesWmWarehouseDO.WIP_VIRTUAL_WAREHOUSE).build());
        when(locationService.getWarehouseLocationByCode(MesWmWarehouseLocationDO.WIP_VIRTUAL_LOCATION))
                .thenReturn(MesWmWarehouseLocationDO.builder().id(840002L).warehouseId(840001L)
                        .code(MesWmWarehouseLocationDO.WIP_VIRTUAL_LOCATION).build());
        when(areaService.getWarehouseAreaByCode(MesWmWarehouseAreaDO.WIP_VIRTUAL_AREA))
                .thenReturn(MesWmWarehouseAreaDO.builder().id(840003L).locationId(840002L)
                        .code(MesWmWarehouseAreaDO.WIP_VIRTUAL_AREA).build());

        BalloonProcessDeviceMappingImportRespVO respVO = importService.importMapping(buildWorkbook(), 900011L);

        assertEquals(3, respVO.getProcessCount());
        assertEquals(1, respVO.getReusedWorkstationCount());
        assertEquals(2, respVO.getCreatedWorkstationCount());
        assertEquals(2, respVO.getMachineryBindingCount());
        assertEquals(1, respVO.getManualProcessCount());
        assertEquals(2, respVO.getMachineryProcessCount());
        assertEquals(3, workstationMapper.selectList().size());
        assertEquals(2, workstationMachineMapper.selectList().size());
        assertEquals(2, machineryProcessMapper.selectList().size());

        MesMdWorkstationDO manualWorkstation = workstationMapper.selectByCode("WS-P003");
        assertEquals(0, manualWorkstation.getSingleStandardHourlyCapacity().compareTo(new BigDecimal("70.48")));
        MesMdWorkstationDO deviceWorkstation = workstationMapper.selectByCode("WS-P002");
        assertNull(deviceWorkstation.getSingleStandardHourlyCapacity());
    }

    private MockMultipartFile buildWorkbook() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("Sheet1");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("产品名称");
            header.createCell(1).setCellValue("物料编码");
            header.createCell(2).setCellValue("设备编码");
            header.createCell(3).setCellValue("工序名称");
            header.createCell(4).setCellValue("设备名称");
            header.createCell(5).setCellValue("设备数量");
            header.createCell(6).setCellValue("10.5小时日产能");
            header.createCell(7).setCellValue("人工");

            Row row1 = sheet.createRow(1);
            row1.createCell(2).setCellValue("A03190");
            row1.createCell(3).setCellValue("吹球囊成型");
            row1.createCell(4).setCellValue("球囊成型机");
            row1.createCell(5).setCellValue(1);
            row1.createCell(6).setCellValue(100);

            Row row2 = sheet.createRow(2);
            row2.createCell(2).setCellValue("B09262");
            row2.createCell(3).setCellValue("球囊裁剪");
            row2.createCell(4).setCellValue("球囊切管工装");
            row2.createCell(5).setCellValue(1);
            row2.createCell(6).setCellValue(1550);

            Row row3 = sheet.createRow(3);
            row3.createCell(2).setCellValue("/");
            row3.createCell(3).setCellValue("穿显影环");
            row3.createCell(4).setCellValue("/");
            row3.createCell(5).setCellValue("/");
            row3.createCell(6).setCellValue("/");
            row3.createCell(7).setCellValue(740);

            workbook.write(outputStream);
            return new MockMultipartFile("file", "balloon.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    outputStream.toByteArray());
        }
    }
}
