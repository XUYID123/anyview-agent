package com.anyview.exam.util;

import cn.afterturn.easypoi.entity.vo.NormalExcelConstants;
import cn.afterturn.easypoi.excel.entity.ExportParams;
import cn.afterturn.easypoi.excel.entity.enmus.ExcelType;
import cn.afterturn.easypoi.excel.entity.params.ExcelExportEntity;
import cn.afterturn.easypoi.excel.export.ExcelExportService;
import com.anyview.constants.ExamplanEnum;
import com.anyview.dto.ExamCorrectDto;
import com.anyview.dto.PracticeCorrectDto;
import com.anyview.dto.WorktableQuestion;
import com.anyview.exam.config.ExcelTitleStyleConfig;
import com.anyview.exam.dto.*;


import lombok.extern.slf4j.Slf4j;

import org.apache.commons.lang.ArrayUtils;
import org.apache.poi.ss.usermodel.*;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.springframework.util.StringUtils;

import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URLEncoder;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @Author CZM
 * @create 2020/11/27
 */

@Slf4j
public class ExcelUtils {


    /**
     * 标志前缀，用于excel导出时数据绑定
     **/
    private final static String QUESTION_PRE = "question_";

    /**
     * 导出的excel类型-practice
     **/
    private final static Integer TYPE_PRACTICE = 1;

