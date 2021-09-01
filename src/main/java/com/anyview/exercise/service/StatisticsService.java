package com.anyview.exercise.service;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.entity.Course;
import com.anyview.entity.Exercise;
import com.anyview.entity.Scheme;
import com.anyview.entity.Teacher;
import com.anyview.exercise.dto.dataStatistics.CollegeStatisticsDto;
import com.anyview.exercise.dto.dataStatistics.SchemeAndCourseArrangeStatisticsDto;
import com.anyview.exercise.dto.dataStatistics.SchoolStatisticsDto;
import com.anyview.service.BaseService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 数据统计的服务层接口
 * @author xql
 * @date 2021.5.23
 */
public interface StatisticsService extends BaseService<Long, Exercise> {

    /**
     * 全部学校的数据统计，初始化操作
     * @param seed 用于查询进度的种子（未实现）
     */
    void statisticsAllSchools(String seed);

    /**
     * 一个学校的数据统计，初始化操作
     * @param schoolId 指定学校
     * @param seed 用于查询进度的种子（未实现）
     */
    void statisticsOneSchool(Long schoolId, String seed);

    /**
     * (1) schoolId不为空时: 对应学校的最新统计时间
     * (2) schoolId为空时: 所有学校的最新统计时间的最小值
     * @param schoolId 指定学校id
     * @return 学校的最新统计的时间. 单位: 秒(s)
     */
    String resetDate(Long schoolId);

    /**
     * 学校数据统计列表
     * 对全部学校的数据进行统计
     * 过程：遍历每个学期，将每个学期的学校统计进行整合，最后排序分页
     * @param startTerm 开始学期, 为null则全部学期
     * @param endTerm 结束学期, 为null则全部学期
     * @param schoolName 模糊查询：学校名。为null时则查询全部
     *                   用于筛选出包含关键字的学校
     * @param sortPropertyName 排序的依据名
     * @param sortRule 排序规则
     *                 ASC 或者 DESC
     *                 默认ASC升序
     * @param pageNumber 分页的页码
     * @param pageSize 分页的每页大小
     * @return 排序分页后的学校数据统计列表
     */
    AnyviewPageInfo<SchoolStatisticsDto> listOfSchoolStatistics(String startTerm,
                                                                String endTerm,
                                                                String schoolName,
                                                                String sortPropertyName,
                                                                String sortRule,
                                                                Integer pageNumber,
                                                                Integer pageSize);

    /**
     * 学院数据列表
     * 在指定学校、指定学期区间下。对全部学院进行数据统计
     * @param schoolId 指定学校id
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @param collegeName 模糊查询：学院名。为null时则查询全部
     * @param sortPropertyName 排序的依据字段名
     * @param sortRule 排序的规则：asc或desc
     * @param pageNumber 分页的页码
     * @param pageSize 分页的每页大小
     * @return 排序分页后的学院数据统计列表
     */
    AnyviewPageInfo<CollegeStatisticsDto> listOfCollegeStatistics(Long schoolId,
                                                                  String startTerm,
                                                                  String endTerm,
                                                                  String collegeName,
                                                                  String sortPropertyName,
                                                                  String sortRule,
                                                                  Integer pageNumber,
                                                                  Integer pageSize);

    /**
     * 教师列表
     * @param collegeId 指定学院id
     * @param startTerm 开始学期. null则当前学期
     * @param endTerm 结束学期. null则当前学期
     * @return 教师列表
     */
    AnyviewPageInfo<Teacher> listOfTeachers(Long collegeId, String startTerm, String endTerm);

    /**
     * 课程列表
     * @param collegeId 指定学院id
     * @param startTerm 开始学期. null则当前学期
     * @param endTerm 结束学期. null则当前学期
     * @return 课程列表
     */
    AnyviewPageInfo<Course> listOfCourses(Long collegeId, String startTerm, String endTerm);

    /**
     * 作业表列表
     * @param collegeId 指定学院id
     * @param startTerm 开始学期. null则当前学期
     * @param endTerm 结束学期. null则当前学期
     * @return 作业表列表
     */
    AnyviewPageInfo<Scheme> listOfSchemes(Long collegeId, String startTerm, String endTerm);

    /**
     * 指定教师下, 作业表和课程安排的数据统计列表
     * @param teacherId 指定教师id
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @param search 模糊查询: 班级名, 课程名, 作业表名
     * @param sortPropertyName 排序的依据字段名
     * @param sortRule 排序的规则: ASC 或 DESC
     * @param pageNumber 分页的页码
     * @param pageSize 分页的每页大小
     * @return 排序分页后的作业表和课程安排的数据统计列表
     */
    AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsByTeacherId(Long teacherId,
                                                                                                        String startTerm,
                                                                                                        String endTerm,
                                                                                                        String search,
                                                                                                        String sortPropertyName,
                                                                                                        String sortRule,
                                                                                                        Integer pageNumber,
                                                                                                        Integer pageSize);

    /**
     * 指定课程下, 作业表和课程安排的数据统计列表
     * @param courseId 指定课程id
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @param search 模糊查询: 班级名, 作业表名
     * @param sortPropertyName 排序的依据字段名
     * @param sortRule 排序的规则: ASC 或 DESC
     * @param pageNumber 分页的页码
     * @param pageSize 分页的每页大小
     * @return 排序分页后的作业表和课程安排的数据统计列表
     */
    AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsByCourseId(Long courseId,
                                                                                                       String startTerm,
                                                                                                       String endTerm,
                                                                                                       String search,
                                                                                                       String sortPropertyName,
                                                                                                       String sortRule,
                                                                                                       Integer pageNumber,
                                                                                                       Integer pageSize);

    /**
     * 指定作业表下, 作业表和课程安排的数据统计列表
     * @param schemeId 指定作业表id
     * @param startTerm 开始学期
     * @param endTerm 结束学期
     * @param search 模糊查询: 班级名, 课程名
     * @param sortPropertyName 排序的依据字段名
     * @param sortRule 排序的规则: ASC 或 DESC
     * @param pageNumber 分页的页码
     * @param pageSize 分页的每页大小
     * @return 排序分页后的作业表和课程安排的数据统计列表
     */
    AnyviewPageInfo<SchemeAndCourseArrangeStatisticsDto> listOfSchemeCourseArrangeStatisticsBySchemeId(Long schemeId,
                                                                                                       String startTerm,
                                                                                                       String endTerm,
                                                                                                       String search,
                                                                                                       String sortPropertyName,
                                                                                                       String sortRule,
                                                                                                       Integer pageNumber,
                                                                                                       Integer pageSize);

    /**
     * 全部学校的学期
     * @return 全部学校的学期列表
     */
    List<String> termsListOfAllSchool();

    /**
     * 指定学校的学期
     * @param schoolId 指定学校
     * @return 学期列表
     */
    List<String> termsListOfSchool(Long schoolId);

    /**
     * 指定学院的学期
     * @param collegeId 指定学院
     * @return 学期列表
     */
    List<String> termsListOfCollege(Long collegeId);

    /**
     * 指定课程的学期
     * @param courseId 指定课程
     * @return 学期列表
     */
    List<String> termsListOfCourse(Long courseId);

    /**
     * 指定教师的学期
     * @param teacherId 指定教师
     * @return 学期列表
     */
    List<String> termsListOfTeacher(Long teacherId);

    /**
     * 指定作业表的学期
     * @param schemeId 指定作业表
     * @return 学期列表
     */
    List<String> termsListOfScheme(Long schemeId);
}
