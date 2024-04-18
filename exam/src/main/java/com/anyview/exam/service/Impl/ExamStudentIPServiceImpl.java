package com.anyview.exam.service.Impl;

import com.anyview.exam.dao.ExamStudentIPMapper;
import com.anyview.exam.dto.ExamStudentIP;
import com.anyview.exam.service.ExamStudentIPService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author: lintao
 * @date: 2024/4/18 19:19
 * @description:
 */
@Service
public class ExamStudentIPServiceImpl implements ExamStudentIPService {

    @Resource
    private ExamStudentIPMapper examStudentIPMapper;

    @Override
    public int insert(ExamStudentIP examStudentIP){
        return examStudentIPMapper.insert(examStudentIP);
    }


    @Override
    public boolean exists(ExamStudentIP examStudentIP){
        QueryWrapper<ExamStudentIP> wrapper = new QueryWrapper<>();
        wrapper.eq("epId",examStudentIP.getExamId()).eq("userId",examStudentIP.getStudentId());
        return examStudentIPMapper.exists(wrapper);
    }
    @Override
    public int update(ExamStudentIP examStudentIP){
        QueryWrapper<ExamStudentIP> wrapper = new QueryWrapper<>();
        wrapper.eq("epId",examStudentIP.getExamId()).eq("userId",examStudentIP.getStudentId());
        return examStudentIPMapper.update(examStudentIP,wrapper);
    }

    @Override
    public List<ExamStudentIP> getExamStudentIPByEpId(Long epId) {
        QueryWrapper<ExamStudentIP> wrapper = new QueryWrapper<>();
        wrapper.eq("epId",epId);
        return examStudentIPMapper.selectList(wrapper);
    }


}
