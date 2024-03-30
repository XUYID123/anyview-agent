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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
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
    public void getExcelByDoAlready(Integer courseId, Integer tid, String time, HttpServletResponse response) {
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
                List<ExcelStudent> studentList = excelMapper.getStudentList(vidObject.getCid(), collect);
                int left = 0, right = 0;

                List<ExcelStudent> studentListRes = new ArrayList<>();
                for (int i = 0; i < studentList.size() && right < studentList.size(); i++) {
                    if (this.getStudentRes(studentList.get(left), studentList.get(right))) {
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
        for (ExcelVidTotalNum vidTotalNum : VidTotalNum) {
            map.put(vidTotalNum.getVid(),vidTotalNum.getTotalNum());
        }


        ExcelUtils.test(vidObjectList,map,response);

        //return vidObjectList;
    }

    @Override
    public List<ExcelData> getExcelByScore(List<Integer> vidList, Integer Tid) {
        List<ExcelData> schemeDataExcel = excelMapper.getSchemeDataExcelByScore(vidList,Tid);
        return schemeDataExcel;
    }

    @Override
    public List<Integer> getVidListByCourseId(Integer courseId,String time ,Integer teacherId) {
        return excelMapper.getVidListByCourseId(courseId,time,teacherId);
    }

    private  boolean getStudentRes(ExcelStudent student1,ExcelStudent student2){
        if (student1.getStudentId().equals(student2.getStudentId())){
            if (student1.getVidList()==null) student1.setVidList(new ArrayList<>());
            if (student1.getDoNumList()==null) student1.setDoNumList(new ArrayList<>());
            student1.getDoNumList().add(student2.getDoNum());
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