    /**
     * 导出的excel类型-examPlan
     **/
    private final static Integer TYPE_EXAM_PLAN = 0;
    /**
     * 时间格式
     */
    private final static ThreadLocal<SimpleDateFormat> SIMPLE_DATE_FORMAT = ThreadLocal.withInitial(() -> new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"));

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

    public static Map<String, Object> transformToExcelMap(Map<String, Object> params, Integer flag) {
        if (TYPE_EXAM_PLAN.equals(flag)) {
            return transformToExamPlanExcelMap(params);
        } else if (TYPE_PRACTICE.equals(flag)) {
            return transformToPracticeExcelMap(params);
        }
        return new HashMap<>(0);
    }

    /**
     * 用于生成练习批改的excel文件
     *
     * @param params 必要参数
     */
    public static Map<String, Object> transformToPracticeExcelMap(Map<String, Object> params) {
        List<ExcelExportEntity> colList = new ArrayList<>();
        colList.add(new ExcelExportEntity("班级", "className", 22));
        colList.add(new ExcelExportEntity("学号", "studentNo", 14));
        colList.add(new ExcelExportEntity("姓名", "studentName", 18));

        Map<Long, String> practiceName = (Map<Long, String>) params.get("practiceName");
        Set<Long> keySet = practiceName.keySet();
        for (Long pId : keySet) {
            ExcelExportEntity entity = new ExcelExportEntity(
                    practiceName.get(pId),
                    QUESTION_PRE + pId);
            entity.setWidth(18);
            entity.setNeedMerge(true);
            colList.add(entity);
        }
        colList.add(new ExcelExportEntity("总成绩", "totalScore", 18));
        colList.add(new ExcelExportEntity("IP地址", "ipAddress", 22));

        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        Map<Long, PracticeCorrectDto> studentData = (Map<Long, PracticeCorrectDto>) params.get("studentData");
        Set<Long> studentKeySet = studentData.keySet();
        List<Long> sIds = studentKeySet.stream().sorted((o1, o2) -> (int) (o1 - o2)).collect(Collectors.toList());
        for (Long sId : sIds) {
            PracticeCorrectDto pcd = studentData.get(sId);
            Map<String, Object> valMap = new HashMap<>(5);
            List<String> sb = new ArrayList<>(pcd.getClassName());
            String s = StringUtils.replace(sb.toString(), "[", "");
            s = StringUtils.replace(s, "]", "");
            valMap.put("className", s);
            valMap.put("studentNo", pcd.getStudentNo());
            valMap.put("studentName", pcd.getStudentName());
            valMap.put("totalScore", pcd.getTotalScore());
            valMap.put("ipAddress", pcd.getIpAddress());
            Map<Long, String> score = pcd.getScore();
            for (Long ks : keySet) {
                if (score.get(ks) == null) {
                    valMap.put(QUESTION_PRE + ks, "未参加");
                } else {
                    valMap.put(QUESTION_PRE + ks, score.get(ks));
                }
            }
            list.add(valMap);
        }
        // 工作表名
        String sheetName = params.get("className").toString();
        ExportParams exportParams = new ExportParams(null, sheetName, ExcelType.XSSF);
        exportParams.setStyle(ExcelTitleStyleConfig.class);
        exportParams.setTitleHeight((short) 15);
        Map<String, Object> res = new HashMap<>(4);
        res.put(NormalExcelConstants.CLASS, ExcelExportEntity.class);
        res.put(NormalExcelConstants.DATA_LIST, list);
        res.put(NormalExcelConstants.PARAMS, exportParams);
        res.put(NormalExcelConstants.MAP_LIST, colList);
        return res;
    }

    /**
     * 用于生成测验批改的excel文件
     *
     * @param params 必要参数
     */
    public static Map<String, Object> transformToExamPlanExcelMap(Map<String, Object> params) {
        List<ExcelExportEntity> colList = new ArrayList<>();
        colList.add(new ExcelExportEntity("班级", "className", 22));
        colList.add(new ExcelExportEntity("学号", "username", 14));
        colList.add(new ExcelExportEntity("姓名", "name", 18));
        colList.add(new ExcelExportEntity("得分", "score", 10));
        colList.add(new ExcelExportEntity("IP地址", "ipAddress", 22));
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

        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        List<ExamCorrectDto> examCorrectDtos = (List<ExamCorrectDto>) params.get("data");
        examCorrectDtos.forEach(examCorrectDto -> {
            Map<String, Object> valMap = new HashMap<>(9);
            valMap.put("className", examCorrectDto.getClassName());
            valMap.put("username", examCorrectDto.getUsername());
            valMap.put("name", examCorrectDto.getName());
            valMap.put("score", examCorrectDto.getScore());
            valMap.put("ipAddress", examCorrectDto.getIpAddress());
            valMap.put("completedNum", examCorrectDto.getCompletedNum());
            /// 题目情况，呃，这个如果是缺交的话会显示空白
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
                ";      日期：" + SIMPLE_DATE_FORMAT.get().format(params.get("startTime")) +
                ";      时长：" + params.get("durationTime") +
                ";      总题数：" + params.get("questionNum") +
                ";      总分：" + params.get("totalScore");
        // 工作表名
        String sheetName = params.get("examName").toString() + "-" + examCorrectDtos.get(0).getClassName();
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

    /**
     * 描述学生做题情况
     *
     * @param answerStatus
     * @return
     */
    private static String statusDescribe(ExamCorrectDto.AnswerStatus answerStatus) {
        StringBuilder res = new StringBuilder();
        if (answerStatus.getEid() != null) {
            if (answerStatus.getExerciseStatus().equals(ExamplanEnum.StudentExamExerciseStatusEnum.pass.getValue())) {
                res.append("已完成");
            } else {
                res.append("未完成");
            }
            res.append("(").append(reservedTwoDigits(answerStatus.getAccumTime())).append("分钟)");
        } else {
            res.append("缺考");
        }
        return res.toString();
    }

    /**
     * @param paramList 测验信息
     */
    public static Workbook exportToExcel(List<Map<String, Object>> paramList, Integer flag) {
        Workbook workbook = new XSSFWorkbook();
        ExcelExportService server = new ExcelExportService();
        List<Map<String, Object>> sheetList = new ArrayList<>(paramList.size());
        //将测验信息组装成相应信息，一个map就是一个sheet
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

    public static void close(Workbook workbook) {
        try {
            if (workbook != null) {
                workbook.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    /* lt do*/


    public static void ExamExcelByIsDo(List<ExcelCidAndVidObject> list, Map<Integer,Integer> map, HttpServletResponse response) {


        Workbook workbook = new XSSFWorkbook();
        for (int i = 0; i < list.size(); i++) {
            ExcelCidAndVidObject excelCidAndVidObject = list.get(i);
            Sheet sheet = workbook.createSheet(excelCidAndVidObject.getClassName());

            Row row = sheet.createRow(0);
            row.createCell(0).setCellValue("班级");
            row.createCell(1).setCellValue("学号");
            row.createCell(2).setCellValue("姓名");

            List<VidObject> vidList = excelCidAndVidObject.getVidList();
            for (int j = 0; j < vidList.size(); j++) {
                String vName = vidList.get(j).getVName();
                row.createCell(j + 3).setCellValue(vName);
            }


            List<ExcelStudent> studentList = excelCidAndVidObject.getStudentList();
            for (int j = 0; j < studentList.size(); j++) {
                ExcelStudent excelStudent = studentList.get(j);
                Row rowStudent = sheet.createRow(1 + j);
                rowStudent.createCell(0).setCellValue(excelCidAndVidObject.getClassName());
                rowStudent.createCell(1).setCellValue(excelStudent.getUserName());
                rowStudent.createCell(2).setCellValue(excelStudent.getName());
                List<Integer> doNumList = excelStudent.getDoNumList();
                List<Integer> vidStudentList = excelStudent.getVidList();
                int num=0;
                for (int k = 0; k < vidList.size() && num<vidStudentList.size(); k++) {
                    if (vidStudentList.get(num).equals(vidList.get(k).getVid())) {
                      rowStudent.createCell(k + 3).setCellValue(doNumList.get(num++) + "\\" + map.get(vidList.get(k).getVid()));
                      // rowStudent.createCell(k + 3).setCellValue(vidList.get(k).getVid()+"  " + vidStudentList.get(num) +"  " + vidList.get(k).getVName() + "  " + map.get(vidStudentList.get(num)));
                    }else {
                        rowStudent.createCell(k + 3).setCellValue( "0\\" + map.get(vidList.get(k).getVid()));
                    }
                }
            }
        }
        String fileName = "test";
        try {
            fileName = URLEncoder.encode("学生成绩", "UTF-8").replaceAll("\\+", "%20");
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
        response.setContentType("application/octet-stream");
        response.setHeader("Content-disposition", "attachment;filename=practiceSituation.xlsx");
        try {
            response.flushBuffer();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        try {
            /*ByteArrayOutputStream baos = new ByteArrayOutputStream();
            workbook.write(baos);
            byte[] bytes = baos.toByteArray();*/
            ServletOutputStream outputStream = response.getOutputStream();
            workbook.write(outputStream);
            outputStream.flush();
            outputStream.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }finally {
            try {
                workbook.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }


    }

    public static  void ExamExcelByScore(List<ExcelCidAndVidObject> list, Map<Integer,Integer> map, HttpServletResponse response) {


        Workbook workbook = new XSSFWorkbook();
        for (int i = 0; i < list.size(); i++) {
            ExcelCidAndVidObject excelCidAndVidObject = list.get(i);
            Sheet sheet = workbook.createSheet(excelCidAndVidObject.getClassName());

            Row row = sheet.createRow(0);
            row.createCell(0).setCellValue("班级");
            row.createCell(1).setCellValue("学号");
            row.createCell(2).setCellValue("姓名");
            List<VidObject> vidList = excelCidAndVidObject.getVidList();
            for (int j = 0; j < vidList.size(); j++) {
                String vName = vidList.get(j).getVName();
                row.createCell(j + 3).setCellValue(vName);
            }
            row.createCell(vidList.size() + 3).setCellValue("总成绩");

            List<ExcelStudent> studentList = excelCidAndVidObject.getStudentList();
            for (int j = 0; j < studentList.size(); j++) {
                ExcelStudent excelStudent = studentList.get(j);
                Row rowStudent = sheet.createRow(1 + j);
                rowStudent.createCell(0).setCellValue(excelCidAndVidObject.getClassName());
                rowStudent.createCell(1).setCellValue(excelStudent.getUserName());
                rowStudent.createCell(2).setCellValue(excelStudent.getName());
                List<Double> scoreList = excelStudent.getScoreList();
                List<Integer> vidStudentList = excelStudent.getVidList();
                int num=0;
                for (int k = 0; k < vidList.size() && num<vidStudentList.size(); k++) {
                    if (vidStudentList.get(num).equals(vidList.get(k).getVid())) {
                        rowStudent.createCell(k + 3).
                                setCellValue(
                                        (Double) scoreList.get(num++) / map.get(vidList.get(k).getVid()));
                    }
                }
                rowStudent.createCell(vidList.size() + 3).setCellValue(
                        scoreList.stream().mapToDouble(x -> x).sum() / vidList.stream().mapToDouble(x -> map.get(x.getVid())).sum());
            }
        }
        String fileName = "test";
        try {
            fileName = URLEncoder.encode("学生成绩", "UTF-8").replaceAll("\\+", "%20");
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
        response.setContentType("application/octet-stream");
        response.setHeader("Content-disposition", "attachment;filename=practiceSituation.xlsx");
        try {
            response.flushBuffer();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        try {
            //workbook.write(response.getOutputStream());
            ServletOutputStream outputStream = response.getOutputStream();
            workbook.write(outputStream);

            outputStream.flush();
            outputStream.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }finally {
            try {
                workbook.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }


    }


}
