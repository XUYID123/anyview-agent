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
    List<String> termList(UserInfo userInfo, Long unId);

    /**
     * 根据学期和学校id获取课程编排
     * @param param
     * @return
     */
    List<CourseArrange> findListBySchoolIdAndTerm(Map<String, Object> param);

    /**
     * 课程安排列表
     * @param teacherId 教师id
     * @param search 模糊查询，课程名，班级名
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @return
     */
    List<CourseArrange> findList(Long teacherId, String search, String startTerm, String endTerm);

    /**
     * 课程安排列表
     * @param collegeId 学院id
     * @param courseName 模糊查询：课程名
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @return
     */
    List<CourseArrange> findListByCollegeId(Long collegeId, String courseName, String startTerm, String endTerm);

    /**
     * 学期列表
     * @param schoolId 学校id
     * @return
     */
    List<String> termList(Long schoolId);

    /**
     * 教师
     * 获取相关课程有作业表编排
     * @param teaId
     * @param term 学期：null：全部学期
     * @return
     */
    List<CourseArrange> findHasHomeworksByTea(Long teaId, String term);

    /**
     * 学生获取作业表相关班级
     * @param term 学期
     * @param courseId 课程
     * @param schemeId 作业表
     * @param studentId 学生
     * @return 班级id
     */
    Long findCidByStuCourseArrange(String term, Long courseId, Long schemeId, Long studentId);
}
