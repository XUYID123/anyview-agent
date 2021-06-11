package com.anyview.exercise.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.DetectionEnum;
import com.anyview.dao.*;
import com.anyview.entity.*;
import com.anyview.exercise.dto.DetectionBatchDetailDto;
import com.anyview.exercise.dto.DetectionBatchDto;
import com.anyview.exercise.dto.DetectionBatchRecordDto;
import com.anyview.exercise.dto.DetectionResultDto;
import com.anyview.exercise.service.*;
import com.anyview.exercise.utils.BatchDetection;
import com.anyview.exercise.utils.SortUtil;
import com.anyview.utils.similarCalculations.*;
import org.apache.commons.io.FileUtils;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.AsyncResult;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.commons.CommonsMultipartFile;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.Future;

/**
 * @Author hwy
 * @Date 2021/4/19
 */

@Service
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
    CourseArrangeDao courseArrangeDao;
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

    private static String SERVER_PATH = "/var/my_anyview1/detection-file/";
    private static String REQUEST_PATH = "/detection-file/";
    private static Integer SINGLE_LIMIT = 10;
    private static Integer BATCH_LIMIT = 3;

    @Override
    @Async
    public Future<List<DetectionResultDto>> singleDetection(Long vId, Long pId, Long sId, Long createId, Date date) throws DocumentException {
        FileGrammar fg1, fg2;
        DetectionSingleRecord singleRecord;
        double similaritySum=0.0, countSum=0.0, avgSum=0.0, clusterSum=0.0;
        String singleId = UUID.randomUUID().toString().replace("-", "").toLowerCase();
        List<DetectionResultDto> drDtoList = new ArrayList<>();
        String pName = questionService.getById(pId).getName();
        List<Exercise> exList = exerciseService.getExListByPId(pId);
        String answer1 = DocumentHelper.parseText(exerciseService.getExercise(pId, vId, sId).getContent()).getRootElement().getText();
        Student stu1 = studentService.simpleFind(sId);
        String file1name = stu1.getUsername()+"_"+stu1.getName();
        String subPath = "DetectionResult" +"/"+ createId +"/"+ new SimpleDateFormat("yyyyMMddhhmmss").format(date);
        File output=new File(SERVER_PATH + subPath);
        output.mkdirs();

        for (int i=0; i<exList.size(); i++) {
            if (!(exList.get(i).getSid().equals(sId))){
                String answer2 = DocumentHelper.parseText(exList.get(i).getContent()).getRootElement().getText();
                Student stu2 = studentService.simpleFind(exList.get(i).getSid());
                String file2name = stu2.getUsername()+"_"+stu2.getName();
                //调用AnyviewC编译器进行文法编译
                DetectionResult dr;
                AnyviewC anyc = new AnyviewC();
                fg1 = anyc.ac(answer1);
                fg2 = anyc.ac(answer2);
                //文法失败情况下使用GST算法
                if (fg1.isFlag()==false || fg2.isFlag()==false){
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
        //保存本次检测信息
        DetectionSingle single = new DetectionSingle();
        single.setId(singleId);
        single.setCreateId(createId);
        single.setCreateTime(date);
        single.setFileName(file1name);
        single.setPName(pName);
        single.setSimilarity(similaritySum/exList.size());
        single.setCount(countSum/exList.size());
        single.setAvg(avgSum/exList.size());
        single.setCluster(clusterSum/exList.size());
        detectionSingleDao.insert(single);

        //检查历史记录数量是否在额定值内
        List<DetectionSingle> singleList = detectionSingleDao.findByCreateId(createId);
        //若超出额定值，则删除最早一次的检测记录
        if (singleList.size() > SINGLE_LIMIT){
            SortUtil.sortSingleList(singleList, "createTime", "asc", "createTime");
            String[] delete = new String[]{singleList.get(0).getId()};
            clearSingle(delete);
        }

        return new AsyncResult<>(drDtoList);
    }

    @Override
    public List<DetectionSingle> getSingle(Long createId) {
        return detectionSingleDao.findByCreateId(createId);
    }

    @Override
    public List<DetectionSingleRecord> getSingleRecord(String singleId) {
        return detectionSingleRecordDao.findBySingleId(singleId);
    }

    @Override
    public Long[] clearSingle(String[] singleIds) {
        Long[] result = new Long[]{0L,0L};
        for (String singleId : singleIds) {
            //删除服务器上的检测报告
            DetectionSingleRecord singleRecord = detectionSingleRecordDao.findBySingleId(singleId).get(0);
            String[] split = singleRecord.getPath().split("/");
            boolean flag = FileUtil.deleteDir(new File(SERVER_PATH + split[split.length-5] +"/"+ split[split.length-4] +"/"+ split[split.length-3]));
            //将信息表记录置为不可用并删除结果
            if (flag){
                result[0] += detectionSingleDao.clear(singleId);
                result[1] += detectionSingleRecordDao.deleteRecord(singleId);
            }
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
        if (fg1.isFlag()==false || fg2.isFlag()==false){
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

        return drDto;
    }

    @Override
    public DetectionResultDto pairDetectionOnline(Long vId, Long pId, Long sId1, Long sId2, Long createId, Date date) throws DocumentException {
        DetectionResult dr;
        Student stu1 = studentService.simpleFind(sId1);
        Student stu2 = studentService.simpleFind(sId2);
        String file1name = stu1.getUsername()+"_"+stu1.getName();
        String file2name = stu2.getUsername()+"_"+stu2.getName();
        String answer1 = DocumentHelper.parseText(exerciseService.getExercise(pId, vId, sId1).getContent()).getRootElement().getText();
        String answer2 = DocumentHelper.parseText(exerciseService.getExercise(pId, vId, sId2).getContent()).getRootElement().getText();
        String subPath = "DetectionResult" +"/"+ createId +"/"+ new SimpleDateFormat("yyyyMMddhhmmss").format(date);
        File output=new File(SERVER_PATH + subPath);
        output.mkdirs();

        //调用AnyviewC编译器进行文法编译
        AnyviewC anyc = new AnyviewC();
        FileGrammar fg1 = anyc.ac(answer1);
        FileGrammar fg2 = anyc.ac(answer2);
        //文法失败情况下使用GST算法
        if (fg1.isFlag()==false || fg2.isFlag()==false){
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
        pair.setPName(questionService.getById(pId).getName());
        pair.setSimilarity(drDto.getSimilarity());
        pair.setCount(drDto.getCount());
        pair.setAvg(drDto.getAvg());
        pair.setCluster(drDto.getCluster());
        pair.setPath(drDto.getPath());
        detectionPairDao.insert(pair);

        return drDto;
    }

    @Override
    public List<DetectionPair> getPair(Long createId) {
        return detectionPairDao.findByCreateId(createId);
    }

    @Override
    public Long clearPair(Long[] ids) {
        Long result = 0L;
        for (Long id : ids) {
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
    @Async
    public Future<List<BatchDetectionResult>> batchDetectionImport(List<MultipartFile> multipartFiles,Long createId, Date date) throws IOException {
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

        String batchId = UUID.randomUUID().toString().replace("-", "").toLowerCase();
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
        //保存本次检测信息
        DetectionBatch batch = new DetectionBatch();
        batch.setId(batchId);
        batch.setType(DetectionEnum.BatchTypeEnum.batchImport.getValue());
        batch.setCreateId(createId);
        batch.setCreateTime(date);
        detectionBatchDao.insert(batch);

        //检查历史记录数量是否在额定值内
        List<DetectionBatch> batchList = new ArrayList<>();
        batchList.addAll(detectionBatchDao.findBatch(createId,DetectionEnum.BatchTypeEnum.batchOnline.getValue()));
        batchList.addAll(detectionBatchDao.findBatch(createId,DetectionEnum.BatchTypeEnum.batchImport.getValue()));
        //按检测批号去重
        Set<DetectionBatch> batchSet = new TreeSet<>(Comparator.comparing(DetectionBatch::getBatchCode));
        batchSet.addAll(batchList);
        batchList.clear();
        batchList = new ArrayList<>(batchSet);
        //若超出额定值，则删除最早一批次的检测记录
        if (batchList.size() > BATCH_LIMIT){
            SortUtil.sortBatchList(batchList, "createTime", "asc", "createTime");
            if (batchList.get(0).getType().equals(DetectionEnum.BatchTypeEnum.batchOnline.getValue())){
                String[] clear = new String[]{batchList.get(0).getBatchCode()};
                clearBatchOnline(clear);
            }else if (batchList.get(0).getType().equals(DetectionEnum.BatchTypeEnum.batchImport.getValue())){
                String[] clear = new String[]{batchList.get(0).getId()};
                clearBatchImport(clear);
            }
        }
        return new AsyncResult<>(batchDetectionResults);
    }

    @Override
    @Async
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
                //获取每门课程下的所有作业表
                for (CourseArrange ca : caList) {
                    List<Scheme> schemeList = schemeService.getByCourseId(ca.getCourseId());
                    //获取每个作业表下的所有题目
                    for (Scheme scheme : schemeList) {
                        drDtoList = batchCheck(batch, cId, ca.getCourseId(), scheme.getId(), createId, date);
                    }
                }
            }else {
                //作业表缺省时查询所有作业表
                if (vId == null){
                    List<Scheme> schemeList = schemeService.getByCourseId(courseId);
                    //获取每个作业表下的所有题目
                    for (Scheme scheme : schemeList) {
                        drDtoList = batchCheck(batch, cId, courseId, scheme.getId(), createId, date);
                    }
                }else {
                    drDtoList = batchCheck(batch, cId, courseId, vId, createId, date);
                }
            }
        }

        //检查历史记录数量是否在额定值内
        List<DetectionBatch> batchList = new ArrayList<>();
        batchList.addAll(detectionBatchDao.findBatch(createId, DetectionEnum.BatchTypeEnum.batchOnline.getValue()));
        batchList.addAll(detectionBatchDao.findBatch(createId, DetectionEnum.BatchTypeEnum.batchImport.getValue()));
        //按检测批号去重
        Set<DetectionBatch> batchSet = new TreeSet<>(Comparator.comparing(DetectionBatch::getBatchCode));
        batchSet.addAll(batchList);
        batchList.clear();
        batchList = new ArrayList<>(batchSet);
        //若超出额定值，则删除最早一批次的检测记录
        if (batchList.size() > BATCH_LIMIT){
            SortUtil.sortBatchList(batchList, "createTime", "asc", "createTime");
            if (batchList.get(0).getType().equals(DetectionEnum.BatchTypeEnum.batchOnline.getValue())){
                String[] clear = new String[]{batchList.get(0).getBatchCode()};
                clearBatchOnline(clear);
            }else if (batchList.get(0).getType().equals(DetectionEnum.BatchTypeEnum.batchImport.getValue())){
                String[] clear = new String[]{batchList.get(0).getId()};
                clearBatchImport(clear);
            }
        }
        return new AsyncResult<>(drDtoList);
    }

    /**
     * 每份作业表中所有答案两两进行检测 (batchDetectionOnline用)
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
        for (SchemeContentTable sct : sctList) {
            Long pId = sct.getPid();
            List<Exercise> exList = exerciseService.getExListByCVP(cId, vId, pId);

            for (int i=0; i<exList.size()-1; i++) {
                Student stu1 = studentService.simpleFind(exList.get(i).getSid());
                String file1name = stu1.getUsername()+"_"+stu1.getName();
                String answer1 = DocumentHelper.parseText(exerciseService.getExercise(pId, vId, exList.get(i).getSid()).getContent()).getRootElement().getText();
                for (int j=i+1; j<(exList.size()-1-i); j++){
                    Student stu2 = studentService.simpleFind(exList.get(j).getSid());
                    String file2name = stu2.getUsername()+"_"+stu2.getName();
                    String answer2 = DocumentHelper.parseText(exerciseService.getExercise(pId, vId, exList.get(j).getSid()).getContent()).getRootElement().getText();
                    //调用AnyviewC编译器进行文法编译
                    AnyviewC anyc = new AnyviewC();
                    FileGrammar fg1 = anyc.ac(answer1);
                    FileGrammar fg2 = anyc.ac(answer2);
                    //文法失败情况下使用GST算法
                    if (fg1.isFlag()==false || fg2.isFlag()==false){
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
        //保存本次检测信息
        batch.setId(batchId);
        batch.setCId(cId);
        batch.setCourseId(courseId);
        batch.setVId(vId);
        detectionBatchDao.insert(batch);

        return drDtoList;
    }

    @Override
    public List<DetectionBatch> getBatchImport(Long createId) {
        return detectionBatchDao.findBatch(createId, DetectionEnum.BatchTypeEnum.batchImport.getValue());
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
        List<DetectionBatch> batchList = detectionBatchDao.findBatch(createId, DetectionEnum.BatchTypeEnum.batchOnline.getValue());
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
    public Long[] clearBatchImport(String[] batchIds) {
        Long[] result = new Long[]{0L,0L};
        for (String batchId : batchIds) {
            //删除服务器上的检测报告
            DetectionBatchRecord batchRecord = detectionBatchRecordDao.findByBatchId(batchId).get(0);
            String[] split = batchRecord.getPath().split("/");
            boolean flag = FileUtil.deleteDir(new File(SERVER_PATH + split[split.length-6] + "/" + split[split.length-5] + "/" + split[split.length-4]));
            //将信息表记录置为不可用并删除结果
            if (flag){
                result[0] += detectionBatchDao.clearById(batchId);
                result[1] += detectionBatchRecordDao.deleteRecord(batchId);
            }
        }
        return result;
    }

    @Override
    public Long deleteBatchImport(String[] batchIds) {
        Long result = 0L;
        for (String batchId : batchIds) {
            //删除信息表记录
            result += detectionBatchDao.delete(batchId);
        }
        return result;
    }

    @Override
    public Long[] clearBatchOnline(String[] batchCodes) {
        Long[] result = new Long[]{0L,0L};
        for (String batchCode : batchCodes) {
            List<String> idList = detectionBatchDao.findIdByCode(batchCode);
            //删除服务器上（整个批次）的检测报告
            DetectionBatchRecord batchRecord = detectionBatchRecordDao.findByBatchId(idList.get(0)).get(0);
            String[] split = batchRecord.getPath().split("/");
            boolean flag = FileUtil.deleteDir(new File(SERVER_PATH + split[split.length-6] +"/"+ split[split.length-5] +"/"+ split[split.length-4]));
            //将信息表记录置为不可用并删除结果
            if (flag){
                result[0] += detectionBatchDao.clearByBatchCode(batchCode);
                for (String id : idList) {
                    result[1] += detectionBatchRecordDao.deleteRecord(id);
                }
            }
        }
        return result;
    }

    @Override
    public Long deleteBatchOnline(String[] batchCodes) {
        Long result = 0L;
        for (String batchCode : batchCodes) {
            //删除信息表记录
            result += detectionBatchDao.deleteByBatchCode(batchCode);
        }
        return result;
    }

}
