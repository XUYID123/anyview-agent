package com.anyview.exercise.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.dao.DetectionPairDao;
import com.anyview.dao.DetectionSingleDao;
import com.anyview.dao.DetectionSingleRecordDao;
import com.anyview.entity.*;
import com.anyview.exercise.dto.DetectionResultDto;
import com.anyview.exercise.service.DetectionService;
import com.anyview.exercise.service.ExerciseService;
import com.anyview.exercise.service.QuestionService;
import com.anyview.exercise.service.StudentService;
import com.anyview.utils.similarCalculations.AnyviewC;
import com.anyview.utils.similarCalculations.GSTGeneral;
import com.anyview.utils.similarCalculations.HtmlReport;
import com.anyview.utils.similarCalculations.RowSelected;
import org.apache.commons.io.FileUtils;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.AsyncResult;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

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
    DetectionSingleDao detectionSingleDao;
    @Autowired
    DetectionSingleRecordDao detectionSingleRecordDao;
    @Autowired
    DetectionPairDao detectionPairDao;

    private static String SERVER_PATH = "/var/my_anyview1/detection-file/";
    private static String REQUEST_PATH = "/detection-file/";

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
    public Long[] deleteSingle(String[] singleIds) {
        Long[] result = new Long[]{0L,0L};
        for (String singleId : singleIds) {
            result[0] += detectionSingleDao.delete(singleId);
            result[1] += detectionSingleRecordDao.deleteRecord(singleId);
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
    public Long deletePair(Long[] ids) {
        Long result = 0L;
        for (Long id : ids) {
            result += detectionPairDao.delete(id);
        }
        return result;
    }
}
