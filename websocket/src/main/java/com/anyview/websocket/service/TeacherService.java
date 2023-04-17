package com.anyview.websocket.service;

import com.anyview.entity.Teacher;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author CZM
 * @create 2021/1/23
 */
public interface TeacherService extends BaseService<Long, Teacher> {

    /**
     * 根据班级id查询当前学期教师id
     * @param classId 班级id
     * @return 教师id集合
     */
    List<Long> findByClassId(Long classId);

    /**
     * 获取本次测验的发起教师id
     * @param vId 作业表id
     * @param classId 班级id
     * @return 教师id
     */
    Long findTeacherIdByvId(Long vId, Long classId);

}
