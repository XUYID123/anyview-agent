package com.anyview.user.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Student;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface StudentService extends BaseService<Long, Student> {

	/**
	 * 保存excel解析出来的学生List
	 * @param studentList
	 * @return 插入成功的学生数量
	 */
	Integer saveExcelStudentList(List<Student> studentList);

	/**
	 * 根据班级id找学生List
	 * @param classId
	 * @return
	 */
	List<Student> findByClassId(Long classId);

	/**
	 * 根据做题id寻找学生信息
	 * @param exerciseId 做题id
	 * @return
	 */
	Student findByExerciseId(Long exerciseId);
	/**
	 * 根据做题id寻找学生信息
	 * @param exerciseId 做题id
	 * @return
	 */
	Student findByLabExerciseId(Long exerciseId);

	/**
	 * 批量初始化密码
	 * @param ids
	 * @return
	 * @throws Exception
	 */
	ResultDto<?> resetPassword(Long[] ids) throws Exception;

	/**
	 * 插入业务
	 * @param student
	 * @param classIds
	 */
	ResultDto<?> insert(
			Student student,
			List<Long> classIds
	);

	/**
	 * 更新业务
	 * @param student
	 * @param classIds
	 */
	void update(
			Student student,
			List<Long> classIds
	);

	Object getDataById(Long id);

	/**
	 * 更新学生的在线时长
     * @param onlineTime
     * @param token
     */
	void updateOnlineTime(int onlineTime, String token);
}
