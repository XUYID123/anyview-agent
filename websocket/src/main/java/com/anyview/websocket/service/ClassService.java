package com.anyview.websocket.service;

import com.anyview.dto.ClassSelectDto;
import com.anyview.entity.ClassEntity;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/9
 */
public interface ClassService extends BaseService<Long, ClassEntity> {


    /**
     * 获取练习关联的班级
     * @param practiceId 练习id
     * @return 班级id+name集合
     */
    List<ClassSelectDto> getByPracticeId(Long practiceId);
}
