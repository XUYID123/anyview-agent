package com.anyview.exam.service.Impl;

import com.anyview.dto.ExamIP;
import com.anyview.exam.dao.ExamIPMapper;
import com.anyview.exam.service.ExamIPService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author: lintao
 * @date: 2024/9/21 12:06
 * @description:
 */
@Service
public class ExamIPServiceImpl implements ExamIPService {

    @Resource
    private ExamIPMapper examIPMapper;


    @Override
    @Transactional
    public Boolean saveOrUpdate(ExamIP examIP) {
        QueryWrapper<ExamIP> wrapper = new QueryWrapper<>();
        wrapper.eq("exam_id",examIP.getExamId());
        wrapper.eq("sid",examIP.getSid());


        if (examIPMapper.selectOne(wrapper)!=null) {
           return  1 == examIPMapper.update(examIP, wrapper);
        }else{
            return 1 == examIPMapper.insert(examIP);
        }
    }

    @Override
    public List<ExamIP> selectAll() {
        return examIPMapper.selectList(null);
    }

    @Override
    public List<ExamIP> selectInSids(List<Long> sidList) {
        QueryWrapper  wrapper = new QueryWrapper();
        wrapper.in("sid",sidList);
        return  examIPMapper.selectList(wrapper);
    }
}
