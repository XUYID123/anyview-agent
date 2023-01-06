package com.anyview.exercise.util;

import cn.afterturn.easypoi.entity.vo.NormalExcelConstants;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import cn.afterturn.easypoi.excel.entity.enmus.ExcelType;
import cn.afterturn.easypoi.excel.entity.params.ExcelExportEntity;
import cn.afterturn.easypoi.excel.export.ExcelExportService;
import com.anyview.exercise.dto.ExerciseDetailDto;
import com.anyview.exercise.service.constant.HomeworkExportWayConstant;
import com.anyview.exercise.exception.DataSimpleException;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * excel的工具类
 * creator: xql
 * created time: 2021.3.6
 *
 * @author linjz
 */
@Slf4j
public class ExcelUtil {


    /**
     * 导出的excel类型-homework
     **/
    private final static Integer TYPE_HOMEWORK = 0;

    /**
     * 时间格式
     */
    private final static ThreadLocal<SimpleDateFormat> simpleDateFormat = ThreadLocal.withInitial(() -> new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"));

    /**
     * 用于格式化小数，保留两位小数
     */
    private final static ThreadLocal<DecimalFormat> DECIMAL_FORMAT = ThreadLocal.withInitial(() -> new DecimalFormat("0.00"));

    /**
     * 返回保留两位小数的字符串
     *
     * @param num
     * @return
     */
    public static String keepTwoDecimalPlaces(double num) {
        return DECIMAL_FORMAT.get().format(num);
    }

    /**
     * 生成后缀为.xlsx的文件名
     *
     * @return 返回文件名
     */
    public static String createXlsxFileName() {
        java.util.Date dt = new java.util.Date(System.currentTimeMillis());
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMddHHmmssSSS");
        String fileName = fmt.format(dt);
        fileName = fileName + ".xlsx";
        return fileName;
    }

    /**
     * @param paramList 参数信息
     */
    public static Workbook exportToExcel(List<Map<String, Object>> paramList, Integer flag) {
        Workbook workbook = new XSSFWorkbook();
        ExcelExportService server = new ExcelExportService();
        List<Map<String, Object>> sheetList = new ArrayList<>(paramList.size());
        //将信息组装成相应信息，一个map就是一个sheet
        paramList.forEach(param -> sheetList.add(transformToExcelMap(param, flag)));
        for (Map<String, Object> sheet : sheetList) {
            server.createSheetForMap(
                    workbook,
                    (ExportParams) sheet.get(NormalExcelConstants.PARAMS),
                    (List<ExcelExportEntity>) sheet.get(NormalExcelConstants.MAP_LIST),
                    (List<Map<String, Object>>) sheet.get(NormalExcelConstants.DATA_LIST));
        }
        return workbook;
    }

    public static Map<String, Object> transformToExcelMap(Map<String, Object> params, Integer flag) {
        if (TYPE_HOMEWORK.equals(flag)) {
            return transformToHomeworkExcelMap(params);
        }
        return new HashMap<>(0);
    }

    /**
     * 用于生成作业表数据的excel文件
     *
     * @param params 必要参数
     */
    public static Map<String, Object> transformToHomeworkExcelMap(Map<String, Object> params) {
        // 属性行
        List<ExcelExportEntity> colList = new ArrayList<>();
        colList.add(new ExcelExportEntity("班级", "className", 22));
        colList.add(new ExcelExportEntity("姓名", "name", 18));
        colList.add(new ExcelExportEntity("学号", "username", 14));
        colList.add(new ExcelExportEntity("已完成题数", "completedNum", 22));

        List<ExerciseDetailDto> exerciseDetailDtoList = (List<ExerciseDetailDto>) params.get("data");

        int way = (int) params.get("way");

        ExerciseDetailDto exerciseDetailDto = exerciseDetailDtoList.get(0);
        Map<Object, Object> questionsNum = exerciseDetailDto.getQuestionsNum();
        int nums = (int) questionsNum.get("nums");
        getNums(way, nums, colList, questionsNum);

        // 学生对应数据
        List<Map<String, Object>> list = new ArrayList<>();
        exerciseDetailDtoList.forEach(exerciseDto -> {
            Map<String, Object> valMap = new HashMap<>(9);
            valMap.put("className", exerciseDto.getClassName());
            valMap.put("username", exerciseDto.getUsername());
            valMap.put("name", exerciseDto.getName());

            Map<Object, Object> singleQuestionsNum = exerciseDto.getQuestionsNum();

            valMap.put("completedNum", singleQuestionsNum.get("finishedQuestionsNum"));

            for (int i = 1; i <= nums; i++) {
                int year = (int) questionsNum.get("year" + i);
                int month = (int) questionsNum.get("month" + i);
                int date = (int) questionsNum.get("date" + i);
                switch (way) {
                    case HomeworkExportWayConstant.EXPORT_BY_DATE:
                        // 按日导出
                        valMap.put(year + "年" + month + "月" + date + "日", singleQuestionsNum.get(i));
                        break;
                    case HomeworkExportWayConstant.EXPORT_BY_WEEK:
                        // 按周导出
                        int endYearByWeek = (int) questionsNum.get("endYear" + i);
                        int endMonthByWeek = (int) questionsNum.get("endMonth" + i);
                        int endDateByWeek = (int) questionsNum.get("endDate" + i);
                        valMap.put("第" + i + "周\n(" + year + "年" + month + "月" + date + "日-" + endYearByWeek + "年" + endMonthByWeek + "月" + endDateByWeek + "日)", singleQuestionsNum.get(i));
                        break;
                    case HomeworkExportWayConstant.EXPORT_BY_MONTH:
                        // 按月导出
                        valMap.put(year + "年" + month + "月", singleQuestionsNum.get(i));
                        break;
                    case HomeworkExportWayConstant.EXPORT_BY_DIY:
                        // 自定义导出
                        int endYearByDIY = (int) questionsNum.get("endYear" + i);
                        int endMonthByDIY = (int) questionsNum.get("endMonth" + i);
                        int endDateByDIY = (int) questionsNum.get("endDate" + i);
                        valMap.put(year + "年" + month + "月" + date + "日-\n" + endYearByDIY + "年" + endMonthByDIY + "月" + endDateByDIY + "日", singleQuestionsNum.get(i));
                        break;
                    default:
                        // 出错了
                        throw new DataSimpleException("选择导出方式的参数出错");
                }
            }
            list.add(valMap);
        });
        String sheetName = exerciseDetailDtoList.get(0).getClassName();
        ExportParams exportParams = new ExportParams(null, sheetName, ExcelType.XSSF);
        Map<String, Object> res = new HashMap<>(4);
        res.put(NormalExcelConstants.CLASS, ExcelExportEntity.class);
        res.put(NormalExcelConstants.DATA_LIST, list);
        res.put(NormalExcelConstants.PARAMS, exportParams);
        res.put(NormalExcelConstants.MAP_LIST, colList);
        return res;
    }

    public static void getNums(int way, int nums, List<ExcelExportEntity> colList, Map<Object, Object> questionsNum) {

        for (int i = 1; i <= nums; i++) {
            int year = (int) questionsNum.get("year" + i);
            int month = (int) questionsNum.get("month" + i);
            int date = (int) questionsNum.get("date" + i);

            ExcelExportEntity excelExportEntity = null;

            switch (way) {
                case HomeworkExportWayConstant.EXPORT_BY_DATE:
                    // 按日导出
                    excelExportEntity = new ExcelExportEntity(
                            year + "年" + month + "月" + date + "日",
                            year + "年" + month + "月" + date + "日");
                    excelExportEntity.setWidth(18);
                    excelExportEntity.setNeedMerge(true);
                    colList.add(excelExportEntity);
                    break;
                case HomeworkExportWayConstant.EXPORT_BY_WEEK:
                    // 按周导出
                    int endYearByWeek = (int) questionsNum.get("endYear" + i);
                    int endMonthByWeek = (int) questionsNum.get("endMonth" + i);
                    int endDateByWeek = (int) questionsNum.get("endDate" + i);
                    String week = "第" + i + "周\n(" + year + "年" + month + "月" + date + "日-" + endYearByWeek + "年" + endMonthByWeek + "月" + endDateByWeek + "日)";
                    excelExportEntity = new ExcelExportEntity(
                            week,
                            week);
                    excelExportEntity.setWidth(30);
                    excelExportEntity.setNeedMerge(true);
                    colList.add(excelExportEntity);
                    break;
                case HomeworkExportWayConstant.EXPORT_BY_MONTH:
                    // 按月导出
                    excelExportEntity = new ExcelExportEntity(
                            year + "年" + month + "月",
                            year + "年" + month + "月");
                    excelExportEntity.setWidth(18);
                    excelExportEntity.setNeedMerge(true);
                    colList.add(excelExportEntity);
                    break;
                case HomeworkExportWayConstant.EXPORT_BY_DIY:
                    // 自定义导出
                    int endYearByDIY = (int) questionsNum.get("endYear" + i);
                    int endMonthByDIY = (int) questionsNum.get("endMonth" + i);
                    int endDateByDIY = (int) questionsNum.get("endDate" + i);

                    String DIY = year + "年" + month + "月" + date + "日-\n" + endYearByDIY + "年" + endMonthByDIY + "月" + endDateByDIY + "日";
                    excelExportEntity = new ExcelExportEntity(
                            DIY,
                            DIY);
                    excelExportEntity.setWidth(24);
                    excelExportEntity.setNeedMerge(true);
                    colList.add(excelExportEntity);
                    break;
                default:
                    // 出错了
                    throw new DataSimpleException("选择导出方式的参数出错");
            }

        }


    }

    public static void close(Workbook workbook) {
        try {
            if (workbook != null) {
                workbook.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
