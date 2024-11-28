package com.anyview.test.utils;

import cn.afterturn.easypoi.entity.vo.NormalExcelConstants;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import cn.afterturn.easypoi.excel.entity.enmus.ExcelType;
import cn.afterturn.easypoi.excel.entity.params.ExcelExportEntity;
import cn.afterturn.easypoi.excel.export.ExcelExportService;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamCorrectDto;
import com.anyview.dto.WorktableQuestion;
import com.anyview.test.config.ExcelTitleStyleConfig;
import com.anyview.test.constants.TestEnum;
import com.anyview.test.dto.TestCorrectDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * @author 23217
 */
@Slf4j
public class ExcelUtils {

    /**
     * 标志前缀，用于excel导出时数据绑定
     **/
    private final static String QUESTION_PRE = "question_";

    /**
     * 用于格式化小数，保留两位小数
     */
    private final static ThreadLocal<DecimalFormat> DECIMALFORMAT = ThreadLocal.withInitial(() -> new DecimalFormat("0.00"));

    /**
     * 返回保留两位小数的字符串
     *
     * @param num
     * @return
     */
    public static String reservedTwoDigits(double num) {
        return DECIMALFORMAT.get().format(num);
    }

    /**
     * 提取相同创建步骤
     *
     * @param name
     * @param key
     * @return
     */
    private static ExcelExportEntity getExcelExportEntity(String name, String key) {
        ExcelExportEntity excelExportEntity = new ExcelExportEntity(name, key);
        excelExportEntity.setWidth(16);
        excelExportEntity.setWrap(true);
        return excelExportEntity;
    }
    /**
     * 描述学生做题情况
     *
     * @param answerStatus
     * @return
     */
    /**
     * 时间格式
     */
    private final static ThreadLocal<SimpleDateFormat> SIMPLE_DATE_FORMAT = ThreadLocal.withInitial(() -> new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"));
    private static String statusDescribe(TestCorrectDto.AnswerStatus answerStatus) {
        StringBuilder res = new StringBuilder();
        if (answerStatus.getEid() != null) {
            if (answerStatus.getExerciseStatus().equals(TestEnum.StudentTestExerciseStatusEnum.pass.getValue())) {
                res.append("已完成");
            } else {
                res.append("未完成");
            }

        } else {
            res.append("缺考");
        }
        return res.toString();
    }

    /**
     * @param paramList 测验信息
     */
    public static Workbook exportToExcel(List<Map<String, Object>> paramList) {
        Workbook workbook = new XSSFWorkbook();
        ExcelExportService server = new ExcelExportService();
        List<Map<String, Object>> sheetList = new ArrayList<>(paramList.size());
        //将测验信息组装成相应信息，一个map就是一个sheet
        paramList.forEach(param -> sheetList.add(transformToTestExcelMap(param)));
        for (Map<String, Object> sheet : sheetList) {
            server.createSheetForMap(
                    workbook,
                    (ExportParams) sheet.get(NormalExcelConstants.PARAMS),
                    (List<ExcelExportEntity>) sheet.get(NormalExcelConstants.MAP_LIST),
                    (List<Map<String, Object>>) sheet.get(NormalExcelConstants.DATA_LIST));
        }
        return workbook;
    }

    public static Map<String, Object> transformToTestExcelMap(Map<String, Object> params) {
        List<ExcelExportEntity> colList = new ArrayList<>();
        colList.add(new ExcelExportEntity("班级", "className", 22));
        colList.add(new ExcelExportEntity("学号", "username", 14));
        colList.add(new ExcelExportEntity("姓名", "name", 18));
        colList.add(new ExcelExportEntity("得分", "score", 10));
        colList.add(new ExcelExportEntity("完成题数 (总题数：" + params.get("questionNum") + ")", "completedNum", 22));

        List<WorktableQuestion> questionList = (List<WorktableQuestion>) params.get("questionList");
        questionList.forEach(question -> {
            ExcelExportEntity excelExportEntity = new ExcelExportEntity(
                    question.getPName() + "(" + question.getScore() + ")",
                    QUESTION_PRE + question.getPId());
            excelExportEntity.setWidth(18);
            excelExportEntity.setNeedMerge(true);
            colList.add(excelExportEntity);
        });
        colList.add(getExcelExportEntity("总编译正确次数", "cmpRightCount"));
        colList.add(getExcelExportEntity("总编译错误次数", "cmpErrorCount"));
        colList.add(getExcelExportEntity("总运行正确次数", "runRightCount"));
        colList.add(getExcelExportEntity("总运行错误次数", "runErrorCount"));

        List<Map<String,Object>> list = new ArrayList<Map<String,Object>>();
        List<TestCorrectDto> testCorrectDtos = (List<TestCorrectDto>) params.get("data");
        testCorrectDtos.forEach(testCorrectDto -> {
            Map<String,Object> valMap = new HashMap<>(9);
            valMap.put("className", testCorrectDto.getClassName());
            valMap.put("username", testCorrectDto.getUsername());
            valMap.put("name", testCorrectDto.getName());
            valMap.put("score", testCorrectDto.getScore());
            valMap.put("completedNum", testCorrectDto.getCompletedNum());
            //题目情况,缺交显示空白
            Arrays.stream(testCorrectDto.getAnswerStatuses()).forEach(answerStatus -> {
                valMap.put(QUESTION_PRE + answerStatus.getQuestionId(), statusDescribe(answerStatus));
            });
            valMap.put("cmpRightCount", testCorrectDto.getCmpRightCount());
            valMap.put("cmpErrorCount", testCorrectDto.getCmpErrorCount());
            valMap.put("runRightCount", testCorrectDto.getRunRightCount());
            valMap.put("runErrorCount", testCorrectDto.getRunErrorCount());
            list.add(valMap);

        });

        String title = "测验名：" + params.get("testName") +
                ";      课程：" + params.get("courseName") +
                ";      日期：" + SIMPLE_DATE_FORMAT.get().format(params.get("startTime")) +
                ";      时长：" + params.get("durationTime") +
                ";      总题数：" + params.get("questionNum") ;

        //工作表名
        String sheetName = params.get("testName").toString() + "-" + testCorrectDtos.get(0).getClassName();
        ExportParams exportParams = new ExportParams(title, sheetName, ExcelType.XSSF);
        exportParams.setTitleHeight((short) 15);
        exportParams.setStyle(ExcelTitleStyleConfig.class);
        Map<String, Object> res = new HashMap<>(4);
        res.put(NormalExcelConstants.CLASS, ExcelExportEntity.class);
        res.put(NormalExcelConstants.DATA_LIST, list);
        res.put(NormalExcelConstants.PARAMS, exportParams);
        res.put(NormalExcelConstants.MAP_LIST, colList);
        return res;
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
