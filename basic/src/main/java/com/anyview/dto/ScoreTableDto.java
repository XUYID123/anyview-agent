package com.anyview.dto;

import com.anyview.entity.ScoreTable;
import com.anyview.entity.Student;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class ScoreTableDto implements Serializable {

    private Long scoreId;

    private Long sid;

    private Long cid;

    private Long vid;

    private Float score;

    private Float programScore;

    private Float practiceScore;

    private Integer practiceProportion;

    private Integer processProportion;

    private String passNum;

    /**
     * 通过的题数    --方便排序
     */
    private Integer passNumInt;
    /**
     * 总的题数      --方便排序
     */
    private Integer allNumInt;

    private Long totalTime;

    // 分数肯定可以被修改

    private String className;

    private String username;

    private String name;

    private String sex;

    private Integer cmpRightCount;

    private Integer cmpErrorCount;

    private Integer runRightCount;

    private Integer runErrorCount;

    /**
     * 0自动；1手动
     */
    private Integer manualProgram;

    /**
     * 0自动；1手动
     */
    private Integer manualPractice;
}
