package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;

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
     * 获取学生做题信息的题目语言
     * @param exerciseId exerciseId
     * @return 语言类型
     */
    int getExerciseLanguageType(Integer exerciseId);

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
     * @return 统一返回
     */
    ResultDto<?> handleErrorOrder(String order, String action, Integer exerciseId);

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
    ResultDto<?> saveStudentCode(Integer exerciseId, String studentCode, Boolean isTeacher,Integer autoSave) throws TransformerConfigurationException;

    /**
     * 获取做题数据
     * @param eid 做题数据id
     * @return 做题数据
     */
    Exercise getExercise(int eid);

    /**
     * 更新做题数据
     * @param exercise eid 做题数据id
     * @return 更新行数
     */
    int updateExercise(Exercise exercise);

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

    /**
     * 重置运行做题数据
     * @param exercise 做题数据
     */
    void resetRunExercise(Exercise exercise);

    /**
     * 判断此做题数据是否为测验中的做题数据
     * @param exercise 做题数据
     * @return 判断此做题数据是否为测验中的做题数据
     */
    Boolean isEndedExam(Exercise exercise);

    /**
     * 保存成绩
     * @param data 运行或调试的结果
     * @param exercise 做题数据
     */
    void saveRecord(Data data, Exercise exercise);

    /**
     * 保存运行结果
     * @param data 运行或调试的结果
     * @param isTeacher 教师身份标志位
     * @param exercise 做题数据
     * @param errorOrder 错误数据
     * @param endedExam 测验是否已结束标志位
     * @param kind 题目类型
     */
    void saveRunResult(Data data, boolean isTeacher, Exercise exercise, Map errorOrder, boolean endedExam,Integer kind);

    /**
     * 把一些热点数据缓存到Redis
     * @param data 运行或调试的结果
     * @param exercise 做题数据
     * @param operation 操作类型：compile/run/debug
     */
    void saveResultToRedis(Data data, Exercise exercise, String operation);

    /**
     * 设置随机数
     * @param data 运行或调试的结果
     * @param exercise 做题数据
     */
    void setRandom(Data data, Exercise exercise);

    /**
     * 代码检测消息的生产者
     * @param exercise 做题数据
     */
    void detectCode(Exercise exercise);

//    void updateStatus(int sid);
//
//    void saveExam(int eid);
}
