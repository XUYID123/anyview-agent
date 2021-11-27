package com.anyview.exam.service.Impl;

import com.anyview.dao.TeacherDao;
import com.anyview.entity.Teacher;
import com.anyview.exam.service.TeacherService;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * @author CZM
 * @create 2021/1/23
 */
@Service
public class TeacherServiceImpl extends BaseServiceImpl<Long, Teacher> implements TeacherService {

    @Autowired
    private TeacherDao teacherDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = teacherDao;
    }

    /**
     * 根据班级id查询当前学期教师id
     * @param classId 班级id
     * @return 教师id集合
     */
    @Override
    public List<Long> findByClassId(Long classId) {
        return teacherDao.findByClassId(classId, AnyviewSystemUtil.getThisTerm());
    }
}
