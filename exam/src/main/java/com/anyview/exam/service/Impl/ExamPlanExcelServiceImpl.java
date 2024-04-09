package com.anyview.exam.service.Impl;

import com.anyview.dao.ExerciseDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import com.anyview.exam.dao.ExcelMapper;
import com.anyview.exam.dto.*;
import com.anyview.exam.service.ExcelService;
import com.anyview.exam.util.ExcelUtils;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author: lintao
 * @date: 2024/2/27 19:43
 * @description:
 */
@Service
public class ExamPlanExcelServiceImpl extends BaseServiceImpl<Long, Exercise> implements ExcelService {


    @Resource
    private ExerciseDao exerciseDao;


    @Resource
    private ExcelMapper excelMapper;


    @Override
    public  byte[] getExcelByDoAlready(Integer courseId, Integer tid, String time, HttpServletResponse response) {
        List<ExcelCidAndVidObject> vidObjectList = excelMapper.getCidAndCname(tid, time, courseId);

        HashMap<Integer,Integer> map = new HashMap<>();
        Iterator<ExcelCidAndVidObject> iterator = vidObjectList.iterator();
        while (iterator.hasNext()){
            ExcelCidAndVidObject vidObject = iterator.next();
            List<VidObject> vidList = excelMapper.getVidObject(vidObject.getCid(), time, courseId, tid);
            if (vidList.size()==0) {
                iterator.remove();
                continue;
            }
            for (VidObject object : vidList) {
                map.put(object.getVid(),0);
            }
            vidObject.setVidList(vidList);
            List<Integer> collect = vidObject.getVidList().stream().map(VidObject::getVid).collect(Collectors.toList());
            if (collect!=null && collect.size()!=0 ) {
                List<ExcelStudent> studentList = excelMapper.getStudentListDoNum(vidObject.getCid(), collect);
                int left = 0, right = 0;

                List<ExcelStudent> studentListRes = new ArrayList<>();
                for (int i = 0; i < studentList.size() && right < studentList.size(); i++) {
                    if (this.getStudentDoRes(studentList.get(left), studentList.get(right))) {
                        right++;
                    } else {
                        studentListRes.add(studentList.get(left));
                        left = right;
                    }
                }
                vidObject.setStudentList(studentListRes);
            }
        }

        List<Integer> vidAllList = new ArrayList<>();
        for (Integer vid : map.keySet()) {
            vidAllList.add(vid);
        }

        List<ExcelVidTotalNum> VidTotalNum = excelMapper.getVidTotalNum(vidAllList);
        Collections.sort(VidTotalNum,((o1, o2) ->o1.getVid() -o2.getVid() ));
        for (ExcelVidTotalNum excelVidTotalNum : VidTotalNum) {
            map.put(excelVidTotalNum.getVid(),excelVidTotalNum.getTotalNum());
        }
        return ExcelUtils.ExamExcelByIsDo(vidObjectList, map, response);


    }

    @Override
    public  byte[] getExcelByScore(Integer courseId, Integer tid, String time, HttpServletResponse response) {
        List<ExcelCidAndVidObject> vidObjectList = excelMapper.getCidAndCname(tid, time, courseId);
        HashMap<Integer,Integer> map = new HashMap<>();
        Iterator<ExcelCidAndVidObject> iterator = vidObjectList.iterator();
        while (iterator.hasNext()){
            ExcelCidAndVidObject vidObject = iterator.next();
            List<VidObject> vidList = excelMapper.getVidObject(vidObject.getCid(), time, courseId, tid);
            if (vidList.size()==0) {
                iterator.remove();
                continue;
            }
            for (VidObject object : vidList) {
                map.put(object.getVid(),0);
            }
            vidObject.setVidList(vidList);
            List<Integer> collect = vidObject.getVidList().stream().map(VidObject::getVid).collect(Collectors.toList());
            if (collect!=null && collect.size()!=0 ) {
                List<ExcelStudent> studentList = excelMapper.getStudentListScore(vidObject.getCid(), collect);
                int left = 0, right = 0;


                List<ExcelStudent> studentListRes = new ArrayList<>();
                for (int i = 0; i < studentList.size() && right < studentList.size(); i++) {
                    if (this.getStudentScoreRes(studentList.get(left), studentList.get(right))) {
                        right++;
                    } else {
                        studentListRes.add(studentList.get(left));
                        left = right;
                    }
                }
                vidObject.setStudentList(studentListRes);
            }
        }

        List<Integer> vidAllList = new ArrayList<>();
        for (Integer vid : map.keySet()) {
            vidAllList.add(vid);
        }

        List<ExcelVidTotalNum> VidTotalNum = excelMapper.getVidTotalNum(vidAllList);
        //在这里是 vid 对应的数字

        Collections.sort(VidTotalNum,((o1, o2) ->o1.getVid() -o2.getVid() ));

        for (ExcelVidTotalNum excelVidTotalNum : VidTotalNum) {
            map.put(excelVidTotalNum.getVid(),excelVidTotalNum.getTotalNum());
        }
       return  ExcelUtils.ExamExcelByScore(vidObjectList,map,response);

    }


    private  boolean getStudentDoRes(ExcelStudent student1,ExcelStudent student2){
        if (student1.getStudentId().equals(student2.getStudentId())){
            if (student1.getVidList()==null) student1.setVidList(new ArrayList<>());
            if (student1.getDoNumList()==null) student1.setDoNumList(new ArrayList<>());
            student1.getDoNumList().add(student2.getDoNum());
            student1.getVidList().add(student2.getVid());
            return true;
        }
        return false;
    };

    private  boolean getStudentScoreRes(ExcelStudent student1,ExcelStudent student2){
        if (student1.getStudentId().equals(student2.getStudentId())){
            if (student1.getVidList()==null) student1.setVidList(new ArrayList<>());
            if (student1.getScoreList()==null) student1.setScoreList(new ArrayList<>());
            student1.getScoreList().add(student2.getSumScore());
            student1.getVidList().add(student2.getVid());
            return true;
        }
        return false;
    };


    @Override
    @PostConstruct
    protected void setBaseDao() {

    }
}
