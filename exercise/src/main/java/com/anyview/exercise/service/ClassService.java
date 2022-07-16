package com.anyview.exercise.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.ClassEntity;
import com.anyview.service.BaseService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public interface ClassService extends BaseService<Long, ClassEntity> {

    // xql: 根据多个班级的id查询
    List<ClassEntity> findListByCids(List<Long> classIds);

    /**
     * 获取班级列表
     * @param param schemeId，schoolId，
     * @return
     */
    ResultDto<?> getClassList(Map<String, Object> param);

    /**
     * 教师
     * 获取指定学期、课程、作业表下的相关班级
     * @param teaId 教师id
     * @param courseId
     * @param term 学期： null：全部学期
     * @param schemeId
     * @return
     */
    List<ClassEntity> findByCourseArrange(Long teaId, String term, Long courseId, Long schemeId);
}
