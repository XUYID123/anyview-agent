package com.anyview.exam.service;

import com.anyview.exam.dto.StuExamVisualFromStuDto;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @author: lintao
 * @date: 2023/12/4 16:10
 * @description:
 */

public interface StuExamVisualFromStuService {

    public List<StuExamVisualFromStuDto> getListStuExamVisualFromStu(@Param("cids")Integer[] cids,
                                                                     @Param("courseID") Integer courseID);

}
