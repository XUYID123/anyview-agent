package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author ou`zi`ming
 * @date 2023年11月26日19时
 * discription
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CourseDesignScore implements AnyviewEntity {
    private Long id;

    private Long studentId;

    private Long courseDesignExerciseId;

    private Integer score;

    private Date submitTime;

    private Integer enabled;

    private Integer updatePersonRoleId;

    private Long updatePersonId;

    private Date updateTime;

    private Integer createPersonRoleId;

    private Long createPersonId;

    private Date createTime;

    public void init(Long courseDesignExerciseId, Long studentId){
        this.setScore(0);
        this.setCourseDesignExerciseId(courseDesignExerciseId);
        this.setStudentId(studentId);
        this.setScore(0);
        this.setUpdatePersonId(1L);
        this.setUpdateTime(new Date());
        this.setCreatePersonId(1L);
        this.setCreateTime(new Date());
        // 初始化修改人默认设为超管
        this.setUpdatePersonRoleId(-1);
        this.setCreatePersonRoleId(-1);
    }
}
