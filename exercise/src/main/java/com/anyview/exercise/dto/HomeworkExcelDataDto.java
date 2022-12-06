package com.anyview.exercise.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;
import java.util.List;

/**
 * 作业数据导出表格接受的参数
 * @author linjz
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class HomeworkExcelDataDto {
    /** 作业表id **/
    @JsonProperty(value="vId")
    private Long vId;

    /** 课程id **/
    private Long courseId;

    /** 本次作业需要导出记录的班级 **/
    private List<Long> classIds;

    /** 本次作业导出选择的导出方式，1表示天，2表示周，3表示月，4表示自定义 **/
    private Integer way;

    /** 选择导出的开始时间 **/
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private Date startTime;

    /** 选择导出的结束时间 **/
    @JsonFormat(pattern="yyyy-MM-dd HH:mm:ss",timezone = "GMT+8")
    private Date endTime;

    /** 按自定义导出时选择的天数**/
    private Integer days;



}
