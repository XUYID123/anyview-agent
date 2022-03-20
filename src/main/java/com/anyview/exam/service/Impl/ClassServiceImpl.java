package com.anyview.exam.service.Impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.ClassDao;
import com.anyview.dto.ClassSelectDto;
import com.anyview.dto.UserInfo;
import com.anyview.entity.ClassEntity;
import com.anyview.exam.service.ClassService;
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
public class ClassServiceImpl extends BaseServiceImpl<Long, ClassEntity> implements ClassService {

    @Autowired
    private ClassDao classDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = classDao;
    }

    @Override
    public List<ClassEntity> findTeachClassByTeacherId(Long teacherId) {
        return classDao.findTeachClassByTeacherIdAndTerm(teacherId, AnyviewSystemUtil.getThisTerm());
    }

    @Override
    public List<ClassEntity> findClassByManagerId(Long managerId) {
        return classDao.findClassByManagerId(managerId, AnyviewSystemUtil.getThisTerm());
    }

    @Override
    public List<ClassEntity> findByExamPlanId(Long epId) {
        return classDao.findByExamPlanId(epId);
    }

    @Override
    public List<ClassEntity> findByStudentId(Long studentId) {
        return classDao.findByStudentId(studentId);
    }

    /**
     * 根据课程id和教师id查询可选班级
     * @param courseId 课程id
     * @return 可选班级
     */
    @Override
    public List<ClassSelectDto> getSelect(Long courseId, String term) {
        if(term == null || "".equals(term)){
            term = AnyviewSystemUtil.getThisTerm();
        }
        UserInfo user = ExamApplicationHelper.getCurrentUserInfo();
        if (EnumConstants.authorityEnum.schoolManager.getValue().equals(user.getRoleId())) {
            return classDao.findBySchoolIdAndCourseId(user.getSchoolId().intValue(), courseId, term);
        }
        return classDao.findByTeacherIdAndCourseId(user.getId(), courseId, term);
    }

    @Override
    public List<ClassSelectDto> getByPracticeId(Long practiceId) {
        return classDao.findByPracticeId(practiceId);
    }

}
