package com.anyview.exercise.service.impl;

import com.anyview.constants.EnumConstants;
import com.anyview.dao.CourseArrangeDao;
import com.anyview.dto.UserInfo;
import com.anyview.entity.CourseArrange;
import com.anyview.exercise.service.CourseArrangeService;
import com.anyview.exercise.utils.ExerciseHelper;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class CourseArrangeServiceImpl extends BaseServiceImpl<Long, CourseArrange> implements CourseArrangeService {

    @Autowired
    private CourseArrangeDao courseArrangeDao;

    @Override
    protected void setBaseDao() {
        this.baseDao = courseArrangeDao;
    }

    @Override
    public List<String> termList(UserInfo userInfo, Long unId) {
        String currentTerm = ExerciseHelper.getCurrentTerm();
        Long roleId = userInfo.getRoleId();
        HashMap<String, Object> map = new HashMap<>();
        if (EnumConstants.authorityEnum.superManager.getValue().equals(roleId)) {
            map.put("UnID",unId);
        } else if (EnumConstants.authorityEnum.schoolManager.getValue().equals(roleId)) {
            map.put("UnId",userInfo.getSchoolId());
        } else if (EnumConstants.authorityEnum.teacher.getValue().equals(roleId)) {
            map.put("TID",userInfo.getId());
        }
        return courseArrangeDao.termList(map)
                               .stream()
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


}
