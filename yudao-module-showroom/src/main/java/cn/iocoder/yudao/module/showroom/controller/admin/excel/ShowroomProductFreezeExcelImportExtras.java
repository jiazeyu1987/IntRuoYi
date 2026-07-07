package cn.iocoder.yudao.module.showroom.controller.admin.excel;

import cn.idev.excel.FastExcelFactory;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

public final class ShowroomProductFreezeExcelImportExtras {

    private ShowroomProductFreezeExcelImportExtras() {
    }

    public static List<ShowroomProductFreezeExcelRow> read(byte[] content) {
        if (content == null || content.length == 0) {
            throw new IllegalStateException("SHOWROOM_PRODUCT_FREEZE_IMPORT_EXCEL_EMPTY: 冻结信息导入文件内容不能为空");
        }
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(content))) {
            if (workbook.getSheet(ShowroomProductFreezeExcelRow.SHEET_NAME) == null) {
                return List.of();
            }
        } catch (IOException exception) {
            throw new IllegalStateException("SHOWROOM_PRODUCT_FREEZE_IMPORT_EXCEL_BROKEN: 冻结信息导入文件读取失败",
                    exception);
        }
        return FastExcelFactory.read(new ByteArrayInputStream(content), ShowroomProductFreezeExcelRow.class, null)
                .autoCloseStream(false)
                .sheet(ShowroomProductFreezeExcelRow.SHEET_NAME)
                .doReadSync();
    }
}
