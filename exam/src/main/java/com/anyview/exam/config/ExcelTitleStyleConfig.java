package com.anyview.exam.config;

import cn.afterturn.easypoi.excel.export.styler.ExcelExportStylerDefaultImpl;
import org.apache.poi.ss.usermodel.*;


/**
 * @Author CZM
 * @create 2020/11/29
 * 设置样式
 *
 */
public class ExcelTitleStyleConfig extends ExcelExportStylerDefaultImpl {
    public ExcelTitleStyleConfig(Workbook workbook) {
        super(workbook);
    }

    @Override
    public CellStyle getHeaderStyle(short color) {
        CellStyle headStyle = super.getHeaderStyle(color);
        headStyle.setWrapText(true);
        headStyle.setFillForegroundColor(IndexedColors.YELLOW.getIndex());
        headStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return headStyle;
    }
}
