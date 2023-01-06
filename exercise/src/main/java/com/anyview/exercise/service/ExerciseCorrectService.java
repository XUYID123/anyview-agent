package com.anyview.exercise.service;

import com.anyview.exercise.dto.HomeworkExcelDataDto;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Date;

/**
 * @author linjz
 */
public interface ExerciseCorrectService {

    /**
     * * 作业表数据导出功能
     * @param homeworkExcelDataDto 数据表导出需要的参数
     * @param response 导出excel需要
     * @throws IOException
     */
    void exportHomeworkExcel(HomeworkExcelDataDto homeworkExcelDataDto,
                             HttpServletResponse response) throws IOException;


    /**
     * 根据当前时间判断是春季学期还是秋季学期
     * @return 返回对应的最早时间
     */
    Date getEarliestTime();
}
