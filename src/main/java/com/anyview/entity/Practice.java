package com.anyview.entity;

import com.anyview.dto.ClassSelectDto;
import com.anyview.entity.base.MultiRoleControllable;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * 教师练习
 * @author fzw
 * @date 2021-11-13 12:01
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Practice extends MultiRoleControllable {

    private Long id;

    /** 课程id */
    private Long courseId;

    /** 练习名称 */
    private String name;

    /** 已提交人数 */
    private Integer submitNumber;

    /** 题目数 */
    private Integer questionNumber;

    /** 练习开始时间 */
    private Date beginTime;

    /** 持续时间 */
    private Integer duration;

    /** 练习结束时间 */
    private Date finishTime;

    /** 最后更新时间 **/
    private Date modifyTime;

    /** 练习状态 0-已进行，1-未进行, 2-已完成 */
    private int status;

    /** 是否可更改，用于标识已结束的练习,内部使用 不对外暴露 0-否 1-是 **/
    @JsonIgnore
    private Integer canModify;

    /* ========= 以下为非数据库字段 ======== */

    /** 课程名称 */
    private String courseName;

    /**
     * 所属班级id集合
     * 用于添加练习时绑定班级关系
     */
    private List<Long> classIds;

    /** 所属班级集合 */
    private List<ClassSelectDto> classEntities;

    /** 练习内容，即选择的题目 其中包括改题目的分值 */
    private List<PracticeContent> practiceContents;

    /** 总分 **/
    private Integer pointSum;

    /** 学生总分 **/
    private Integer studentPoint;

}
