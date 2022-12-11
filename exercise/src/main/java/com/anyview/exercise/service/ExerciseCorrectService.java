package com.anyview.exercise.service;

import com.anyview.exercise.dto.HomeworkExcelDataDto;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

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
}
