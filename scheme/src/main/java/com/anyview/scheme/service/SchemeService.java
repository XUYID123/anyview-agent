package com.anyview.scheme.service;

import com.alibaba.fastjson.JSONObject;
import com.anyview.constants.SchemeEnum;
import com.anyview.entity.Scheme;
import com.anyview.service.BaseService;
import org.dom4j.DocumentException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 作业表的service
 * @author author
 */
public interface SchemeService extends BaseService<Long, Scheme> {

	/**
	 * 根据学生id获取作业表
	 * @param studentId 学生id
	 * @return 首页用于展示的作业表
	 */
	List<Scheme> listSchemesOfHomeWorkByStudentId(Long studentId);

	/**
	 * 根据id列表获取作业表
	 * @param schemeIds id列表
	 * @return :
	 */
	List<Scheme> findByIds(List<Long> schemeIds);

	/**
	 * 根据班级id找作业表List
	 * @param classId :
	 * @return :
	 */
    List<Scheme> findByClassId(Long classId);

	/**
	 * 根据课程编排id找作业表
	 * @param courseArrangeId :
	 * @return :
	 */
	List<Scheme> findByCourseArrangeId(Long courseArrangeId);

    /**
     * 获取学生exercise
     * @param exerciseId 获取学生exerciseid
     * @return 学生答案的json
     * @throws DocumentException :
     */
	JSONObject getCodeExercise(Long exerciseId) throws DocumentException;

	/**
	 * 获取学生实验题答案
	 * @param exerciseId 答案id
	 * @return 学生答案的json
     * @throws DocumentException:
	 */
	JSONObject getLabExercise(Long exerciseId) throws DocumentException;



    List<Scheme> findByParams(Map<String, Object> params);

    /**
     * 添加普通scheme
     * @param scheme 作业表
     * @return 提示信息
     */
    String insertScheme(Scheme scheme);

    /**
     * 修改scheme
     * @param scheme 作业表
     * @return 提示信息
     */
    String updateScheme(Scheme scheme);
}
