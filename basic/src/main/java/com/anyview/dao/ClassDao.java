package com.anyview.dao;

import com.anyview.dto.ClassSelectDto;
import com.anyview.entity.ClassEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * DAO - 班级表dao层
 */
public interface ClassDao extends BaseDao<Long, ClassEntity> {

	String PARAM_MAJOR_ID = "majorId";

	String PARAM_COLLEGE_ID = "collegeId";

	String PARAM_SCHOOL_ID = "schoolId";

	String PARAM_YEAR = "year";

	String PARAM_NAME = "name";

	/**
	 * 找到这个教师的所有班级
	 * @param teacherId
	 * @param term 		学期 , 如果为null, 则搜索该教师教过的所有班级
	 * @return
	 */
	List<ClassEntity> findTeachClassByTeacherIdAndTerm(
            @Param("teacherId") Long teacherId,
            @Param("term") String term
    );

	/**
	 * 找到这个学生的所有班级
	 * @param studentId
	 * @return
	 */
	List<ClassEntity> findByStudentId(Long studentId);

	/***
	 * 通过管理员id查询班级
	 * @param managerId
	 * @param term
	 * @return
	 */
	List<ClassEntity> findClassByManagerId(Long managerId, String term);

	/**
	 * 根据测验id查出相关班级
	 * @param epId
	 * @return
	 */
	List<ClassEntity> findByExamPlanId(Long epId);

	/**
	 * 根据练习id查出相关班级
	 * @param eId 练习id
	 * @return
	 */
	ClassEntity findByExerciseId(Long eId);

	/**
	 * 根据练习id查出相关班级
	 * @param eId 练习id
	 * @return
	 */
	ClassEntity findByLabExerciseId(Long eId);

	/**
	 * 根据作业表id从scheme_course_arrange表中查询班级id
	 * @param schemeId
	 * @return
	 */
	List<Long> findBySchemeId(Long schemeId);


	/**
	 * 根据班级id一次查出多个班级
	 * @param ids
	 * @return
	 */
	List<ClassEntity> findListByIds(List<Long> ids);

	/**
	 * 列表
	 * @param classIds 班级id集合
	 * @param className 模糊查询: 班级名
	 * @param enabled 是否有效
	 * @return
	 */
    List<ClassEntity> findListByClassIdsAndClassName(@Param("classIds") List<Long> classIds,
                                                     @Param("className") String className,
                                                     @Param("enabled") boolean enabled);

	/**
	 * 获取指定学院下的全部有被课程安排关联的班级数目
	 * @param collegeId 指定学院id
	 * @return 班级的数目
	 */
    int getCountByCollegeId(@Param("collegeId") Long collegeId);

	/**
	 * 指定教师、作业表、学期下的全部相关班级列表
	 * @param teacherId 教师id
	 * @param schemeId 作业表id
	 * @param term 学期
	 * @param search 模糊查询：班级名
	 * @param allButNotAtMost 为true有效。全部不超过term的学期
	 * @return 班级列表
	 */
    List<ClassEntity> classListOfScheme(@Param("teacherId") Long teacherId,
                                        @Param("schemeId") Long schemeId,
                                        @Param("term") String term,
                                        @Param("search") String search,
                                        @Param("allButNotAtMost") boolean allButNotAtMost);

	/**
	 * 作业表编排相关班级
	 * @param term
	 * @param teacherId
	 * @param courseId
	 * @param schemeId
	 * @return
	 */
    List<ClassEntity> findListByHomeworkArrange(@Param("term") String term, @Param("teacherId") Long teacherId, @Param("courseId") Long courseId, @Param("schemeId") Long schemeId);

    /**
	 * 通过教师id和课程id查找班级列表
	 * @param teacherId 教师id
	 * @param courseId 课程id
	 * @param term 当前学期
	 * @return 班级列表
	 */
	List<ClassSelectDto> findByTeacherIdAndCourseId(@Param("teacherId") Long teacherId,
                                                    @Param("courseId") Long courseId,
                                                    @Param("term") String term);

	/**
	 * 通过学校id和课程id查找当前学期可选班级
	 * @param schoolId 学校id
	 * @param courseId 课程id
	 * @param term 当前学期
	 * @return 可选班级列表
	 */
	List<ClassSelectDto> findBySchoolIdAndCourseId(@Param("schoolId") Integer schoolId,
                                                   @Param("courseId") Long courseId,
                                                   @Param("term") String term);

	/**
	 * 根据练习id获取关联班级
	 * @param practiceId 练习id
	 * @return 班级集合
	 */
	List<ClassSelectDto> findByPracticeId(@Param("practiceId") Long practiceId);


	/**
	 * 根据cid获取对应的班级名称
	 * @param cid
	 * @return
	 */
	String getClassNameByCid(@Param("cid") Integer cid);

	/**
	 * 插入多条班级数据
	 * @param classEntities 班级数据集合
	 * @return 成功插入数据的数量
	 */
	@Override
	Long insertAll(@Param("classEntities") List<ClassEntity> classEntities);

}
