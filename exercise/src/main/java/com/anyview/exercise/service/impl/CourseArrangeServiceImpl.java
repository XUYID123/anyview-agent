package com.anyview.exercise.service.impl;

import com.anyview.dao.CourseArrangeDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.CourseArrange;
import com.anyview.exercise.service.CollegeService;
import com.anyview.exercise.service.CourseArrangeService;
import com.anyview.exercise.util.ExerciseHelper;
import com.anyview.service.impl.BaseServiceImpl;
import com.anyview.utils.AnyviewSystemUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CourseArrangeServiceImpl extends BaseServiceImpl<Long, CourseArrange> implements CourseArrangeService {

    @Autowired
    private CourseArrangeDao courseArrangeDao;

    @Override
    @PostConstruct
    protected void setBaseDao() {
        this.baseDao = courseArrangeDao;
    }

    @Autowired
    private CollegeService collegeService;

    @Override
    public List<String> termList(UserInfo userInfo, Long unId) {
        String currentTerm = ExerciseHelper.getCurrentTerm();
        List<String> termList;
        if (userInfo.isSuperManager()) {
            termList = courseArrangeDao.termList(null, unId, null);
            termList.add(AnyviewSystemUtil.getThisTerm());
        } else if (userInfo.isSchoolManager()) {
            termList = courseArrangeDao.termList(null, userInfo.getSchoolId(), null);
            termList.add(AnyviewSystemUtil.getThisTerm());
        } else if (userInfo.isTeacher()) {
            termList = courseArrangeDao.termList(userInfo.getId(), null, null);
            // 补充获取当前学期
            termList.add(AnyviewSystemUtil.getThisTerm());
        } else {
            // 学生只可选当前学期
            LinkedList<String> res = new LinkedList<>();
            res.add(AnyviewSystemUtil.getThisTerm());
            return res;
        }
        return termList.stream()
                // 筛选不大于当前学期的
                .filter(term -> currentTerm.compareTo(term) >= 0)
                // 降序
                .sorted(Comparator.reverseOrder())
                .collect(Collectors.toList());
    }

    @Override
    public List<CourseArrange> findListBySchoolIdAndTerm(Map<String, Object> param) {
        return courseArrangeDao.findListBySchoolIdAndTerm(param);
    }

    @Override
    public List<CourseArrange> findList(Long teacherId, String search, String startTerm, String endTerm) {
        return courseArrangeDao.findList(teacherId,search,startTerm,endTerm);
    }

    @Override
    public List<CourseArrange> findListByCollegeId(Long collegeId, String courseName, String startTerm, String endTerm) {
        return courseArrangeDao.findListByCollegeId(collegeId,courseName,startTerm,endTerm);
    }

    @Override
    public List<String> termList(Long schoolId) {
        HashMap<String, Object> map = new HashMap<>();
        map.put("schoolId",schoolId);
        List<CourseArrange> courseArranges = courseArrangeDao.findByParams(map);
        return courseArranges.stream().map(CourseArrange::getTerm).sorted().collect(Collectors.toList());
    }

    @Override
    public List<CourseArrange> findHasHomeworksByTea(Long teaId, String term) {
        Map<String, Object> param = new HashMap<>(3);
        param.put(CourseArrangeDao.PARAM_TEACHER_ID, teaId);
        param.put(CourseArrangeDao.PARAM_TERM, term);
        return courseArrangeDao.findByParams(param);
    }

    @Override
    public Long findCidByStuCourseArrange(String term, Long courseId, Long schemeId, Long studentId) {
        return courseArrangeDao.findCidByStuCourseArrange(term, courseId, schemeId, studentId);
    }


}
