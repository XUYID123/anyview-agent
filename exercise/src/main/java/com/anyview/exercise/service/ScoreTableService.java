package com.anyview.exercise.service;

import com.anyview.dto.AnyviewPageInfo;
import com.anyview.dto.ScoreTableDto;
import com.anyview.dto.StuScore;
import com.anyview.entity.ScoreTable;
import com.anyview.service.BaseService;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface ScoreTableService extends BaseService<Long, ScoreTable> {

    ScoreTable findBySVC(Long studentId, Long schemeId, Long classId);

    List<ScoreTable> findByVidAndCid(Long vid, Long cid);

    void updateAll(List<ScoreTable> scoreTables);

    /**
     * 获取教师指定课程安排和作业表、班级下，全部学生的数据情况
     * @param teacherId 教师id
     * @param term 学期
     * @param courseId 课程id
     * @param schemeId 作业表id
     * @param classId 班级id
     * @param search 模糊查询：班级名，学号，姓名
     * @param sortPropertyName 排序关键字
     * @param sortRule 排序规则
     * @param pageNumber 分页页码
     * @param pageSize 分页大小
     * @return 学生数据情况列表
     */
    AnyviewPageInfo<ScoreTableDto> studentDataListOfScheme(Long teacherId, String term, Long courseId, Long schemeId, Long classId, String search, String sortPropertyName, String sortRule, Integer pageNumber, Integer pageSize);

    /**
     * 更新编程分
     * @param teacherId
     * @param courseId
     * @param schemeId
     * @param classId
     * @return
     */
    boolean programScoreCount(Long teacherId, String term, Long courseId, Long schemeId, Long classId);

    /**
     * 更新练习分
     * @param teacherId
     * @param courseId
     * @param schemeId
     * @param classId
     * @return
     */
    boolean practiceScoreCount(Long teacherId, String term, Long courseId, Long schemeId, Long classId);

    /**
     * 更新综合分
     * @param teacherId
     * @param courseId
     * @param schemeId
     * @param classId
     * @return
     */
    boolean scoreCount(Long teacherId, String term, Long courseId, Long schemeId, Long classId);

    /**
     * 清空自动评分
     * @param teacherId
     * @param term
     * @param courseId
     * @param schemeId
     * @param classId
     * @return
     */
    boolean clearAutoScore(Long teacherId, String term, Long courseId, Long schemeId, Long classId);

    /**
     * 更新编程分
     * @param scoreId
     * @param score
     * @return
     */
    boolean updateProgramScore(Long scoreId, Float score);

    /**
     * 更新练习分
     * @param scoreId
     * @param score
     * @return
     */
    boolean updatePracticeScore(Long scoreId, Float score);

    /**
     * 更新练习分所占比例
     * @param teacherId
     * @param term
     * @param courseId
     * @param schemeId
     * @param classId
     * @param proportion
     * @return
     */
    boolean updatePracticeProportion(Long schemeId, Long classId, Integer proportion);

    /**
     * 将成绩表导出为Excel
     * @param teacherId
     * @param term
     * @param courseId
     * @param schemeId
     * @param classId
     * @return
     */
    XSSFWorkbook exportToExcel(Long teacherId, String term, Long courseId, Long schemeId, Long classId);

    /**
     * 更新
     * @param schemeId
     * @param classId
     * @param proportion
     * @return
     */
    boolean updateProcessProportion(Long schemeId, Long classId, Integer proportion);

    /**
     * 清除全部分数
     * 全部设置为0，包括相关的exercise
     * @param teacherId
     * @param term
     * @param courseId
     * @param schemeId
     * @param classId
     * @return
     */
    boolean clearAllScore(Long teacherId, String term, Long courseId, Long schemeId, Long classId);

    /**
     * 生成班级成绩正态分布图
     * @param schemeId
     * @param classId
     * @return
     */
    Map<String, Object> visualChart(Long schemeId, Long classId);

    /**
     * 将某作业表全班分数表的编程分设置成自动评分
     * @param schemeId
     * @param classId
     * @return
     */
    boolean setProgramToAuto(Long schemeId, Long classId);

    /**
     * 将某作业表全班分数表的练习分设置成自动评分
     * @param schemeId
     * @param classId
     * @return
     */
    boolean setPracticeToAuto(Long schemeId, Long classId);

    /**
     * 获取练习分占比
     * @param schemeId
     * @param classId
     * @return
     */
    Integer getPracticeProportion(Long schemeId, Long classId);

    /**
     * 获取过程分占比
     * @param schemeId
     * @param classId
     * @return
     */
    Integer getProcessProportion(Long schemeId, Long classId);
}
