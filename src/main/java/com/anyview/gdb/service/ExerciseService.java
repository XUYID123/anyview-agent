package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;

import javax.xml.transform.TransformerConfigurationException;
import java.util.List;
import java.util.Map;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-04-19 17:51
 */
public interface ExerciseService {

//    Integer getStuExerciseNum(Integer sid);
//
//    Exercise getExercise(Integer questionId, Integer schemeId, Integer sid);
//
//    Exercise getById(Long id);

    /**
     * 执行获取学生错误测试集合
     * @param exerciseId 练习(做题数据)id
     * @return 统一返回
     */
    ResultDto<?> getErrorOrder(Integer exerciseId);

    /**
     * 执行处理错误测试集合
     * @param order 测试集合
     * @param action action
     * @param exerciseId 练习id
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> handleErrorOrder(String order, String action, Integer exerciseId, String token);

    /**
     * 获取练习的断点信息
     * @param exerciseId 练习id
     * @return 统一返回
     */
    ResultDto<?> getBreakpoints(Integer exerciseId);

    /**
     * 获取通过的代码
     * @param exerciseId 练习id
     * @param type 获取操作的类型 0-首次通过的代码，1-上一次通过的代码
     * @return 统一返回
     */
    ResultDto<?> getPastCode(Integer exerciseId, Integer type);

    /**
     * 保存学生代码
     * @param exerciseId 做题数据id
     * @param studentCode 学生代码
     * @return 执行结果
     * @throws TransformerConfigurationException TransformerConfigurationException
     */
    ResultDto<?> saveStudentCode(Integer exerciseId, String studentCode) throws TransformerConfigurationException;

    Exercise getExercise(int eid);

    int updateExercise(Exercise exercise1);

    void saveRandom(Exercise exercise);

    void savePastCode(Exercise exercise);

    void savePoints(Exercise exercise);

    /**
     * 获取作业答案中的观测点
     * @param exercise 做题数据
     * @return 观测点集合
     */
    List<String> getExerciseWatchPoints(Exercise exercise);

    /**
     * 根据问题更新时间决定是否重置做题数据
     * @param exercise 做题数据
     */
    void resetExerciseWorkDataAccordingToQuestionUpdateTime(Exercise exercise);
//    void updateStatus(int sid);
//
//    void saveExam(int eid);
}
