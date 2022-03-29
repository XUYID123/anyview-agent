package com.anyview.exercise.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.DetectionEnum;
import com.anyview.constants.EnumConstants;
import com.anyview.dao.*;
import com.anyview.entity.*;
import com.anyview.exercise.controller.CodeBaseController;
import com.anyview.exercise.dto.DetectionBatchDetailDto;
import com.anyview.exercise.dto.DetectionBatchDto;
import com.anyview.exercise.dto.DetectionBatchRecordDto;
import com.anyview.exercise.dto.DetectionResultDto;
import com.anyview.exercise.service.*;
import com.anyview.exercise.service.constant.CodeBaseStatusConstant;
import com.anyview.exercise.util.*;
import com.anyview.utils.similarCalculations.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.apache.poi.common.usermodel.HyperlinkType;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFCell;
import org.apache.poi.xssf.streaming.SXSSFRow;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.tools.zip.ZipOutputStream;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.AsyncResult;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.commons.CommonsMultipartFile;

import javax.mail.internet.MimeMessage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

/**
 * @Author hwy
 * @Date 2021/4/19
 */

@Service
@Slf4j
public class DetectionServiceImpl implements DetectionService {

    @Autowired
    ExerciseService exerciseService;
    @Autowired
    StudentService studentService;
    @Autowired
    QuestionService questionService;
    @Autowired
    SchemeService schemeService;
    @Autowired
    SchemeContentTableService schemeContentTableService;
    @Autowired
    ClassDao classDao;
    @Autowired
    CourseDao courseDao;
    @Autowired
    SchemeDao schemeDao;
    @Autowired
    TeacherService teacherService;
    @Autowired
    ManagerService managerService;
    @Autowired
    CourseArrangeDao courseArrangeDao;
    @Autowired
    private CourseArrangeAndSchemeDao courseArrangeAndSchemeDao;
    @Autowired
    DetectionSingleDao detectionSingleDao;
    @Autowired
    DetectionSingleRecordDao detectionSingleRecordDao;
    @Autowired
    DetectionPairDao detectionPairDao;
    @Autowired
    DetectionBatchDao detectionBatchDao;
    @Autowired
    DetectionBatchRecordDao detectionBatchRecordDao;
    @Autowired
    JavaMailSender mailSender;
    @Autowired
    CodeBaseDao codeBaseDao;
    @Autowired
    ExerciseDao exerciseDao;


    @Value("${detection.path}")
    private String SERVER_PATH;
    private static String REQUEST_PATH = "/detection-file/";
    private static Integer SINGLE_LIMIT = 10;
    private static Integer PAIR_LIMIT = 100;
    private static Integer BATCH_LIMIT = 2;
    private static String FROM_EMAIL = "ad_progview@foxmail.com";

