package com.anyview.user.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Teacher;
import com.anyview.service.BaseService;

import java.util.List;

/**
 * @author pyc
 * @date 2020/10/26 13:49
 */
public interface TeacherService extends BaseService<Long, Teacher> {

	/**
	 * 批量初始化密码
	 * @param ids
	 * @return 消息
	 */
	ResultDto<?> resetPassword(Long[] ids) throws Exception;

	/**
	 * @param teacher            教师实体(一些基本信息)
	 * @param useDefaultPassword 是否使用初始密码
	 * @return
	 */
	ResultDto<?> insert(
			Teacher teacher,
			boolean useDefaultPassword
	) throws Exception;

	/**
	 * 根据学院id找教师List
	 * @param collegeId
	 * @return
	 */
	List<Teacher> findByCollegeId(Long collegeId);

	/**
	 * 获取当前教师的详细信息
	 * @return
	 */
	ResultDto<?> getCurrentTeacherDetailInfo();

	Object getDataById(Long id);
}
