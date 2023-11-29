package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author hjq
 * @date 2023/11/28 22:26
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CourseDesignScore implements AnyviewEntity{
    private Long id;

    private Long studentId;

    private Long courseDesignExerciseId;

    private Integer score;

    private Date submitTime;

    private Integer enabled;

    private Long updatePersonId;

    private Integer updatePersonRoleId;

    private Date updateTime;

    private Long createPersonId;

    private Integer createPersonRoleId;

    private Date createTime;

    public void init(Long courseDesignExerciseId, Long studentId) {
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