    @Override
    @Async("fixedThreadExecutor")
    public Future<List<DetectionResultDto>> singleDetection(Long vId, Long pId, Long sId, Long createId, Date date) throws DocumentException {
        List<DetectionResultDto> drDtoList = new ArrayList<>();
        String fpc1 = exerciseService.getExercise(pId, vId, sId).getFirstPastCode();
        if (fpc1!=null && !fpc1.isEmpty()){
            FileGrammar fg1, fg2;
            DetectionSingleRecord singleRecord;
            double similaritySum=0.0, countSum=0.0, avgSum=0.0, clusterSum=0.0;
            String singleId = UUID.randomUUID().toString().replace("-", "").toLowerCase();
            String pName = questionService.getById(pId).getName();
            HashMap<String, Object> map = new HashMap<>();
            map.put("pid",pId);
            map.put("enable", CodeBaseStatusConstant.ENABLE);
            List<CodeBase> codeBaseList = codeBaseDao.findByParams(map);
            if(codeBaseList.size()<=0){
                //还未有相关代码库的题目此时检测会直接返回空，前端根据是否为空来提示用户
                return new AsyncResult<>(new ArrayList<>());
            }
            String answer1 = DocumentHelper.parseText(fpc1).getRootElement().getText();
            Student stu1 = studentService.simpleFind(sId);
            String file1name = stu1.getUsername()+"_"+stu1.getName();
            String subPath = "DetectionResult" +"/"+ createId +"/"+ new SimpleDateFormat("yyyyMMddhhmmss").format(date);
            File output=new File(SERVER_PATH + subPath);
            output.mkdirs();

            //保存本次检测信息
            DetectionSingle single = new DetectionSingle();
            single.setId(singleId);
            single.setCreateId(createId);
            single.setCreateTime(date);
            single.setFileName(file1name);
            single.setPName(pName);
            single.setSimilarity(0.0);
            single.setCount(0.0);
            single.setAvg(0.0);
            single.setCluster(0.0);
            detectionSingleDao.insert(single);

            for (int i=0; i<codeBaseList.size(); i++) {
                String fpc2 = codeBaseList.get(i).getCode();
                Exercise exercise = exerciseDao.find(codeBaseList.get(i).getVersion());
                if (fpc2!=null && !fpc2.isEmpty() && !(exercise.getSid().equals(sId))){
                    String answer2 = DocumentHelper.parseText(fpc2).getRootElement().getText();
                    Student stu2 = studentService.simpleFind(exercise.getSid());
                    String file2name = stu2.getUsername()+"_"+stu2.getName();
                    //调用AnyviewC编译器进行文法编译
                    DetectionResult dr;
                    AnyviewC anyc = new AnyviewC();
                    fg1 = anyc.ac(answer1);
                    fg2 = anyc.ac(answer2);
                    //文法失败情况下使用GST算法
                    if (!fg1.isFlag() || !fg2.isFlag()){
                        GSTGeneral gstGeneral = GSTGeneral.getGstGeneral();
                        dr = gstGeneral.gstCompere(file1name,file2name,answer1, answer2, 10);
                    } else {
                        RowSelected rs = RowSelected.getRowSelected();
                        dr = rs.rowSelected(file1name,file2name,answer1, answer2, fg1, fg2, 0.75);
                    }
                    //计算整个检测各个数据的平均值
                    similaritySum += dr.getSimilarity();
                    countSum = dr.getCount();
                    avgSum += dr.getAvg();
                    clusterSum += dr.getCluster();
                    //生成检测报告
                    try {
                        HtmlReport hr = HtmlReport.getHtmlReport();
                        hr.generateReport(output, dr, i);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    DetectionResultDto drDto = new DetectionResultDto();
                    BeanUtils.copyProperties(dr, drDto);
                    drDto.setPath(REQUEST_PATH + subPath + "/detection"+i+"/index.html");
                    drDtoList.add(drDto);
                    //保存每两份答案的检测结果
                    singleRecord = new DetectionSingleRecord();
                    singleRecord.setSingleId(singleId);
                    singleRecord.setFileNameA(file1name);
                    singleRecord.setFileNameB(file2name);
                    singleRecord.setPName(pName);
                    singleRecord.setSimilarity(drDto.getSimilarity());
                    singleRecord.setCount(drDto.getCount());
                    singleRecord.setAvg(drDto.getAvg());
                    singleRecord.setCluster(drDto.getCluster());
                    singleRecord.setPath(drDto.getPath());
                    detectionSingleRecordDao.insert(singleRecord);
                }
            }

            //更新检测数据
            single.setSimilarity(similaritySum/codeBaseList.size());
            single.setCount(countSum/codeBaseList.size());
            single.setAvg(avgSum/codeBaseList.size());
            single.setCluster(clusterSum/codeBaseList.size());
            detectionSingleDao.updateData(single);
            //检测完毕
            detectionSingleDao.isDetecting(singleId);

            //检查历史记录数量是否在额定值内
            List<DetectionSingle> singleList = detectionSingleDao.findByCreateId(createId, 1, 0);
            //若超出额定值，则删除最早一次的检测记录
            if (singleList.size() > SINGLE_LIMIT){
                singleList.sort(new SortComparator(DetectionSingle.class, "createTime", "asc", "createTime"));
                String[] clear = new String[]{singleList.get(0).getId()};
                clearSingle(clear);
            }
        }
        return new AsyncResult<>(drDtoList);
    }

    @Override
    public List<DetectionSingle> getSingle(Long createId) {
        return detectionSingleDao.findByCreateId(createId, null, null);
    }

    @Override
    public List<DetectionSingleRecord> getSingleRecord(String singleId) {
        return detectionSingleRecordDao.findBySingleId(singleId);
    }

    @Override
    public Long[] clearSingle(String[] singleIds) {
        Long[] result = new Long[]{0L,0L};
        for (String singleId : singleIds) {
            //置“正在清除”标志位
            detectionSingleDao.isClearing(singleId);
            //删除服务器上的检测报告
            DetectionSingleRecord singleRecord = detectionSingleRecordDao.findBySingleId(singleId).get(0);
            String[] split = singleRecord.getPath().split("/");
            try {
                String tmpPath = SERVER_PATH + "tmp/";
                if (!(new File(tmpPath).exists())){
                    Runtime.getRuntime().exec("mkdir " + tmpPath);
                }
                String command = "rsync --delete-before -d " + tmpPath +" "+ SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ split[split.length-3] +"/";
                ShellUtil.execShell(command);
            } catch (IOException e) {
                log.error("命令删除文件异常", e);
            }

            //将信息表记录置为不可用并删除结果
            result[0] += detectionSingleDao.clear(singleId);
            result[1] += detectionSingleRecordDao.deleteRecord(singleId);
        }
        return result;
    }

    @Override
    public Long deleteSingle(String[] singleIds) {
        Long result = 0L;
        for (String singleId : singleIds) {
            //删除信息表记录
            result += detectionSingleDao.delete(singleId);
        }
        return result;
    }

    @Override
    public void mailSingle(Long createId, Long roleId, String[] singleIds) {
        for (String singleId : singleIds) {
            List<DetectionSingleRecord> recordList = detectionSingleRecordDao.findBySingleId(singleId);
            DetectionSingleRecord singleRecord = recordList.get(0);
            String[] split = singleRecord.getPath().split("/");

            //将检测报告复制到临时目录下
            String fileName = split[split.length-3] + "_单人检测";
            File srcDir = new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ split[split.length-3]);
            File destDir = new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName + "/检测报告");
            try {
                FileUtils.copyDirectory(srcDir, destDir);
            } catch (IOException e) {
                e.printStackTrace();
            }

            //导出检测结果excel
            File excelFile;
            FileOutputStream out = null;
            SXSSFWorkbook wb = null;
            try {
                excelFile = new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName +"/"+ fileName+ ".xlsx");
                wb = new SXSSFWorkbook();
                SXSSFSheet sheet = wb.createSheet();
                //全局单元格样式
                CellStyle style = wb.createCellStyle();
                style.setAlignment(HorizontalAlignment.CENTER);
                style.setVerticalAlignment(VerticalAlignment.CENTER);
                //表头字体样式
                Font font = wb.createFont();
                font.setFontName("等线");
                font.setFontHeightInPoints((short) 11);
                font.setBold(true);
                //写入表头，赋予样式
                SXSSFRow row = sheet.createRow(0);
                String[] columnName = {"学生1","学生2","题目编号","相似度","相同字符数","平均值","特征值","检测报告"};
                style.setFont(font);
                for (short i=0; i<columnName.length; i++){
                    Cell c = row.createCell(i);
                    c.setCellValue(columnName[i]);
                    c.setCellStyle(style);
                }
                //内容字体样式（在表头样式的基础上取消加粗）
                font.setBold(false);
                style.setFont(font);
                //写入内容
                for (int i=0; i<recordList.size(); i++){
                    row = sheet.createRow(i+1);
                    DetectionSingleRecord record = recordList.get(i);
                    row.createCell((short) 0).setCellValue(record.getFileNameA());
                    row.createCell((short) 1).setCellValue(record.getFileNameB());
                    row.createCell((short) 2).setCellValue(record.getPName());
                    row.createCell((short) 3).setCellValue(ExcelUtil.keepTwoDecimalPlaces(record.getSimilarity()*100)+"%");
                    row.createCell((short) 4).setCellValue(record.getCount());
                    row.createCell((short) 5).setCellValue(ExcelUtil.keepTwoDecimalPlaces(record.getAvg()));
                    row.createCell((short) 6).setCellValue(ExcelUtil.keepTwoDecimalPlaces(record.getCluster()));
                    //设置超链接
                    SXSSFCell cell = row.createCell((short) 7);
                    Hyperlink hyperlink = wb.getCreationHelper().createHyperlink(HyperlinkType.FILE);
                    String[] folderNum = record.getPath().split("/");
                    hyperlink.setAddress("检测报告/" + folderNum[folderNum.length-2] +"/"+ split[split.length-1]);
                    cell.setHyperlink(hyperlink);
                    cell.setCellValue("点击查看");
                    //赋予内容样式
                    for (short j=0; j<columnName.length; j++){
                        row.getCell(j).setCellStyle(style);
                    }
                }
                //最后设置自适应列宽
                sheet.trackAllColumnsForAutoSizing();
                for (short i=0; i<columnName.length; i++){
                    sheet.autoSizeColumn(i);
                    //调整中文自适应列宽
                    sheet.setColumnWidth(i, sheet.getColumnWidth(i)*17/10);
                }
                //冻结首行
                sheet.createFreezePane(columnName.length, 1);
                //写入文件
                out = new FileOutputStream(excelFile);
                wb.write(out);
                out.flush();
            } catch (IOException e) {
                log.error("export IOException", e);
            } finally {
                try {
                    if (out != null) {
                        out.close();
                    }
                    //删除之前保存的临时文件
                    if (wb != null) {
                        wb.dispose();
                    }
                } catch (IOException e) {
                    log.error("流关闭异常", e);
                }
            }

