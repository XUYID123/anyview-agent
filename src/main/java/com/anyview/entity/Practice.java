package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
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

    /** 课程编排id */
    private Long courseArrangeId;

    /** 练习名称 */
    private String name;

    /** 已提交人数 */
    private Integer submitNumber;

    /** 练习开始时间 */
    private Date beginTime;

    /** 持续时间 */
    private Integer duration;

    /** 练习结束时间 */
    private Date finishTime;

    /** 练习状态 0-已进行，1-未进行 */
    private int status;

    /** 标记删除位 0-已删除，1-未删除 */
    private Integer enabled;

    /* ========= 以下为非数据库字段 ======== */
    /** 课程名称 */
    private String courseName;

    /**
     * 所属班级id集合
     * 用于添加练习时绑定班级关系
     */
    private List<Long> classIds;

    /** 所属班级集合 */
    private List<ClassEntity> classEntities;

}
