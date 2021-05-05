package com.anyview.exercise.service;

import com.anyview.dto.UserInfo;
import com.anyview.entity.CourseArrange;
import com.anyview.service.BaseService;

import java.util.List;
import java.util.Map;

public interface CourseArrangeService extends BaseService<Long, CourseArrange> {

    /**
     * 根据教师id获取课程编排的学期列表
     * @param userInfo 用户
     * @param unId 学校id
     * @return 学期列表
     */
    List<String> termList(UserInfo userInfo,Long unId);

    /**
     * 根据学期和学校id获取课程编排
     * @param param
     * @return
     */
    List<CourseArrange> findListBySchoolIdAndTerm(Map<String,Object> param);
}
