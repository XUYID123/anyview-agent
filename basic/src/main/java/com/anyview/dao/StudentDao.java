package com.anyview.dao;

import com.anyview.dto.StudentExercise;
import com.anyview.entity.Student;
import org.apache.ibatis.annotations.Param;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

/**
 * DAO - 学生表dao层
 */
public interface StudentDao extends BaseDao<Long, Student>{

	/**
	 * 根据班级id查询学生部分信息
	 * 用于测验功能状态显示
	 * @param cId 班级id
	 * @return 部分学生信息
	 */
	List<StudentExercise> findStudentExercisesByClassId(Long cId);

	/**
	 * 根据班级id找学生List
	 *
	 * @param classId
	 *
	 * @return
	 */
	List<Student> findByClassId(Long classId);


	/**
	 * 通过学生id查出班级id
	 * @param sId
	 * @return
	 */
	List<Long> findClassBySid(Long sId);

	void updateStudentLoginState(Long sid);

	Student getStudentById(Long id);

	Student findByExerciseId(Long eId);

	Student findByLabExerciseId(Long eId);

	void setLogin(Long sid);

	/**
	 * 更新学生在线时长
	 * @param onlineTime 在线时长
	 * @param studentId 学生id
	 */
	void updateOnlineTimeByStudentId(@Param("onlineTime") Integer onlineTime,
                                     @Param("studentId") Long studentId);

	/**
	 * 学生做题时长累加
	 * @param classId 指定班级id
	 * @return
	 */
	Integer sumOnlineTimeByClassId(@Param("classId") Long classId);

	/**
	 * 查询指定学校下所有学生的数量
	 * @param schoolId 指定学校
	 * @return 学生数量
	 */
    int getCountBySchoolId(@Param("schoolId") Long schoolId);

	/**
	 * 获取指定学院下的全部被有课程安排的班级的学生数目
	 * @param collegeId 指定学院id
	 * @return 学生的数目
	 */
	int getCountByCollegeId(@Param("collegeId") Long collegeId);


	/**
	 * 根据班级id查出该班下所有学生的id，返回id集合
	 * @param classId 班级id
	 * @return 该班下所有学生的id集合
	 */
	List<Long> selectAllStudentIdByClassId(@Param("classId") Long classId);

	String getIpAddressById(@Param("id") Long id);

    String getStuNoByStudentId(Long studentId);

	Long findByUsername(String username);

	Student findStudentByUsername(String username);
}
