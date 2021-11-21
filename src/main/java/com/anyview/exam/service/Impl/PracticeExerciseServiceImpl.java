package com.anyview.exam.service.Impl;

import com.anyview.dao.PracticeExerciseDao;
import com.anyview.dto.AnyviewPageable;
import com.anyview.entity.Practice;
import com.anyview.exam.service.PracticeExerciseService;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;

/**
 * 练习-service
 * 主要用来写学生端的操作
 * @author Makonike
 * @date 2021-11-21 11:19
 **/
@Service
public class PracticeExerciseServiceImpl extends BaseServiceImpl<Long, Practice> implements PracticeExerciseService {

    @Autowired
    private PracticeExerciseDao practiceExerciseDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = practiceExerciseDao;
    }

    /**
     * 学生查找自己的所有练习，可筛选课程和各种字段排序
     * ==========关于参数
     * studentId 学生id 必选
     * courseArrangeId 课程编排id 可选
     * @param pageable 分页数据
     * ==========以下为可排序字段
     * name 练习名
     * questionNumber 所含问题
     * submitNumber 提交人数
     * beginTime 开始时间
     * finishTime 截至时间
     * status 状态 0-进行中 1-未进行 2-已结束
     * @return 学生自己的所有练习
     */
    @Override
    public PageInfo<Practice> findByPage(AnyviewPageable pageable) {
        return super.findByPage(pageable);
    }



}
