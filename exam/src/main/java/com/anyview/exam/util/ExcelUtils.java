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
import com.anyview.exam.dto.ExcelCidAndVidObject;
import com.anyview.exam.dto.ExcelData;
import com.anyview.exam.dto.ExcelStudent;
import com.anyview.exam.dto.VidObject;
import com.mysql.cj.log.Log;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.hssf.usermodel.HSSFCellStyle;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;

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


    public static void test(List<ExcelCidAndVidObject> list,HashMap<Integer,Integer> map, HttpServletResponse response){

        for (ExcelCidAndVidObject excelCidAndVidObject : list) {
            System.out.println(excelCidAndVidObject.getCid() + "  " +  excelCidAndVidObject.getClassName());
            for (VidObject vidObject : excelCidAndVidObject.getVidList()) {
                System.out.println(vidObject);
            }
            for (ExcelStudent excelStudent : excelCidAndVidObject.getStudentList()) {
                System.out.println(excelStudent);
            }
            System.out.println();System.out.println();System.out.println();System.out.println();System.out.println();System.out.println();System.out.println();

        }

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
                row.createCell(j+3).setCellValue(vName);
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
                for (int k = 0; k < doNumList.size(); k++) {
                    rowStudent.createCell(k+3).setCellValue(doNumList.get(k) + " \\ " + map.get(vidStudentList.get(k)));
                }
            }
        }
        String fileName = "test";
        try {
            fileName = URLEncoder.encode("学生成绩", "UTF-8").replaceAll("\\+", "%20");
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
        response.setContentType("application/msexcel;charset=utf-8");
        response.setHeader("Content-disposition", "attachment;filename=" + fileName + ".xlsx");
        try {
            workbook.write(response.getOutputStream());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }


    }


    public static String excelMakeByDoAlready(List<ExcelData> excelDataList) {
        Workbook workbook = new XSSFWorkbook();

        int tempClass = -1;
        int tempRow = 1;
        int tempCell = 0;
        int tempStudentId = -1;
        Sheet sheet = null;
        Row row = null;
        Row saveRow = null;
        Cell cell = null;
        for (int i = 0; i < excelDataList.size(); i++) {

            ExcelData excelData = excelDataList.get(i);
            if (tempClass != excelData.getClassId()) {
                tempClass = excelData.getClassId();

                sheet = workbook.createSheet(excelData.getClassName());
                sheet.setDefaultColumnWidth(30); //默认宽度

                sheet.setHorizontallyCenter(true); //全体居中
                row = sheet.createRow(0);
                saveRow = row;
                //前三个固定
                cell = row.createCell(0);
                cell.setCellValue("班级");
                cell = row.createCell(1);
                cell.setCellValue("学号");
                cell = row.createCell(2);
                cell.setCellValue("姓名");

                int num = excelData.getStudentId();
                cell = row.createCell(3);

                //设置名字
                cell.setCellValue(excelData.getSchemeName());
                tempCell = 4;
                int step = i + 1;
                //第四步开始
                while ( step < excelDataList.size() && num == excelDataList.get(step).getStudentId()) {
                    //写测验名字
                    cell = row.createCell(tempCell);
                    tempCell++;
                    cell.setCellValue(excelDataList.get(step).getSchemeName());
                    step++;
                }
                tempCell = 0;
                tempRow = 0;
            }
            if (tempStudentId != excelData.getStudentId()) {
                tempRow++;
                tempCell = 0;
                tempStudentId = excelData.getStudentId();


                row = sheet.createRow(tempRow);
                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getClassName());


                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getUsername());

                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getStudentName());

                if (saveRow.getCell(tempCell) != null && !String.valueOf(saveRow.getCell(tempCell)).equals(excelData.getSchemeName())) {
                    i--;
                    tempCell++;
                    continue;
                }
                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getPassNum() + " \\ " + excelData.getTotalNum());
                tempCell = 0;

            } else {
/*
                Cell cell1 = sheet.getRow(0).getCell(tempCell);
                if (cell1==null) sheet.createRow(0).createCell(tempCell).setCellValue(excelData.getSchemeName());
*/

                if (saveRow.getCell(tempCell) != null && !String.valueOf(saveRow.getCell(tempCell)).equals(excelData.getSchemeName())) {
                    i--;
                    tempCell++;
                    continue;
                }
                cell = saveRow.createCell(tempCell);
                cell.setCellValue(excelData.getSchemeName());
                cell = row.createCell(tempCell++);

                cell.setCellValue(excelData.getPassNum() + " \\ " + excelData.getTotalNum());
                tempCell = 0;


            }
        }

        String fileName = "mytest.xlsx";
        File file = new File(fileName);
        if (file.exists()) {
            file.delete();
            file = new File(fileName);
        }
        FileOutputStream fileOutputStream = null;
        try {
            fileOutputStream = new FileOutputStream(file);
            workbook.write(fileOutputStream);
        } catch (FileNotFoundException e) {
            log.error("文件不存在");
            System.out.println("Error");
        } catch (IOException e) {
            log.error("输入流出错");
            System.out.println("Error2");
        } finally {
            try {
                if (fileOutputStream != null) fileOutputStream.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return fileName;

    }




    public static String excelMakeByScore(List<ExcelData> excelDataList) {
        Workbook workbook = new XSSFWorkbook();

        int tempClass = -1;
        int tempRow = 1;
        int tempCell = 0;
        int tempStudentId = -1;
        Sheet sheet = null;
        Row row = null;
        Row saveRow = null;
        Cell cell = null;
        for (int i = 0; i < excelDataList.size(); i++) {
            ExcelData excelData = excelDataList.get(i);
            if (i!=0 &&tempClass!=excelData.getClassId() ||  i== excelDataList.size()-1 ){
                int num=0;
                while (row.getCell(num+3)!=null) num++;
                sheet.getRow(0).createCell(num+3).setCellValue("总成绩");
                for (int j = 1; j <= tempRow; j++) {
                    double sum =0;
                    for (int k = 0; k < num; k++) {
                        sum += sheet.getRow(j).getCell(k+3).getNumericCellValue();
                    }
                    sheet.getRow(j).createCell(num+3).setCellValue(sum/num);
                }
            }

            if (tempClass != excelData.getClassId()) {
                tempClass = excelData.getClassId();

                sheet = workbook.createSheet(excelData.getClassName());
                sheet.setDefaultColumnWidth(30); //默认宽度

                sheet.setHorizontallyCenter(true); //全体居中
                row = sheet.createRow(0);
                saveRow = row;
                //前三个固定
                cell = row.createCell(0);
                cell.setCellValue("班级");
                cell = row.createCell(1);
                cell.setCellValue("学号");
                cell = row.createCell(2);
                cell.setCellValue("姓名");

                int num = excelData.getStudentId();
                cell = row.createCell(3);

                //设置名字
                cell.setCellValue(excelData.getSchemeName());
                tempCell = 4;
                int step = i + 1;
                //第四步开始
                while ( step < excelDataList.size() && num == excelDataList.get(step).getStudentId()) {
                    //写测验名字
                    cell = row.createCell(tempCell);
                    tempCell++;
                    cell.setCellValue(excelDataList.get(step).getSchemeName());
                    step++;
                }
                tempCell = 0;
                tempRow = 0;
            }
            if (tempStudentId != excelData.getStudentId()) {
                tempRow++;
                tempCell = 0;
                tempStudentId = excelData.getStudentId();


                row = sheet.createRow(tempRow);
                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getClassName());


                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getUsername());

                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getStudentName());

                if (saveRow.getCell(tempCell) != null && !String.valueOf(saveRow.getCell(tempCell)).equals(excelData.getSchemeName())) {
                    i--;
                    tempCell++;
                    continue;
                }
                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getScore());
                tempCell = 0;

            } else {
/*
                Cell cell1 = sheet.getRow(0).getCell(tempCell);
                if (cell1==null) sheet.createRow(0).createCell(tempCell).setCellValue(excelData.getSchemeName());
*/

                if (saveRow.getCell(tempCell) != null && !String.valueOf(saveRow.getCell(tempCell)).equals(excelData.getSchemeName())) {
                    i--;
                    tempCell++;
                    continue;
                }
                cell = saveRow.createCell(tempCell);
                cell.setCellValue(excelData.getSchemeName());
                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getScore());
                tempCell = 0;
            }
        }





        String fileName = "mytest.xlsx";
        File file = new File(fileName);
        if (file.exists()) {
            file.delete();
            file = new File(fileName);
        }
        FileOutputStream fileOutputStream = null;
        try {
            fileOutputStream = new FileOutputStream(file);
            workbook.write(fileOutputStream);
        } catch (FileNotFoundException e) {
            log.error("文件不存在");
            System.out.println("Error");
        } catch (IOException e) {
            log.error("输入流出错");
            System.out.println("Error2");
        } finally {
            try {
                if (fileOutputStream != null) fileOutputStream.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return fileName;

    }




    public static String excelMakeByScore1(List<ExcelData> excelDataList) {
        Workbook workbook = new XSSFWorkbook();
        int tempClass = -1;
        int tempRow = 1;
        int tempCell = 0;
        int tempStudentId = -1;

        Sheet sheet = null;
        Row row = null;
        Row saveRow = null;
        Cell cell = null;
        for (int i = 0; i < excelDataList.size(); i++) {

            ExcelData excelData = excelDataList.get(i);
            if (tempClass != excelData.getClassId()) {

                //换新页之前
                int columnNum = 0;
                if (i != 0) {
                    while (sheet.getRow(0).getCell(columnNum)!=null  )  columnNum++;
                    for (int j = 1; j <= tempRow; j++) {
                        double sum=0;
                        double score=0;
                        for (int k = 3; k < columnNum; k++) {
                            if (sheet.getRow(j).getCell(k)!=null){

                                score +=  Double.valueOf( sheet.getRow(j).getCell(k).getNumericCellValue());
                                sum += 100;
                            }
                            sheet.getRow(j).createCell(columnNum).setCellValue(score/sum);
                        }
                    }
                }

                tempClass = excelData.getClassId();
                sheet = workbook.createSheet(excelData.getClassName());
                sheet.setDefaultColumnWidth(30); //默认宽度

                sheet.setHorizontallyCenter(true); //全体居中
                row = sheet.createRow(0);
                saveRow = row;
                cell = row.createCell(0);
                cell.setCellValue("班级");
                cell = row.createCell(1);
                cell.setCellValue("学号");
                cell = row.createCell(2);
                cell.setCellValue("姓名");
                cell = row.createCell(3);
                cell.setCellValue("总成绩");


                int num = excelData.getStudentId();
                cell = row.createCell(4);

                cell.setCellValue(excelData.getSchemeName());
                tempCell = 5;

                int step = i + 1;

                while (  step < excelDataList.size() && num == excelDataList.get(step).getStudentId()) {
                    cell = row.createCell(tempCell);
                    tempCell++;
                    cell.setCellValue(excelDataList.get(step).getSchemeName());
                    step++;
                }
                tempCell = 0;
                tempRow = 0;
            }
            if (tempStudentId != excelData.getStudentId()) {
                tempRow++;
                tempCell = 0;
                tempStudentId = excelData.getStudentId();


                row = sheet.createRow(tempRow);
                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getClassName());


                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getUsername());

                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getStudentName());

                if (saveRow.getCell(tempCell) != null && !String.valueOf(saveRow.getCell(tempCell)).equals(excelData.getSchemeName())) {
                    i--;
                    tempCell++;
                    continue;
                }
                cell = row.createCell(tempCell++);
                cell.setCellValue(excelData.getScore());
            } else {
/*
                Cell cell1 = sheet.getRow(0).getCell(tempCell);
                if (cell1==null) sheet.createRow(0).createCell(tempCell).setCellValue(excelData.getSchemeName());
*/

                if (saveRow.getCell(tempCell) != null && !String.valueOf(saveRow.getCell(tempCell)).equals(excelData.getSchemeName())) {
                    i--;
                    tempCell++;
                    continue;
                }
                cell = saveRow.createCell(tempCell);
                cell.setCellValue(excelData.getSchemeName());
                cell = row.createCell(tempCell++);

                cell.setCellValue(excelData.getScore());

            }

        }


        String fileName = "mytest.xlsx";
        File file = new File(fileName);
        if (file.exists()) {
            file.delete();
            file = new File(fileName);
        }
        FileOutputStream fileOutputStream = null;
        try {
            fileOutputStream = new FileOutputStream(file);
            workbook.write(fileOutputStream);
        } catch (FileNotFoundException e) {
            log.error("文件不存在");
            System.out.println("Error");
        } catch (IOException e) {
            log.error("输入流出错");
            System.out.println("Error2");
        } finally {
            try {
                if (fileOutputStream != null) fileOutputStream.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        return fileName;
    }

    public static void downLoadToClient(String fileName, HttpServletRequest request, HttpServletResponse response) {

        File file = new File(fileName);
        if (!file.exists()) {
            log.error("目标文件不存在");
            return;
        }
        BufferedInputStream bis = null;
        BufferedOutputStream bos = null;
        try {
            //同一个窗口下载多次  清空空白流
            response.reset();
            bis = new BufferedInputStream(new FileInputStream(file));
            bos = new BufferedOutputStream(response.getOutputStream());

            fileName = URLEncoder.encode("学生成绩", "UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            int len;
            byte[] bytes = new byte[1024];
            while ((len = bis.read(bytes)) != -1) bos.write(bytes, 0, len);
            bos.flush();
            log.info("下载完成");

        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            try {
                if (bis != null) bis.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            try {
                if (bos != null) bos.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }

        }


    }


}