            //打压缩包
            try {
                ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName + ".zip")));
                File inputFile = new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName +"/");
                ZipUtil.toZip(inputFile, zos, true);
                zos.close();
            } catch (Exception e) {
                log.error("压缩文件异常", e);
            }
        }

        //发送邮件
        String toEmail;
        if (roleId.equals(EnumConstants.authorityEnum.teacher.getValue())){
            toEmail = teacherService.find(createId).getEmail();
        }else {
            toEmail = managerService.find(createId).getEmail();
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);
            helper.setSubject("[Anyview System] 检测报告");
            helper.setText("请及时查收附件");
            helper.setFrom(FROM_EMAIL);
            helper.setTo(toEmail);
            for (String singleId : singleIds) {
                String[] split = detectionSingleRecordDao.findBySingleId(singleId).get(0).getPath().split("/");
                String fileName = split[split.length-3] + "_单人检测";
                helper.addAttachment(fileName + ".zip", new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName + ".zip"));
            }
            mailSender.send(mimeMessage);
        } catch (Exception e) {
            log.error("邮件发送异常", e);
        }

        //删除临时文件夹和生成的zip包
        try {
            String tmpPath = SERVER_PATH + "tmp/";
            if (!(new File(tmpPath).exists())){
                Runtime.getRuntime().exec("mkdir " + tmpPath);
            }
            for (String singleId : singleIds) {
                String[] split = detectionSingleRecordDao.findBySingleId(singleId).get(0).getPath().split("/");
                String fileName = split[split.length-3] + "_单人检测";
                String command = "rsync --delete-before -d " + tmpPath +" "+ SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName +"/";
                ShellUtil.execShell(command);
                FileUtils.forceDelete(new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName + ".zip"));
            }
        } catch (IOException e){
            log.error("文件删除异常", e);
        }
    }

    @Override
    public JSONObject importFile(MultipartFile multipartFile, File file) throws IOException {
        FileUtils.copyInputStreamToFile(multipartFile.getInputStream(),file);
        InputStreamReader isr = null;
        if (file!=null){
            isr = new InputStreamReader(new FileInputStream(file), "GBK");
        }
        //逐行读取文件内容
        BufferedReader reader = new BufferedReader(isr);
        String tempString;
        String content = null;
        while ((tempString = reader.readLine())!=null){
            if (content==null){
                content = tempString + "\n";
            }else {
                content = content + tempString + "\n";
            }
        }
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("fileName", multipartFile.getOriginalFilename());
        jsonObject.put("content", content);
        reader.close();
        return jsonObject;
    }

    /**
     * 定时删除上传的文件，每天5点触发
     */
    @Scheduled(cron = "0 0 5 * * ?")
    public void deleteImport() {
        try {
            String tmpPath = SERVER_PATH + "tmp/";
            if (!(new File(tmpPath).exists())){
                Runtime.getRuntime().exec("mkdir " + tmpPath);
            }
            String deletePath = SERVER_PATH + "fileUpload/";
            if (!(new File(deletePath).exists())){
                log.info("执行定时删除任务");
                String command = "rsync --delete-before -d " + tmpPath +" "+ deletePath;
                ShellUtil.execShell(command);
            }
        } catch (IOException e) {
            log.error("命令删除文件异常", e);
        }
    }

    @Override
    public DetectionResultDto pairDetectionImport(Map<String, String> map, Long createId, Date date) {
        DetectionResult dr;
        String file1name = map.get("name1");
        String file2name = map.get("name2");
        String answer1 = map.get("content1");
        String answer2 = map.get("content2");
        String subPath = "DetectionResult" +"/"+ createId +"/"+ new SimpleDateFormat("yyyyMMddhhmmss").format(date);
        File output=new File(SERVER_PATH + subPath);
        output.mkdirs();

        //调用AnyviewC编译器进行文法编译
        AnyviewC anyc = new AnyviewC();
        FileGrammar fg1 = anyc.ac(answer1);
        FileGrammar fg2 = anyc.ac(answer2);
        //文法失败情况下使用GST算法
        if (!fg1.isFlag() || !fg2.isFlag()){
            GSTGeneral gstGeneral = GSTGeneral.getGstGeneral();
            dr = gstGeneral.gstCompere(file1name,file2name,answer1, answer2, 10);
        } else {
            RowSelected rs = RowSelected.getRowSelected();
            dr = rs.rowSelected(file1name,file2name,answer1, answer2, fg1, fg2, 0.75);
        }
        //生成检测报告
        try {
            HtmlReport hr = HtmlReport.getHtmlReport();
            hr.generateReport(output, dr, 0);
        } catch (Exception e) {
            e.printStackTrace();
        }
        DetectionResultDto drDto = new DetectionResultDto();
        BeanUtils.copyProperties(dr, drDto);
        drDto.setPath(REQUEST_PATH + subPath + "/detection"+0+"/index.html");

        //保存本次检测结果
        DetectionPair pair = new DetectionPair();
        pair.setCreateId(createId);
        pair.setCreateTime(date);
        pair.setFileNameA(file1name);
        pair.setFileNameB(file2name);
        pair.setSimilarity(drDto.getSimilarity());
        pair.setCount(drDto.getCount());
        pair.setAvg(drDto.getAvg());
        pair.setCluster(drDto.getCluster());
        pair.setPath(drDto.getPath());
        detectionPairDao.insert(pair);

        //检查历史记录数量是否在额定值内
        List<DetectionPair> pairList = detectionPairDao.findByCreateId(createId, 1);
        //若超出额定值，则删除最早一次的检测记录
        if (pairList.size() > PAIR_LIMIT){
            pairList.sort(new SortComparator(DetectionPair.class, "createTime", "asc", "createTime"));
            Long[] clear = new Long[]{pairList.get(0).getId()};
            clearPair(clear);
        }
        return drDto;
    }

    @Override
    public DetectionResultDto pairDetectionOnline(Long vId, Long pId, Long sId1, Long sId2, Long createId, Date date) throws DocumentException {
        DetectionResultDto drDto = new DetectionResultDto();
        String fpc1 = exerciseService.getExercise(pId, vId, sId1).getFirstPastCode();
        String fpc2 = exerciseService.getExercise(pId, vId, sId2).getFirstPastCode();
        if (fpc1!=null && !fpc1.isEmpty() && fpc2!=null && !fpc2.isEmpty()){
            DetectionResult dr;
            Student stu1 = studentService.simpleFind(sId1);
            Student stu2 = studentService.simpleFind(sId2);
            String file1name = stu1.getUsername()+"_"+stu1.getName();
            String file2name = stu2.getUsername()+"_"+stu2.getName();
            String answer1 = DocumentHelper.parseText(fpc1).getRootElement().getText();
            String answer2 = DocumentHelper.parseText(fpc2).getRootElement().getText();
            String subPath = "DetectionResult" +"/"+ createId +"/"+ new SimpleDateFormat("yyyyMMddhhmmss").format(date);
            File output=new File(SERVER_PATH + subPath);
            output.mkdirs();

            //调用AnyviewC编译器进行文法编译
            AnyviewC anyc = new AnyviewC();
            FileGrammar fg1 = anyc.ac(answer1);
            FileGrammar fg2 = anyc.ac(answer2);
            //文法失败情况下使用GST算法
            if (!fg1.isFlag() || !fg2.isFlag()){
                GSTGeneral gstGeneral = GSTGeneral.getGstGeneral();
                dr = gstGeneral.gstCompere(file1name,file2name,answer1, answer2, 10);
            } else {
                RowSelected rs = RowSelected.getRowSelected();
                dr = rs.rowSelected(file1name,file2name,answer1, answer2, fg1, fg2, 0.75);
            }
            //生成检测报告
            try {
                HtmlReport hr = HtmlReport.getHtmlReport();
                hr.generateReport(output, dr, 0);
            } catch (Exception e) {
                e.printStackTrace();
            }
            BeanUtils.copyProperties(dr, drDto);
            drDto.setPath(REQUEST_PATH + subPath + "/detection"+0+"/index.html");

            //保存本次检测结果
            DetectionPair pair = new DetectionPair();
            pair.setCreateId(createId);
            pair.setCreateTime(date);
            pair.setFileNameA(file1name);
            pair.setFileNameB(file2name);
            pair.setPName(questionService.getById(pId).getName());
            pair.setSimilarity(drDto.getSimilarity());
            pair.setCount(drDto.getCount());
            pair.setAvg(drDto.getAvg());
            pair.setCluster(drDto.getCluster());
            pair.setPath(drDto.getPath());
            detectionPairDao.insert(pair);

            //检查历史记录数量是否在额定值内
            List<DetectionPair> pairList = detectionPairDao.findByCreateId(createId, 1);
            //若超出额定值，则删除最早一次的检测记录
            if (pairList.size() > PAIR_LIMIT){
                pairList.sort(new SortComparator(DetectionPair.class, "createTime", "asc", "createTime"));
                Long[] clear = new Long[]{pairList.get(0).getId()};
                clearPair(clear);
            }
        }
        return drDto;
    }

    @Override
    public List<DetectionPair> getPair(Long createId) {
        return detectionPairDao.findByCreateId(createId, null);
    }

    @Override
    public Long clearPair(Long[] ids) {
        Long result = 0L;
        for (Long id : ids) {
            //置“正在清除”标志位
            detectionPairDao.isClearing(id);
            //删除服务器上的检测报告
            DetectionPair pair = detectionPairDao.find(id);
            String[] split = pair.getPath().split("/");
            boolean flag = FileUtil.deleteDir(new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ split[split.length-3]));
            //将数据库记录置为不可用
            if (flag) {
                result += detectionPairDao.clear(id);
            }
        }
        return result;
    }

    @Override
    public Long deletePair(Long[] ids) {
        Long result = 0L;
        for (Long id : ids) {
            //删除数据库记录
            result += detectionPairDao.delete(id);
        }
        return result;
    }

    @Override
    public void mailPair(Long createId, Long roleId, Long[] ids) {
        for (Long id : ids) {
            DetectionPair pair = detectionPairDao.find(id);
            String[] split = pair.getPath().split("/");

            //将检测报告复制到临时目录下
            String fileName = new String((split[split.length-3] + "_两两检测").getBytes(StandardCharsets.UTF_8));
            File srcDir = new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ split[split.length-3]);
            File destDir = new File(new String((SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName + "/检测报告").getBytes(StandardCharsets.UTF_8)));
            destDir.mkdirs();
            try {
                FileUtils.copyDirectory(srcDir, destDir);
            } catch (IOException e) {
                e.printStackTrace();
            }

            //导出检测结果excel
            File excelFile;
            FileOutputStream out = null;
            SXSSFWorkbook wb = null;
            try {
                excelFile = new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName +"/"+ fileName+ ".xlsx");
                wb = new SXSSFWorkbook();
                SXSSFSheet sheet = wb.createSheet();
                //全局单元格样式
                CellStyle style = wb.createCellStyle();
                style.setAlignment(HorizontalAlignment.CENTER);
                style.setVerticalAlignment(VerticalAlignment.CENTER);
                //表头字体样式
                Font font = wb.createFont();
                font.setFontName("等线");
                font.setFontHeightInPoints((short) 11);
                font.setBold(true);
                //写入表头，赋予样式
                SXSSFRow row = sheet.createRow(0);
                String[] columnName = {"学生1","学生2","题目编号","相似度","相同字符数","平均值","特征值","检测报告"};
                style.setFont(font);
                for (short i=0; i<columnName.length; i++){
                    Cell c = row.createCell(i);
                    c.setCellValue(columnName[i]);
                    c.setCellStyle(style);
                }
                //内容字体样式（在表头样式的基础上取消加粗）
                font.setBold(false);
                //写入内容
                row = sheet.createRow(1);
                row.createCell((short) 0).setCellValue(pair.getFileNameA());
                row.createCell((short) 1).setCellValue(pair.getFileNameB());
                row.createCell((short) 2).setCellValue(pair.getPName());
                row.createCell((short) 3).setCellValue(ExcelUtil.keepTwoDecimalPlaces(pair.getSimilarity()*100)+"%");
                row.createCell((short) 4).setCellValue(pair.getCount());
                row.createCell((short) 5).setCellValue(ExcelUtil.keepTwoDecimalPlaces(pair.getAvg()));
                row.createCell((short) 6).setCellValue(ExcelUtil.keepTwoDecimalPlaces(pair.getCluster()));
                //设置超链接
                SXSSFCell cell = row.createCell((short) 7);
                Hyperlink hyperlink = wb.getCreationHelper().createHyperlink(HyperlinkType.FILE);
                hyperlink.setAddress("检测报告/" + split[split.length-2] +"/"+ split[split.length-1]);
                cell.setHyperlink(hyperlink);
                cell.setCellValue("点击查看");
                //赋予内容样式
                style.setFont(font);
                for (short i=0; i<columnName.length; i++){
                    row.getCell(i).setCellStyle(style);
                }
                //最后设置自适应列宽
                sheet.trackAllColumnsForAutoSizing();
                for (short i=0; i<columnName.length; i++){
                    sheet.autoSizeColumn(i);
                    //调整中文自适应列宽
                    sheet.setColumnWidth(i, sheet.getColumnWidth(i)*17/10);
                }
                //冻结首行
                sheet.createFreezePane(columnName.length, 1);
                //写入文件
                out = new FileOutputStream(excelFile);
                wb.write(out);
                out.flush();
            } catch (IOException e) {
                log.error("export IOException", e);
            } finally {
                try {
                    if (out != null) {
                        out.close();
                    }
                    //删除之前保存的临时文件
                    if (wb != null) {
                        wb.dispose();
                    }
                } catch (IOException e) {
                    log.error("流关闭异常", e);
                }
            }

            //打压缩包
            try {
                ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName + ".zip")));
                File inputFile = new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName +"/");
                ZipUtil.toZip(inputFile, zos, true);
                zos.close();
            } catch (Exception e) {
                log.error("压缩文件异常", e);
            }
        }

        //发送邮件
        String toEmail;
        if (roleId.equals(EnumConstants.authorityEnum.teacher.getValue())){
            toEmail = teacherService.find(createId).getEmail();
        }else {
            toEmail = managerService.find(createId).getEmail();
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);
            helper.setSubject("[Anyview System] 检测报告");
            helper.setText("请及时查收附件");
            helper.setFrom(FROM_EMAIL);
            helper.setTo(toEmail);
            for (Long id : ids) {
                String[] split = detectionPairDao.find(id).getPath().split("/");
                String fileName = split[split.length-3] + "_两两检测";
                helper.addAttachment(fileName + ".zip", new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName + ".zip"));
            }
            mailSender.send(mimeMessage);
        } catch (Exception e) {
            log.error("邮件发送异常", e);
        }

        //删除临时文件夹和生成的zip包
        try {
            for (Long id : ids) {
                String[] split = detectionPairDao.find(id).getPath().split("/");
                String fileName = new String((split[split.length-3] + "_两两检测").getBytes(StandardCharsets.UTF_8));
                FileUtils.deleteDirectory(new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName + "/"));
                FileUtils.forceDelete(new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ fileName + ".zip"));
            }
        } catch (IOException e) {
            log.error("文件删除异常", e);
        }
    }

    @Override
    @Async("fixedThreadExecutor")
    public Future<List<BatchDetectionResult>> batchDetectionImport(List<MultipartFile> multipartFiles,Long createId, Date date) throws IOException {
        String batchId = UUID.randomUUID().toString().replace("-", "").toLowerCase();
        //保存本次检测信息（上传检测的批号同id）
        DetectionBatch batch = new DetectionBatch();
        batch.setId(batchId);
        batch.setType(DetectionEnum.BatchTypeEnum.batchImport.getValue());
        batch.setBatchCode(batchId);
        batch.setCreateId(createId);
        batch.setCreateTime(date);
        detectionBatchDao.insert(batch);

        //获取文件的上一级目录名称
        List<Map<String,Object>> mapList = new ArrayList<>();
        for (MultipartFile file : multipartFiles) {
            if (file instanceof CommonsMultipartFile){
                Map<String,Object> map = new HashMap<>();
                CommonsMultipartFile f = (CommonsMultipartFile) file;
                String name = f.getFileItem().getName();
                String[] split = name.split("/");
                String folderName = split[split.length-2];
                map.put("folder",folderName);
                map.put("file",file);
                mapList.add(map);
            }
        }
        //set收集所有出现过的文件夹名（去重）
        Set<Object> folderSet = new HashSet<>();
        for (Map<String, Object> tmp : mapList) {
            folderSet.add(tmp.get("folder"));
        }
        //遍历set，根据文件夹名对文件进行归类
        Map<String,Object> resultMap = new HashMap<>();
        Iterator<Object> it0 = folderSet.iterator();
        while (it0.hasNext()){
            String sortFolder = (String) it0.next();
            List<Map<String, Object>> sortList = new ArrayList<>();
            for (Map<String, Object> tmp : mapList) {
                if (sortFolder.equals(tmp.get("folder"))){
                    sortList.add(tmp);
                }
            }
            resultMap.put(sortFolder,sortList);
        }
        //遍历resultMap，将同一文件夹下的文件封装为文件数组，（逐个文件夹）上传至服务器并检测
        Iterator<Object> it = folderSet.iterator();
        List<BatchDetectionResult> batchDetectionResults = new ArrayList<>();
        while (it.hasNext()){
            String folder = (String) it.next();
            List<Map<String,Object>> fileList = (List<Map<String,Object>>) resultMap.get(folder);
            File[] files = new File[fileList.size()];
            String fileCode = UUID.randomUUID().toString().replace("-", "").toLowerCase();
            for (int i=0; i<fileList.size(); i++){
                CommonsMultipartFile file = (CommonsMultipartFile) fileList.get(i).get("file");
                File uploadFile = new File(SERVER_PATH +"fileUpload"+"/"+fileCode+"/"+file.getOriginalFilename());
                FileUtils.copyInputStreamToFile(file.getInputStream(),uploadFile);
                FileUtils.lineIterator(uploadFile,"GBK");
                files[i] = uploadFile;
            }
            BatchDetection batchDetection = new BatchDetection(files, SERVER_PATH, createId, date);
            try {
                List<BatchDetectionResult> result = batchDetection.Detection();
                batchDetectionResults.addAll(result);

            } catch (Exception e) {
                e.getCause();
            }
        }

        //保存每两份答案的检测结果
        for (BatchDetectionResult bdr : batchDetectionResults) {
            DetectionBatchRecord batchRecord = new DetectionBatchRecord();
            batchRecord.setBatchId(batchId);
            batchRecord.setFileNameA(bdr.getFileAname());
            batchRecord.setFileNameB(bdr.getFileBname());
            batchRecord.setSimilarity(bdr.getSimilarity());
            batchRecord.setCount(bdr.getCount());
            batchRecord.setAvg(bdr.getAvg());
            batchRecord.setCluster(bdr.getCluster());
            batchRecord.setPath(bdr.getOutputLocal());
            detectionBatchRecordDao.insert(batchRecord);
        }

        //检测完毕
        detectionBatchDao.isDetecting(batchId);

        //检查历史记录数量是否在额定值内
        List<DetectionBatch> batchList = detectionBatchDao.findBatch(createId, DetectionEnum.BatchTypeEnum.batchImport.getValue(), 1, 0);
        //若超出额定值，则删除最早一批次的检测记录
        if (batchList.size() > BATCH_LIMIT){
            batchList.sort(new SortComparator(DetectionBatch.class, "createTime", "asc", "createTime"));
            String[] clear = new String[]{batchList.get(0).getBatchCode()};
            clearBatch(clear);
        }
        return new AsyncResult<>(batchDetectionResults);
    }

    @Override
    @Async("singleThreadExecutor")
    public Future<List<DetectionResultDto>> batchDetectionOnline(Long[] cIds, Long courseId, Long vId, Long createId, Date date) throws DocumentException {
        String batchCode = UUID.randomUUID().toString().replace("-", "").toLowerCase();
        DetectionBatch batch = new DetectionBatch();
        batch.setBatchCode(batchCode);
        batch.setType(DetectionEnum.BatchTypeEnum.batchOnline.getValue());
        batch.setCreateId(createId);
        batch.setCreateTime(date);

        List<DetectionResultDto> drDtoList = new ArrayList<>();
        for (Long cId : cIds) {
            //课程缺省时查询所有课程和作业表
            if (courseId == null){
                Map<String,Object> cIdMap = new HashMap<>();
                cIdMap.put("classId", cId);
                List<CourseArrange> caList = courseArrangeDao.findByParams(cIdMap);
                List<Long> vIdList = courseArrangeAndSchemeDao.findByParams(cIdMap).stream().map(CourseArrangeAndScheme::getSchemeId).collect(Collectors.toList());
                //获取每门课程下的所有作业表
                for (CourseArrange ca : caList) {
                    List<Scheme> schemeList = schemeService.getByCourseId(ca.getCourseId());
                    //获取每个作业表下的所有题目
                    for (Scheme scheme : schemeList) {
                        if (vIdList.contains(scheme.getId())){
                            drDtoList = batchCheck(batch, cId, ca.getCourseId(), scheme.getId(), createId, date);
                        }
                    }
                }
                detectionBatchDao.isDetecting(batchCode);
            }else {
                //作业表缺省时查询所有作业表
                Map<String,Object> cIdMap = new HashMap<>();
                cIdMap.put("classId", cId);
                List<Long> vIdList = courseArrangeAndSchemeDao.findByParams(cIdMap).stream().map(CourseArrangeAndScheme::getSchemeId).collect(Collectors.toList());
                if (vId == null){
                    List<Scheme> schemeList = schemeService.getByCourseId(courseId);
                    //获取每个作业表下的所有题目
                    for (Scheme scheme : schemeList) {
                        if (vIdList.contains(scheme.getId())){
                            drDtoList = batchCheck(batch, cId, courseId, scheme.getId(), createId, date);
                        }
                    }
                    detectionBatchDao.isDetecting(batchCode);
                }else {
                    drDtoList = batchCheck(batch, cId, courseId, vId, createId, date);
                    detectionBatchDao.isDetecting(batchCode);
                }
            }
        }

        if (drDtoList.isEmpty()){
            detectionBatchDao.clearByBatchCode(batchCode);
        }

        //检查历史记录数量是否在额定值内
        List<DetectionBatch> batchList = detectionBatchDao.findBatch(createId, DetectionEnum.BatchTypeEnum.batchOnline.getValue(), 1, 0);
        //按检测批号去重
        Set<DetectionBatch> batchSet = new TreeSet<>(Comparator.comparing(DetectionBatch::getBatchCode));
        batchSet.addAll(batchList);
        batchList.clear();
        batchList = new ArrayList<>(batchSet);
        //若超出额定值，则删除最早一批次的检测记录
        if (batchList.size() > BATCH_LIMIT){
            batchList.sort(new SortComparator(DetectionBatch.class, "createTime", "asc", "createTime"));
            String[] clear = new String[]{batchList.get(0).getBatchCode()};
            clearBatch(clear);
        }
        return new AsyncResult<>(drDtoList);
    }

    /**
     * 每份作业表中所有答案两两进行检测 (batchDetectionOnline用),基于代码库实现
     */
    private List<DetectionResultDto> batchCheck(DetectionBatch batch, Long cId, Long courseId, Long vId, Long createId, Date date) throws DocumentException {
        int counter = 0;
        DetectionResult dr;
        List<DetectionResultDto> drDtoList = new ArrayList<>();

        String batchId = UUID.randomUUID().toString().replace("-", "").toLowerCase();
        String subPath = "DetectionResult" +"/"+ createId +"/"+ new SimpleDateFormat("yyyyMMddhhmmss").format(date) +"/"+ batchId;
        File output = new File(SERVER_PATH + subPath);
        output.mkdirs();

        List<SchemeContentTable> sctList = schemeContentTableService.getContentByvId(vId);

        if (!sctList.isEmpty()){
            //保存本次检测信息
            batch.setId(batchId);
            batch.setCId(cId);
            batch.setCourseId(courseId);
            batch.setVId(vId);
            detectionBatchDao.insert(batch);

            for (SchemeContentTable sct : sctList) {
                Long pId = sct.getPid();
                HashMap<String, Object> map = new HashMap<>(3);
                map.put("pid",pId);
                map.put("enable",CodeBaseStatusConstant.ENABLE);
                List<CodeBase> exList = codeBaseDao.findByParams(map);
                //无或者只有自身的时候无法检测
                if(exList.size()<=1){
                    return new ArrayList<>();
                }
                for (int i=0; i<exList.size()-1; i++) {
                    String fpc1=exList.get(i).getCode();
                    if (fpc1!=null && !fpc1.isEmpty()){
                        String answer1 = DocumentHelper.parseText(fpc1).getRootElement().getText();
                        Exercise exercise = exerciseDao.getExerciseContent(exList.get(i).getVersion());
                        Student stu1 = studentService.simpleFind(exercise.getSid());
                        String file1name = stu1.getUsername()+"_"+stu1.getName();
                        for (int j=i+1; j<(exList.size()-1-i); j++){

                            String fpc2=exList.get(j).getCode();
                            if (fpc2!=null && !fpc2.isEmpty()){
                                String answer2 = DocumentHelper.parseText(fpc2).getRootElement().getText();
                                Exercise exercise2 = exerciseDao.getExerciseContent(exList.get(j).getVersion());
                                Student stu2 = studentService.simpleFind(exercise2.getSid());
                                String file2name = stu2.getUsername()+"_"+stu2.getName();
                                //调用AnyviewC编译器进行文法编译
                                AnyviewC anyc = new AnyviewC();
                                FileGrammar fg1 = anyc.ac(answer1);
                                FileGrammar fg2 = anyc.ac(answer2);
                                //文法失败情况下使用GST算法
                                if (!fg1.isFlag() || !fg2.isFlag()){
                                    GSTGeneral gstGeneral = GSTGeneral.getGstGeneral();
                                    dr = gstGeneral.gstCompere(file1name,file2name,answer1, answer2, 10);
                                } else {
                                    RowSelected rs = RowSelected.getRowSelected();
                                    dr = rs.rowSelected(file1name,file2name,answer1, answer2, fg1, fg2, 0.75);
                                }
                                //生成检测报告
                                try {
                                    HtmlReport hr = HtmlReport.getHtmlReport();
                                    hr.generateReport(output, dr, counter);
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                                DetectionResultDto drDto = new DetectionResultDto();
                                BeanUtils.copyProperties(dr, drDto);
                                drDto.setPath(REQUEST_PATH + subPath + "/detection"+counter+"/index.html");
                                counter++;
                                drDtoList.add(drDto);

                                //保存每两份答案的检测结果
                                DetectionBatchRecord batchRecord = new DetectionBatchRecord();
                                batchRecord.setBatchId(batchId);
                                batchRecord.setPId(pId);
                                batchRecord.setSIdA(stu1.getId());
                                batchRecord.setSIdB(stu2.getId());
                                batchRecord.setSimilarity(drDto.getSimilarity());
                                batchRecord.setCount(drDto.getCount());
                                batchRecord.setAvg(drDto.getAvg());
                                batchRecord.setCluster(drDto.getCluster());
                                batchRecord.setPath(drDto.getPath());
                                detectionBatchRecordDao.insert(batchRecord);
                            }
                        }
                    }
                }
            }
        }
        return drDtoList;
    }

    @Override
    public List<DetectionBatch> getBatchImport(Long createId) {
        return detectionBatchDao.findBatch(createId, DetectionEnum.BatchTypeEnum.batchImport.getValue(), null, null);
    }

    @Override
    public List<DetectionBatchRecord> getBatchRecordImport(String batchId) {
        return detectionBatchRecordDao.findByBatchId(batchId);
    }

    @Override
    public List<DetectionBatchDto> getBatchOnline(Long createId) {
        List<DetectionBatchDto> batchDtoList = new ArrayList<>();
        //按batchCode收集
        Set<Object> batchCodeSet = new HashSet<>();
        List<DetectionBatch> batchList = detectionBatchDao.findBatch(createId, DetectionEnum.BatchTypeEnum.batchOnline.getValue(), null, null);
        for (DetectionBatch batch : batchList) {
            batchCodeSet.add(batch.getBatchCode());
        }
        Iterator<Object> it = batchCodeSet.iterator();
        while (it.hasNext()){
            Date createTime = null;
            Set<Object> cIdSet = new HashSet<>();
            Set<Object> courseIdSet = new HashSet<>();
            Set<Object> vIdSet = new HashSet<>();
            String batchCode = (String) it.next();
            for (DetectionBatch batch : batchList) {
                if (batch.getBatchCode().equals(batchCode)){
                    cIdSet.add(batch.getCId());
                    courseIdSet.add(batch.getCourseId());
                    vIdSet.add(batch.getVId());
                    createTime = batch.getCreateTime();
                }
            }
            //判断每个检测批次的缺省项
            DetectionBatchDto batchDto = new DetectionBatchDto();
            String[] cName = new String[cIdSet.size()];
            Iterator<Object> it1 = cIdSet.iterator();
            for (int i=0; it1.hasNext(); i++){
                cName[i] = classDao.find((Long) it1.next()).getName();
            }
            batchDto.setCName(cName);
            if (courseIdSet.size()==1){
                Iterator<Object> it2 = courseIdSet.iterator();
                batchDto.setCourseName(courseDao.find((Long) it2.next()).getName());
                if (vIdSet.size()==1){
                    Iterator<Object> it3 = vIdSet.iterator();
                    batchDto.setVName(schemeDao.find((Long) it3.next()).getName());
                }
            }
            batchDto.setStatus(detectionBatchDao.findBatchDetail(batchCode).get(0).getStatus());
            batchDto.setIsClearing(detectionBatchDao.findBatchDetail(batchCode).get(0).getIsClearing());
            batchDto.setIsDetecting(detectionBatchDao.findBatchDetail(batchCode).get(0).getIsDetecting());
            batchDto.setBatchCode(batchCode);
            batchDto.setCreateTime(createTime);
            batchDtoList.add(batchDto);
        }
        return batchDtoList;
    }

    @Override
    public List<DetectionBatchDetailDto> getBatchDetail(String batchCode) {
        List<DetectionBatchDetailDto> detailDtoList = new ArrayList<>();
        List<DetectionBatch> detailList = detectionBatchDao.findBatchDetail(batchCode);
        for (DetectionBatch detail : detailList) {
            DetectionBatchDetailDto detailDto = new DetectionBatchDetailDto();
            BeanUtils.copyProperties(detail, detailDto);
            detailDto.setCName(classDao.find(detail.getCId()).getName());
            detailDto.setCourseName(courseDao.find(detail.getCourseId()).getName());
            detailDto.setVName(schemeDao.find(detail.getVId()).getName());
            detailDtoList.add(detailDto);
        }
        return detailDtoList;
    }

    @Override
    public List<DetectionBatchRecordDto> getBatchRecordOnline(String batchId, Long sId, Long pId) {
        List<DetectionBatchRecordDto> recordDtoList = new ArrayList<>();
        List<DetectionBatchRecord> recordList = detectionBatchRecordDao.findOnlineBySP(batchId, sId, pId);
        for (DetectionBatchRecord record : recordList) {
            DetectionBatchRecordDto recordDto = new DetectionBatchRecordDto();
            Student student = null;
            if (record.getSIdA().equals(sId)){
                student = studentService.find(record.getSIdB());
            }else if (record.getSIdB().equals(sId)){
                student = studentService.find(record.getSIdA());
            }
            recordDto.setSName(student.getUsername()+"_"+student.getName());
            recordDto.setSimilarity(record.getSimilarity());
            recordDto.setCount(record.getCount());
            recordDto.setAvg(record.getAvg());
            recordDto.setCluster(record.getCluster());
            recordDto.setPath(record.getPath());
            recordDtoList.add(recordDto);
        }
        return recordDtoList;
    }

    @Override
    @Async("fixedThreadExecutor")
    public Future<Long[]> clearBatch(String[] batchCodes) {
        Long[] result = new Long[]{0L,0L};
        for (String batchCode : batchCodes) {
            //置“正在清除”标志位
            detectionBatchDao.isClearing(batchCode);
            //删除服务器上（整个批次）的检测报告
            List<String> idList = detectionBatchDao.findIdByCode(batchCode);
            DetectionBatchRecord batchRecord = detectionBatchRecordDao.findByBatchId(idList.get(0)).get(0);
            String[] split = batchRecord.getPath().split("/");
            try {
                String tmpPath = SERVER_PATH + "tmp/";
                if (!(new File(tmpPath).exists())){
                    Runtime.getRuntime().exec("mkdir " + tmpPath);
                }
                String command = "rsync --delete-before -d " + tmpPath +" "+ SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ split[split.length-4] +"/";
                ShellUtil.execShell(command);
            } catch (IOException e) {
                log.error("命令删除文件异常", e);
            }

            //将信息表记录置为不可用并删除结果
            result[0] += detectionBatchDao.clearByBatchCode(batchCode);
            for (String id : idList) {
                result[1] += detectionBatchRecordDao.deleteRecord(id);
            }
        }
        return new AsyncResult<>(result);
    }

    @Override
    public Long deleteBatch(String[] batchCodes) {
        Long result = 0L;
        for (String batchCode : batchCodes) {
            //删除信息表记录
            result += detectionBatchDao.deleteByBatchCode(batchCode);
        }
        return result;
    }

    @Override
    public void mailBatchImport(Long createId, Long roleId, String[] batchIds) {
        for (String batchId : batchIds) {
            List<DetectionBatchRecord> recordList = detectionBatchRecordDao.findByBatchId(batchId);
            DetectionBatchRecord batchRecord = recordList.get(0);
            String[] split = batchRecord.getPath().split("/");

            //将检测报告复制到临时目录下
            String fileName = split[split.length-4] + "_上传批量检测";
            File srcDir = new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ split[split.length-4]);
            File destDir = new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName + "/检测报告");
            try {
                FileUtils.copyDirectory(srcDir, destDir);
            } catch (IOException e) {
                e.printStackTrace();
            }

            //导出检测结果excel
            File excelFile;
            FileOutputStream out = null;
            SXSSFWorkbook wb = null;
            try {
                excelFile = new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName +"/"+ fileName+ ".xlsx");
                wb = new SXSSFWorkbook();
                SXSSFSheet sheet = wb.createSheet();
                //全局单元格样式
                CellStyle style = wb.createCellStyle();
                style.setAlignment(HorizontalAlignment.CENTER);
                style.setVerticalAlignment(VerticalAlignment.CENTER);
                //表头字体样式
                Font font = wb.createFont();
                font.setFontName("等线");
                font.setFontHeightInPoints((short) 11);
                font.setBold(true);
                //写入表头，赋予样式
                SXSSFRow row = sheet.createRow(0);
                String[] columnName = {"文件1","文件2","相似度","相同字符数","平均值","特征值","检测报告"};
                style.setFont(font);
                for (short i=0; i<columnName.length; i++){
                    Cell c = row.createCell(i);
                    c.setCellValue(columnName[i]);
                    c.setCellStyle(style);
                }
                //内容字体样式（在表头样式的基础上取消加粗）
                font.setBold(false);
                style.setFont(font);
                //写入内容
                for (int i=0; i<recordList.size(); i++){
                    row = sheet.createRow(i+1);
                    DetectionBatchRecord record = recordList.get(i);
                    row.createCell((short) 0).setCellValue(record.getFileNameA());
                    row.createCell((short) 1).setCellValue(record.getFileNameB());
                    row.createCell((short) 2).setCellValue(ExcelUtil.keepTwoDecimalPlaces(record.getSimilarity()*100)+"%");
                    row.createCell((short) 3).setCellValue(record.getCount());
                    row.createCell((short) 4).setCellValue(ExcelUtil.keepTwoDecimalPlaces(record.getAvg()));
                    row.createCell((short) 5).setCellValue(ExcelUtil.keepTwoDecimalPlaces(record.getCluster()));
                    //设置超链接
                    SXSSFCell cell = row.createCell((short) 6);
                    Hyperlink hyperlink = wb.getCreationHelper().createHyperlink(HyperlinkType.FILE);
                    String[] folderNum = record.getPath().split("/");
                    hyperlink.setAddress("检测报告/" + folderNum[folderNum.length-3] +"/"+ folderNum[folderNum.length-2] +"/"+ split[split.length-1]);
                    cell.setHyperlink(hyperlink);
                    cell.setCellValue("点击查看");
                    //赋予内容样式
                    for (short j=0; j<columnName.length; j++){
                        row.getCell(j).setCellStyle(style);
                    }
                }
                //最后设置自适应列宽
                sheet.trackAllColumnsForAutoSizing();
                for (short i=0; i<columnName.length; i++){
                    sheet.autoSizeColumn(i);
                    //调整中文自适应列宽
                    sheet.setColumnWidth(i, sheet.getColumnWidth(i)*17/10);
                }
                //冻结首行
                sheet.createFreezePane(columnName.length, 1);
                //写入文件
                out = new FileOutputStream(excelFile);
                wb.write(out);
                out.flush();
            } catch (IOException e) {
                log.error("export IOException", e);
            } finally {
                try {
                    if (out != null) {
                        out.close();
                    }
                    //删除之前保存的临时文件
                    if (wb != null) {
                        wb.dispose();
                    }
                } catch (IOException e) {
                    log.error("流关闭异常", e);
                }
            }

            //打压缩包
            try {
                ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName + ".zip")));
                File inputFile = new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName +"/");
                ZipUtil.toZip(inputFile, zos, true);
                zos.close();
            } catch (Exception e) {
                log.error("压缩文件异常", e);
            }
        }

        //发送邮件
        String toEmail;
        if (roleId.equals(EnumConstants.authorityEnum.teacher.getValue())){
            toEmail = teacherService.find(createId).getEmail();
        }else {
            toEmail = managerService.find(createId).getEmail();
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);
            helper.setSubject("[Anyview System] 检测报告");
            helper.setText("请及时查收附件");
            helper.setFrom(FROM_EMAIL);
            helper.setTo(toEmail);
            for (String batchId : batchIds) {
                String[] split = detectionBatchRecordDao.findByBatchId(batchId).get(0).getPath().split("/");
                String fileName = split[split.length-4] + "_上传批量检测";
                helper.addAttachment(fileName + ".zip", new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName + ".zip"));
            }
            mailSender.send(mimeMessage);
        } catch (Exception e) {
            log.error("邮件发送异常", e);
        }

        //删除临时文件夹和生成的zip包
        try {
            String tmpPath = SERVER_PATH + "tmp/";
            if (!(new File(tmpPath).exists())){
                Runtime.getRuntime().exec("mkdir " + tmpPath);
            }
            for (String batchId : batchIds) {
                String[] split = detectionBatchRecordDao.findByBatchId(batchId).get(0).getPath().split("/");
                String fileName = split[split.length-4] + "_上传批量检测";
                String command = "rsync --delete-before -d " + tmpPath +" "+ SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName +"/";
                ShellUtil.execShell(command);
                FileUtils.forceDelete(new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName + ".zip"));
            }
        } catch (IOException e){
            log.error("文件删除异常", e);
        }
    }

    @Override
    public void mailBatchOnline(Long createId, Long roleId, String[] batchCodes) {
        for (String batchCode : batchCodes) {
            List<DetectionBatch> batchList = detectionBatchDao.findBatchDetail(batchCode);
            List<String> batchIds = detectionBatchDao.findIdByCode(batchCode);
            String[] split = new String[0];
            for (String batchId : batchIds) {
                List<DetectionBatchRecord> records = detectionBatchRecordDao.findByBatchId(batchId);
                if (!records.isEmpty()){
                    split = records.get(0).getPath().split("/");
                    break;
                }
            }

            //将检测报告复制到临时目录下
            String fileName = split[split.length-4] + "_在线批量检测";
            File srcDir = new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ split[split.length-4]);
            File destDir = new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName + "/检测报告");
            try {
                FileUtils.copyDirectory(srcDir, destDir);
            } catch (IOException e) {
                e.printStackTrace();
            }

            //获取各班级的学生信息map
            TreeSet<DetectionBatch> batchSet = new TreeSet<>(Comparator.comparing(DetectionBatch::getCId));
            batchSet.addAll(batchList);
            List<DetectionBatch> batchCIdList = new ArrayList<>(batchSet);
            Map<Long,Object> classStudentMap = new HashMap<>();
            for (DetectionBatch batch : batchCIdList) {
                Map<Long,String> studentMap = new HashMap<>();
                List<Student> studentList = studentService.findListByClassId(batch.getCId());
                for (Student s : studentList) {
                    studentMap.put(s.getId(), s.getUsername()+"_"+s.getName());
                }
                classStudentMap.put(batch.getCId(), studentMap);
            }

            //导出检测结果excel
            File excelFile = new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName +"/"+ fileName+ ".xlsx");
            FileOutputStream out = null;
            SXSSFWorkbook wb = new SXSSFWorkbook();
            try {
                for (int i=0; i<batchList.size(); i++){
                    //获取当前作业表的所有题目名称map
                    Map<Long,String> pNameMap = new HashMap<>();
                    List<SchemeContentTable> sctList = schemeContentTableService.getContentByvId(batchList.get(i).getVId());
                    for (SchemeContentTable sct : sctList) {
                        pNameMap.put(sct.getPid(), questionService.getById(sct.getPid()).getName());
                    }
                    //设置sheet名称为作业表名
                    SXSSFSheet sheet = wb.createSheet();
                    wb.setSheetName(i, schemeDao.find(batchList.get(i).getVId()).getName());
                    //全局单元格样式
                    CellStyle style = wb.createCellStyle();
                    style.setAlignment(HorizontalAlignment.CENTER);
                    style.setVerticalAlignment(VerticalAlignment.CENTER);
                    //表头字体样式
                    Font font = wb.createFont();
                    font.setFontName("等线");
                    font.setFontHeightInPoints((short) 11);
                    font.setBold(true);
                    //写入表头，赋予样式
                    SXSSFRow row = sheet.createRow(0);
                    String[] columnName = {"学生1","学生2","题目编号","相似度","相同字符数","平均值","特征值","检测报告"};
                    style.setFont(font);
                    for (short j=0; j<columnName.length; j++){
                        Cell c = row.createCell(j);
                        c.setCellValue(columnName[j]);
                        c.setCellStyle(style);
                    }
                    //内容字体样式（在表头样式的基础上取消加粗）
                    font.setBold(false);
                    style.setFont(font);
                    //写入内容
                    List<DetectionBatchRecord> recordList = detectionBatchRecordDao.findByBatchId(batchList.get(i).getId());
                    Map<Long,String> studentMap = (Map<Long,String>) classStudentMap.get(batchList.get(i).getCId());
                    for (int j=0; j<recordList.size(); j++){
                        row = sheet.createRow(j+1);
                        DetectionBatchRecord record = recordList.get(j);
                        row.createCell((short) 0).setCellValue(studentMap.get(record.getSIdA()));
                        row.createCell((short) 1).setCellValue(studentMap.get(record.getSIdB()));
                        row.createCell((short) 2).setCellValue(pNameMap.get(record.getPId()));
                        row.createCell((short) 3).setCellValue(ExcelUtil.keepTwoDecimalPlaces(record.getSimilarity()*100)+"%");
                        row.createCell((short) 4).setCellValue(record.getCount());
                        row.createCell((short) 5).setCellValue(ExcelUtil.keepTwoDecimalPlaces(record.getAvg()));
                        row.createCell((short) 6).setCellValue(ExcelUtil.keepTwoDecimalPlaces(record.getCluster()));
                        //设置超链接
                        SXSSFCell cell = row.createCell((short) 7);
                        Hyperlink hyperlink = wb.getCreationHelper().createHyperlink(HyperlinkType.FILE);
                        String[] folderNum = record.getPath().split("/");
                        hyperlink.setAddress("检测报告/" + folderNum[folderNum.length-3] +"/"+ folderNum[folderNum.length-2] +"/"+ split[split.length-1]);
                        cell.setHyperlink(hyperlink);
                        cell.setCellValue("点击查看");
                        //赋予内容样式
                        for (short k=0; k<columnName.length; k++){
                            row.getCell(k).setCellStyle(style);
                        }
                    }
                    //最后设置自适应列宽
                    sheet.trackAllColumnsForAutoSizing();
                    for (short j=0; j<columnName.length; j++){
                        sheet.autoSizeColumn(j);
                        //调整中文自适应列宽
                        sheet.setColumnWidth(j, sheet.getColumnWidth(j)*17/10);
                    }
                    //冻结首行
                    sheet.createFreezePane(columnName.length, 1);
                }
                //写入文件
                out = new FileOutputStream(excelFile);
                wb.write(out);
                out.flush();
            } catch (IOException e) {
                log.error("export IOException", e);
            } finally {
                try {
                    if (out != null) {
                        out.close();
                    }
                    //删除之前保存的临时文件
                    if (wb != null) {
                        wb.dispose();
                    }
                } catch (IOException e) {
                    log.error("流关闭异常", e);
                }
            }

            //打压缩包
            try {
                ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName + ".zip")));
                File inputFile = new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName +"/");
                ZipUtil.toZip(inputFile, zos, true);
                zos.close();
            } catch (Exception e) {
                log.error("压缩文件异常", e);
            }
        }

        //发送邮件
        String toEmail;
        if (roleId.equals(EnumConstants.authorityEnum.teacher.getValue())){
            toEmail = teacherService.find(createId).getEmail();
        }else {
            toEmail = managerService.find(createId).getEmail();
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);
            helper.setSubject("[Anyview System] 检测报告");
            helper.setText("请及时查收附件");
            helper.setFrom(FROM_EMAIL);
            helper.setTo(toEmail);
            for (String batchCode : batchCodes) {
                List<String> batchIds = detectionBatchDao.findIdByCode(batchCode);
                String[] split = new String[0];
                for (String batchId : batchIds) {
                    List<DetectionBatchRecord> records = detectionBatchRecordDao.findByBatchId(batchId);
                    if (!records.isEmpty()){
                        split = records.get(0).getPath().split("/");
                        break;
                    }
                }
                String fileName = split[split.length-4] + "_在线批量检测";
                helper.addAttachment(fileName + ".zip", new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName + ".zip"));
            }
            mailSender.send(mimeMessage);
        } catch (Exception e) {
            log.error("邮件发送异常", e);
        }

        //删除临时文件夹和生成的zip包
        try {
            String tmpPath = SERVER_PATH + "tmp/";
            if (!(new File(tmpPath).exists())){
                Runtime.getRuntime().exec("mkdir " + tmpPath);
            }
            for (String batchCode : batchCodes) {
                List<String> batchIds = detectionBatchDao.findIdByCode(batchCode);
                String[] split = new String[0];
                for (String batchId : batchIds) {
                    List<DetectionBatchRecord> records = detectionBatchRecordDao.findByBatchId(batchId);
                    if (!records.isEmpty()){
                        split = records.get(0).getPath().split("/");
                        break;
                    }
                }
                String fileName = split[split.length-4] + "_在线批量检测";
                String command = "rsync --delete-before -d " + tmpPath +" "+ SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName +"/";
                ShellUtil.execShell(command);
                FileUtils.forceDelete(new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ fileName + ".zip"));
            }
        } catch (IOException e){
            log.error("文件删除异常", e);
        }
    }
}
