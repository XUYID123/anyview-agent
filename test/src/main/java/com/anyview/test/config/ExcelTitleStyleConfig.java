package com.anyview.test.config;

import cn.afterturn.easypoi.excel.export.styler.ExcelExportStylerDefaultImpl;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Workbook;

/**
 * @author 23217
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
