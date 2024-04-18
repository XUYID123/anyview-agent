package com.anyview.exam.service.Impl;

import com.anyview.exam.dao.ExamStudentIPMapper;

import com.anyview.exam.dto.ExamStudentIp;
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
    public int insert(ExamStudentIp examStudentIP){
        return examStudentIPMapper.insert(examStudentIP);
    }


    @Override
    public boolean exists(ExamStudentIp examStudentIP){
        QueryWrapper<ExamStudentIp> wrapper = new QueryWrapper<>();
        wrapper.eq("epId",examStudentIP.getExamId()).eq("userId",examStudentIP.getStudentId());
        return examStudentIPMapper.exists(wrapper);
    }
    @Override
    public int update(ExamStudentIp examStudentIP){
        QueryWrapper<ExamStudentIp> wrapper = new QueryWrapper<>();
        wrapper.eq("epId",examStudentIP.getExamId()).eq("userId",examStudentIP.getStudentId());
        return examStudentIPMapper.update(examStudentIP,wrapper);
    }

    @Override
    public List<ExamStudentIp> getExamStudentIPByEpId(Long epId) {
        QueryWrapper<ExamStudentIp> wrapper = new QueryWrapper<>();
        wrapper.eq("epId",epId);
        return examStudentIPMapper.selectList(wrapper);
    }


}
