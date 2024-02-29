package com.anyview.scheme.service;

import com.anyview.entity.CourseArrange;
import com.anyview.service.BaseService;
import org.apache.ibatis.annotations.Param;

import javax.servlet.ServletOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface CourseArrangeService extends BaseService<Long, CourseArrange> {

	/**
	 * 查询该班级的课程编排
	 * @param classId 班级id
	 * @return :
	 */
	List<CourseArrange> findByClassId(Long classId);

	/**
	 * 查询该教师的课程编排
	 * @param teacherId 教师id
	 * @return :
	 */
	List<CourseArrange> findByTeacherId(Long teacherId);

	/**
	 * 查询该课程的课程编排
	 * @param courseId 课程id
	 * @return :
	 */
	List<CourseArrange> findByCourseId(Long courseId);

	/**
	 * 通过唯一索引(classId,teacherId,courseId) , 可以拿到唯一的一个课程编排
	 * @param classId 班级id
	 * @param courseId 课程id
	 * @return :
	 */
	CourseArrange findByUniqueKey(
            @Param("classId") Long classId,
            @Param("courseId") Long courseId
    );

	/**
	 * 获取详细的数据
	 * @param id 课程编排id
	 * @return :
	 */
	Map<String, Object> getDataById(Long id);

	/**
	 * 插入业务
	 * @param courseArrangeList 多个课程编排
	 * @param schemeIds 多个作业表id
	 */
	void insert(
            List<CourseArrange> courseArrangeList,
            Set<Long> schemeIds
    );

	/**
	 * 以个人为分组导出该课程编排下所有版本的学生代码
	 * @param outputStream 响应的内容
	 * @param courseArrangeId 课程编排id
	 */
    void getPersonCodeExcelByCourseArrangeId(ServletOutputStream outputStream, Long courseArrangeId) throws IOException;

	/**
	 * 以题目为分组导出该课程编排下所有版本的学生代码
	 * @param outputStream 响应的内容
	 * @param courseArrangeId 课程编排id
	 */
	void getQuestionCodeExcelByCourseArrangeId(ServletOutputStream outputStream, Long courseArrangeId);
}
