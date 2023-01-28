package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.CodeContent;
import com.anyview.entity.LabExercise;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author 欧家骏
 */
public interface LabExerciseService {

    /**
     * 保存运行结果
     * @param labExercise 实验题作业数据
     * @return 统一数据返回
     */
    ResultDto<?> saveRunResult(Data data, LabExercise labExercise);

    /**
     * 代码检测消息的生产者
     * @param labExercise 实验题做题数据
     */
    void detectCode(LabExercise labExercise);

    /**
     * 获取代码信息
     * @param labExerciseId labExerciseId
     * @return 代码信息
     */
    ResultDto<List<CodeContent>> getCode(Long labExerciseId);

    /**
     * 删除做题数据的所有代码
     * @param labExerciseId labExerciseId
     * @return 统一返回
     */
    ResultDto<?> deleteExerciseAllCodeContent(Long labExerciseId);

    /**
     * 保存代码信息
     * @param labExerciseId     labExerciseId
     * @param codeInfo          代码信息集合
     * @return 保存结果
     */
    ResultDto<?> saveCode(Long labExerciseId, List<CodingFileInfo> codeInfo);

    /**
     * 获取做题数据
     * @param labExerciseId 做题数据id
     * @return 做题数据
     */
    LabExercise getExercise(Long labExerciseId);

    /**
     * 获取详细的做题数据
     * @param labExerciseId 做题数据id
     * @return 做题数据
     */
    LabExercise getDetailLabExercise(Long labExerciseId);

    /**
     * 关联更新
     * @param labExercise lab作业信息
     * @return 统一返回
     */
    ResultDto<?> updateDetailLabExercise(LabExercise labExercise);

    /**
     * 保存观察点
     * @param labExercise lab作业信息
     * @return 统一返回
     */
    ResultDto<Void> saveWatchPoint(LabExercise labExercise);

    /**
     * 获取学生做题信息的题目语言
     * @param labExerciseId labExerciseId
     * @return 语言类型
     */
    int getQuestionLanguageByExerciseId(@Param("exerciseId") long labExerciseId);
}
