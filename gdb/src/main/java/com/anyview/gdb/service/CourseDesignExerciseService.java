package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.CourseDesignCodeContent;
import com.anyview.entity.CourseDesignExercise;
import com.anyview.gdb.dto.CourseDesignCodeInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfoNew;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author 王子晴
 * @create 2023-10-23-13:04
 */
public interface CourseDesignExerciseService {

    /**
     * 保存运行结果
     * @param courseDesignExercise 课设题作业数据
     * @return 统一数据返回
     */
    ResultDto<?> saveRunResult(Data data, CourseDesignExercise courseDesignExercise);

    /**
     * 获取代码信息
     * @param courseDesignExerciseId courseDesignExerciseId
     * @return 代码信息
     */
    ResultDto<List<CourseDesignCodeContent>> getCode(Long courseDesignExerciseId);

    /**
     * 删除做题数据的所有代码
     * @param courseDesignExerciseId courseDesignExerciseId
     * @return 统一返回
     */
    ResultDto<?> deleteExerciseAllCodeContent(Long courseDesignExerciseId);

    /**
     * 保存代码信息
     * @param courseDesignExerciseId     courseDesignExerciseId
     * @param codeInfo          代码信息集合
     * @return 保存结果
     */
    ResultDto<?> saveCode(Long courseDesignExerciseId, List<CodingFileInfoNew> codeInfo, Boolean isTeacher);

    /**
     * 获取做题数据
     * @param courseDesignExerciseId 做题数据id
     * @return 做题数据
     */
    CourseDesignExercise getExercise(Long courseDesignExerciseId);

    /**
     * 获取详细的做题数据
     * @param courseDesignExerciseId 做题数据id
     * @return 做题数据
     */
    CourseDesignExercise getDetailCourseDesignExercise(Long courseDesignExerciseId);

    /**
     * 关联更新
     * @param courseDesignExercise courseDesign作业信息
     * @return 统一返回
     */
    ResultDto<?> updateDetailCourseDesignExercise(CourseDesignExercise courseDesignExercise);

    /**
     * 保存观察点
     * @param courseDesignExercise courseDesign作业信息
     * @return 统一返回
     */
    ResultDto<Void> saveWatchPoint(CourseDesignExercise courseDesignExercise);

    /**
     * 获取学生做题信息的题目语言
     * @param courseDesignExerciseId courseDesignExerciseId
     * @return 语言类型
     */
    int getQuestionLanguageByExerciseId(@Param("exerciseId") long courseDesignExerciseId);

    /**
     * 删除学生自己创建的文件
     * @param courseDesignExerciseCodeInfo 做题数据，文件
     * @return 统一返回
     */
    ResultDto<?> delFileCreatedByStu(CourseDesignCodeInfo courseDesignExerciseCodeInfo);
}
