package com.anyview.exam.service.Impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.CourseDao;
import com.anyview.dto.CourseSelectDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.Course;
import com.anyview.exam.service.CourseService;
import com.anyview.exam.util.ExamApplicationHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/9
 */
@Service
public class CourseServiceImpl extends BaseServiceImpl<Long, Course> implements CourseService {

    @Autowired
    private CourseDao courseDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = courseDao;
    }

    @Override
    public List<Course> findByClassId(Long classId) {
        return courseDao.findByClassId(classId);
    }

    @Override
    public List<CourseSelectDto> getSelect(String term) {
        if (term == null || "".equals(term)){
            term = AnyviewSystemUtil.getThisTerm();
        }
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        if(EnumConstants.authorityEnum.schoolManager.getValue().equals(user.getRoleId())){
            return courseDao.findAllCourseIdName(user.getSchoolId().intValue(), term);
        }
        return courseDao.findCourseIdNameByTeacherId(user.getId(), term);
    }

    /**
     * 获取某个同学含有的练习的课程
     * @param term 学期
     * @return 课程id集合
     */
    @Override
    public List<Long> getWithHasPractice(String term) {
        if (term == null || "".equals(term)){
            term = AnyviewSystemUtil.getThisTerm();
        }
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        return courseDao.findCourseWithHasPractice(user.getId(), term);
    }

}
