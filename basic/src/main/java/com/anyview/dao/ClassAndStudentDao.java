package com.anyview.dao;


import com.anyview.entity.ClassAndStudent;
import com.anyview.entity.ClassEntity;
import com.anyview.entity.Student;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * DAO - 学生与班级关系表dao层
 *
 */
public interface ClassAndStudentDao extends BaseDao<Long, ClassAndStudent> {

	String PARAM_CLASS_ID = "cid";

	String PARAM_STUDENT_ID = "sid";

	//通过学生id获取班级id
	//List<ClassAndStudent> getClassIdByStudentId(@Param("sid") Integer studentId);

	// xql
	// 根据班级id返回学生数目
	int howManyStudents(Long cid);

	/**
	 * 列表
	 * @param classIds 班级id集合
	 * @return
	 */
    List<ClassAndStudent> findListByClassIds(List<Long> classIds);
}
