package com.anyview.exercise.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author dyr
 * @data 2022/4/8
 * @apiNote
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MostSimilarityStudentsDto {

    private  Long eid;

    /** 登录用名，即学号 **/
    private  String  Sno;

    /** 学生姓名 **/
    private  String studentName;

    /** 班级名 **/
    private  String className;


}
