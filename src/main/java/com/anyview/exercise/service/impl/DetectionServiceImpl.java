package com.anyview.exercise.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.anyview.entity.DetectionResult;
import com.anyview.entity.Exercise;
import com.anyview.entity.FileGrammar;
import com.anyview.entity.Student;
import com.anyview.exercise.dto.DetectionResultDto;
import com.anyview.exercise.service.DetectionService;
import com.anyview.exercise.service.ExerciseService;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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

    private static String SERVER_PATH = "/var/my_anyview1/detection-file/";
    private static String REQUEST_PATH = "/detection-file/";

    @Override
    @Async
    public Future<List<DetectionResultDto>> singleDetection(Long vId, Long pId, Long sId, String subPath) throws DocumentException {
        FileGrammar fg1, fg2;
        List<DetectionResultDto> drDtoList = new ArrayList<>();
        List<Exercise> exList = exerciseService.getExListByPId(pId);
        String answer1 = DocumentHelper.parseText(exerciseService.getExercise(pId, vId, sId).getContent()).getRootElement().getText();
        Student stu1 = studentService.simpleFind(sId);
        String file1name = stu1.getUsername()+"_"+stu1.getName();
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
            }
        }
        return new AsyncResult<>(drDtoList);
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
    public DetectionResultDto pairDetectionImport(Map<String, String> map, String subPath) {
        DetectionResult dr;
        String file1name = map.get("name1");
        String file2name = map.get("name2");
        String answer1 = map.get("content1");
        String answer2 = map.get("content2");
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
        return drDto;
    }

    @Override
    public DetectionResultDto pairDetectionOnline(Long vId, Long pId, Long sId1, Long sId2, String subPath) throws DocumentException {
        DetectionResult dr;
        Student stu1 = studentService.simpleFind(sId1);
        Student stu2 = studentService.simpleFind(sId2);
        String file1name = stu1.getUsername()+"_"+stu1.getName();
        String file2name = stu2.getUsername()+"_"+stu2.getName();
        String answer1 = DocumentHelper.parseText(exerciseService.getExercise(pId, vId, sId1).getContent()).getRootElement().getText();
        String answer2 = DocumentHelper.parseText(exerciseService.getExercise(pId, vId, sId2).getContent()).getRootElement().getText();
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
        return drDto;
    }
}
