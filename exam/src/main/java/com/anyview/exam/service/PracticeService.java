package com.anyview.exam.service;

import com.anyview.dto.ExamCorrectExcelDataDto;
import com.anyview.dto.PracticeScoreDto;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Practice;
import com.anyview.service.BaseService;

import java.io.OutputStream;
import java.util.List;
import java.util.Map;

/**
 * @author Makonike
 * @date 2021-11-13 16:35
 **/
public interface PracticeService extends BaseService<Long, Practice> {

    /**
     * 添加练习
     *
     * @param practice 练习实体
     * @return resultDto
     */
    ResultDto<?> addPractice(Practice practice);

    /**
     * 更新练习，包括修改班级关系、课程编排关系和题目关系
     * 新增已进行的练习也可以修改
     *
     * @param practice 练习实体
     */
    ResultDto<?> updatePractice(Practice practice);

    /**
     * 练习提交人数自增
     *
     * @param practiceId 练习id
     */
    void incrSubmitNumber(Long practiceId);

    /**
     * 获取某练习的题目数
     *
     * @param practiceId 练习id
     * @return 某练习的题目数
     */
    Integer getQuestionNumber(Long practiceId);

    /**
     * 当前学期，单个教师对于同一个班级的练习名不可重复
     *
     * @param practice 练习实体
     * @param num      存在数量
     * @return if not exist return true else return false
     */
    boolean checkNameIsSimilar(Practice practice, Integer num);

    /**
     * 等值查询
     *
     * @param params 参数
     * @return 练习列表
     */
    List<Practice> findByParams(Map<String, ?> params);

    /**
     * 删除练习
     *
     * @param id               练习id
     * @param isDeleteStarting 是否忽视状态删除
     * @return resultDto
     */
    ResultDto<?> deletePractice(Long id, Boolean isDeleteStarting);

    /**
     * 获取单个练习信息
     *
     * @param id 练习id
     * @return 练习信息
     */
    ResultDto<?> getOne(Long id);

    /**
     * 发布练习
     *
     * @param practice 练习
     * @return resultDto
     */
    ResultDto<?> publishPractice(Practice practice);

    /**
     * 手动结束练习
     *
     * @param practiceId 练习id
     * @return 成功 > 0
     */
    ResultDto<?> finishPractice(Long practiceId);

    /**
     * 延时练习
     *
     * @param practice 练习
     * @return resultDto
     */
    ResultDto<?> delayPractice(Practice practice);

    /**
     * 更改练习状态为已截至
     *
     * @param practiceId 练习id
     */
    void changeStatusToFinish(Long practiceId);

    /**
     * 更新练习分数
     *
     * @param practiceScoreDto 包含批改数据的传输对象
     * @return resultDto
     */
    ResultDto<?> updatePracticeScore(PracticeScoreDto practiceScoreDto);

    /**
     * 获取批改数据列表
     * practice || class
     * || studentData
     * -> score || exercise
     *
     * @param practiceId       练习id
     * @param sortPropertyName 排序字段
     * @param sortRule         asc/desc
     * @return resultDto
     */
    ResultDto<?> getCorrectList(Long practiceId, String sortPropertyName, String sortRule);

    /**
     * 不带验证获取单个练习
     *
     * @param practiceId 练习id
     * @return 练习
     */
    Practice getPracticeWithoutCheck(Long practiceId);

    /**
     * 自动批改练习（选择题）
     *
     * @param practiceId 练习id
     * @return 是否成功
     */
    boolean autoEvaluatePractice(Long practiceId);

    /**
     * 整理需要导出表格的数据
     *
     * @param practiceCorrectExcelDataDtoList 可获取的信息
     * @param flag  导出excel的内容,0为成绩,1为完成题目数
     * @return 整理后的数据
     */
    List<Map<String, Object>> solveExcelData(List<ExamCorrectExcelDataDto> practiceCorrectExcelDataDtoList,int flag);

    /**
     * 获取二维码：懒加载
     *
     * @param prefixUrl    前缀url
     * @param practiceId   练习id
     * @param outputStream outputStream
     */
    void getQrCode(String prefixUrl, Long practiceId, OutputStream outputStream);

    /**
     * 根据练习id ,班级id , 题目id 查询学生做题结果(选择题)
     * @param practiceId 练习id
     * @param classIds 班级id
     * @param practiceQuestionId 题目id
     * @return 各个选项选择人数及学生信息，未提交人数及学生信息
     */
    ResultDto<?> getPrSubmitInfo(Long practiceId, Long[] classIds, Long practiceQuestionId) ;

    /**
     * 获取练习的总题目提交数和未提交数
     * @param practiceId 练习id
     * @param classIds 班级id
     * @return 提交数/未提交数
     */
    ResultDto<?> getPracticePercentage(Long practiceId, Long[] classIds);

    /**
     * 获取学生练习做题数据(学生角度)
     * @param courseId 课程id
     * @param classIds 班级id
     * @param term 学期
     * @return
     */
    ResultDto<?> getStudentExerciseData(Long courseId, Long[] classIds, String term);

    /**
     * 获取学生做题数据(作业角度)
     * @param courseId 课程
     * @param classIds 班级
     * @param term 学期
     * @return
     */
    ResultDto<?> getPracticeExerciseData(Long courseId, Long[] classIds, String term);
}
