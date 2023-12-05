package com.anyview.exam.service.Impl;

import com.anyview.exam.dao.StuExamVisualFromStuMapper;
import com.anyview.exam.dto.StuExamVisual;
import com.anyview.exam.dto.StuExamVisualFromStuDto;
import com.anyview.exam.dto.VisualResult;
import com.anyview.exam.service.StuExamVisualFromStuService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * @author: lintao
 * @date: 2023/12/4 16:11
 * @description:
 */
@Service
public class StuExamVisualFromStuServiceImpl implements StuExamVisualFromStuService {
    @Resource
    private StuExamVisualFromStuMapper stuExamVisualFromStuMapper;


    @Override
    public VisualResult getVisualData(StuExamVisual stuExamVisual) {

        List<StuExamVisualFromStuDto> stuExamVisualFromStuDtos = stuExamVisualFromStuMapper.selectDataFromExamAndStudent(stuExamVisual);

        VisualResult visualResult = new VisualResult();
        Long passPeople = 0L;
        Long noPassPeople = 0L;
        Long passProblem = 0L;
        Long noPassProblem = 0L;


        if (stuExamVisualFromStuDtos.isEmpty()){
            visualResult.setVId(null);
            visualResult.setExamName(null);
            visualResult.setTotalNoPassProblem(null);
            visualResult.setTotalPassPeople(null);
            visualResult.setTotalPassProblem(null);
            visualResult.setTotalNoPassPeople(null);

            return visualResult;
        }

        List<String> classNames = new ArrayList<>();

        for (int i = 0; i < stuExamVisualFromStuDtos.size(); i++) {
            StuExamVisualFromStuDto stuExamVisualFromStuDto = stuExamVisualFromStuDtos.get(i);
            Integer passNum = stuExamVisualFromStuDto.getPassNum();
            Integer totalNum = stuExamVisualFromStuDto.getTotalNum();
            Integer noPassNum = totalNum - passNum;

            passProblem += passNum;
            noPassProblem += noPassNum;

            if (passNum * 100 /totalNum >60){
                passPeople+=1;
            }else noPassPeople+=1;


            if (!classNames.contains(stuExamVisualFromStuDto.getClassName()))classNames.add(stuExamVisualFromStuDto.getClassName());
        }
        visualResult.setListDto(stuExamVisualFromStuDtos);
        StuExamVisualFromStuDto stuExamVisualFromStuDto = stuExamVisualFromStuDtos.get(0);
        visualResult.setExamName(stuExamVisualFromStuDto.getExamName());
        visualResult.setVId(stuExamVisualFromStuDto.getVId());
        visualResult.setTotalNoPassPeople(noPassPeople);
        visualResult.setTotalNoPassProblem(noPassProblem);
        visualResult.setTotalPassPeople(passPeople);
        visualResult.setTotalPassProblem(passProblem);
        visualResult.setClassNames(classNames);
        return  visualResult;

    }
}
