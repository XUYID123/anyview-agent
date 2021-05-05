package com.anyview.exam.util;

import cn.afterturn.easypoi.entity.vo.NormalExcelConstants;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import cn.afterturn.easypoi.excel.entity.enmus.ExcelType;
import cn.afterturn.easypoi.excel.entity.params.ExcelExportEntity;
import cn.afterturn.easypoi.excel.export.ExcelExportService;
import com.anyview.dto.ExamCorrectDto;
import com.anyview.dto.WorktableQuestion;
import com.anyview.exam.config.ExcelTitleStyleConfig;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/27
 */
public class ExcelUtils {

    /**
     * 标志前缀，用于excel导出时数据绑定
     */
    private final static String QUESTION_PRE = "question_";
    /**
     * 时间格式
     */
    private final static ThreadLocal<SimpleDateFormat> simpleDateFormat = ThreadLocal.withInitial(() -> new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"));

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
        excelExportEntity.setWidth(12);
        excelExportEntity.setWrap(true);
        return excelExportEntity;
    }

    /**
     * 用于生成测验批改的excel文件
     *
     * @param params
     */
    public static Map<String, Object> transformToExcelMap(Map<String, Object> params) {
        List<ExcelExportEntity> colList = new ArrayList<>();
        colList.add(new ExcelExportEntity("班级", "className"));
        colList.add(new ExcelExportEntity("学号", "username"));
        colList.add(new ExcelExportEntity("姓名", "name"));
        colList.add(new ExcelExportEntity("性别", "sex"));
        colList.add(new ExcelExportEntity("完成题数", "completedNum"));
        colList.add(new ExcelExportEntity("得分", "score"));

        List<WorktableQuestion> questionList = (List<WorktableQuestion>) params.get("questionList");
        questionList.forEach(question -> {
            ExcelExportEntity excelExportEntity = new ExcelExportEntity(
                    question.getPName() + "(" + question.getScore() + ")",
                    QUESTION_PRE + question.getPId());
            excelExportEntity.setWidth(18);
            excelExportEntity.setNeedMerge(true);
            colList.add(excelExportEntity);
        });

        colList.add(getExcelExportEntity("编译正确次数(平均：" + params.get("cmpRightavg") + ")", "cmpRightCount"));
        colList.add(getExcelExportEntity("编译错误次数(平均：" + params.get("cmpErroravg") + ")", "cmpErrorCount"));
        colList.add(getExcelExportEntity("运行正确次数(平均：" + params.get("runRightavg") + ")", "runRightCount"));
        colList.add(getExcelExportEntity("运行错误次数(平均：" + params.get("runErroravg") + ")", "runErrorCount"));


        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        List<ExamCorrectDto> examCorrectDtos = (List<ExamCorrectDto>) params.get("data");
        examCorrectDtos.forEach(examCorrectDto -> {
            Map<String, Object> valMap = new HashMap<>();
            valMap.put("className", examCorrectDto.getClassName());
            valMap.put("username", examCorrectDto.getUsername());
            valMap.put("name", examCorrectDto.getName());
            valMap.put("sex", examCorrectDto.getSex());
            valMap.put("completedNum", examCorrectDto.getCompletedNum());
            valMap.put("score", examCorrectDto.getScore());
            //题目情况
            Arrays.stream(examCorrectDto.getAnswerStatuses()).forEach(answerStatus -> {
                valMap.put(QUESTION_PRE + answerStatus.getQuestionId(), statusDescribe(answerStatus));
            });
            valMap.put("cmpRightCount", examCorrectDto.getCmpRightCount());
            valMap.put("cmpErrorCount", examCorrectDto.getCmpErrorCount());
            valMap.put("runRightCount", examCorrectDto.getRunRightCount());
            valMap.put("runErrorCount", examCorrectDto.getRunErrorCount());
            list.add(valMap);

        });

        String title = "测验名：" + params.get("examName") +
                ";      课程：" + params.get("courseName") +
                ";      日期：" + simpleDateFormat.get().format(params.get("startTime")) +
                ";      时长：" + params.get("durationTime") +
                ";      总题数：" + params.get("questionNum") +
                ";      总分：" + params.get("totalScore");
        ExportParams exportParams = new ExportParams(title, params.get("examName").toString(), ExcelType.XSSF);
        exportParams.setTitleHeight((short) 15);
        exportParams.setStyle(ExcelTitleStyleConfig.class);

        Map<String, Object> res = new HashMap<>();
        res.put(NormalExcelConstants.CLASS, ExcelExportEntity.class);
        res.put(NormalExcelConstants.DATA_LIST, list);
        res.put(NormalExcelConstants.PARAMS, exportParams);
        res.put(NormalExcelConstants.MAP_LIST, colList);
        return res;
    }

    /**
     * 描述学生做题情况
     *
     * @param answerStatus
     * @return
     */
    private static String statusDescribe(ExamCorrectDto.AnswerStatus answerStatus) {
        StringBuilder res = new StringBuilder();
        if (answerStatus.getExerciseStatus().equals(2)) {
            res.append("已完成");
        } else {
            res.append("未完成");
        }
        res.append("(" + reservedTwoDigits(answerStatus.getAccumTime()) + "分钟)");
        return res.toString();
    }

    /**
     * @param paramList 测验信息
     */
    public static Workbook exportToExcel(List<Map<String, Object>> paramList) {
        Workbook workbook = new XSSFWorkbook();
        ExcelExportService server = new ExcelExportService();
        List<Map<String, Object>> sheetList = new ArrayList(paramList.size());
        //将测验信息组装成相应信息，一个map就是一个sheet
        paramList.forEach(param -> sheetList.add(transformToExcelMap(param)));
        sheetList.forEach(sheet -> {
            server.createSheetForMap(
                    workbook,
                    (ExportParams) sheet.get(NormalExcelConstants.PARAMS),
                    (List<ExcelExportEntity>) sheet.get(NormalExcelConstants.MAP_LIST),
                    (List<Map<String, Object>>) sheet.get(NormalExcelConstants.DATA_LIST));
        });
        return workbook;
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
