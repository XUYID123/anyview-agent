package com.anyview.scheme.utils;

import com.anyview.entity.VisualRelationship;
import com.anyview.entity.VisualType;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class VisualUtil {

    public static final Integer HEAD_ROW = 1;

    public static final Integer DATA_START_ROW = HEAD_ROW + 1;

    private static final String TAB_ONE = "可视化方法表(Visualization_Method)";

    public static String TAB_SECOND = "变量类型与可视化方法关联表";

    public static String COMPLETED = "completed";

    public static String FAILURE = "failure";

    /**
     *   获取"可视化方法表(Visualization_Method)"列表
     */
    public static List<VisualType> getVisualTypeList(MultipartFile file){
        List<VisualType> list = new ArrayList<>();
        XSSFWorkbook workbook = null;
        try {
            workbook = new XSSFWorkbook(file.getInputStream());
            workbook.setMissingCellPolicy(Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
        } catch (IOException e) {
            e.printStackTrace();
        }
        XSSFSheet sheet = workbook.getSheet(TAB_ONE);
        XSSFRow row = null;
        for(int i = DATA_START_ROW ; (row = sheet.getRow(i)) != null ; i++ ){
            VisualType visualType = new VisualType();
            for(int j = 0 ; j <= 3 ; j++){
                // 右边的参数表示返回的单元格为null时,做的处理
                XSSFCell cell = row.getCell(j);
                cell.setCellType(CellType.STRING);

                if ("".equals(cell.getStringCellValue())) {
                    // 中断条件为每行首格单元格为空(判断是否读取完)
                    if (j == 0)
                        break;
                        // 不是首格单元格则停止继续执行
                    else
                        continue;
                }
                switch (j){
                    case 0 :
                       visualType.setId(cell.getStringCellValue());
                       break;
                    case 1 :
                        visualType.setName(cell.getStringCellValue());
                        break;
                    case 2 :
                        visualType.setLayout(Integer.parseInt(cell.getStringCellValue()));
                        break;
                    case 3 :
                        visualType.setComment(cell.getStringCellValue());
                        break;
                }
            }
            if (visualType.getId() != null && !"".equals(visualType.getId()))
                list.add(visualType);
        }
        return list;
    }
    /**
     *   获取"变量类型与可视化方法关联表"列表
     */
    public static List<VisualRelationship> getVisualRelationshipList(MultipartFile file) {
        List<VisualRelationship> list = new ArrayList<>();
        XSSFWorkbook workbook = null;
        try {
            workbook = new XSSFWorkbook(file.getInputStream());
            workbook.setMissingCellPolicy(Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
        } catch (IOException e) {
            e.printStackTrace();
        }
        XSSFSheet sheet = workbook.getSheet(TAB_SECOND);
        XSSFRow row = null;
        for (int i = DATA_START_ROW; (row = sheet.getRow(i)) != null; i++) {
            VisualRelationship visualRelationship = new VisualRelationship();
            for (int j = 0; j <= 4; j++) {
                // 右边的参数表示返回的单元格为null时,做的处理
                XSSFCell cell = row.getCell(j);
                cell.setCellType(CellType.STRING);

                if ("".equals(cell.getStringCellValue())) {
                    // 中断条件为每行首格单元格为空
                    if (j == 0)
                        break;
                        // 不是首格单元格则停止继续执行
                    else
                        continue;
                }
                switch (j) {
                    case 0:
                        visualRelationship.setType(cell.getStringCellValue());
                        break;
                    case 1:
                        visualRelationship.setData(cell.getStringCellValue());
                        break;
                    case 2:
                        visualRelationship.setPointer(cell.getStringCellValue());
                        break;
                    case 3:
                        visualRelationship.setMethod(cell.getStringCellValue());
                        break;
                    case 4:
                        visualRelationship.setSizeName(cell.getStringCellValue());
                        break;
                }
            }
            if (visualRelationship.getType() != null && !"".equals(visualRelationship.getType()))
            list.add(visualRelationship);
        }
        return list;
    }
}
