package com.anyview.exam.service.Impl;

import com.anyview.exam.dao.StuExamVisualFromStuMapper;
import com.anyview.exam.dto.StuExamVisualFromStuDto;
import com.anyview.exam.service.StuExamVisualFromStuService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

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
    public List<StuExamVisualFromStuDto> getListStuExamVisualFromStu(Integer[] cids, Integer courseID) {
        List<StuExamVisualFromStuDto> stuExamVisualFromStuDtos = stuExamVisualFromStuMapper.selectDataFromExamAndStudent(cids, courseID);
        for (int i = 0; i < stuExamVisualFromStuDtos.size(); i++) {
            StuExamVisualFromStuDto stuExamVisualFromStuDto = stuExamVisualFromStuDtos.get(i);
            stuExamVisualFromStuDto.setNoPassNum(stuExamVisualFromStuDto.getTotalNum() - stuExamVisualFromStuDto.getPassNum());
        }
        return  stuExamVisualFromStuDtos;
    }
}
