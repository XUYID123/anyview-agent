package com.anyview.entity;

import lombok.Data;

import java.util.Date;

/**
 * 课程设计储存
 *
 * @author hxj
 * @date 2023-11-15
 */
@Data
public class FileCourseDesignExercise {

    /**
     * id
     */
    private Long id;

    /**
     * 课程设计练习id
     */
    private Long courseDesignExerciseId;

    /**
     * 文件存储的id
     */
    private Long fileInfoId;

    private Long studentId;

    /**
     * 服务器保存的目录
     */
    private String dir;

}
