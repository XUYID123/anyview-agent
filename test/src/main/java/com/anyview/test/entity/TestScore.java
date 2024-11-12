package com.anyview.test.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author 郭程朗
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("test_score")
public class TestScore {
    private Long id;
    @TableField("sid")
    private Integer sId;
    @TableField("cid")
    private Integer cId;
    private Integer testId;
    @TableField("eid")
    private Integer eId;
    @TableField("pid")
    private Integer pId;
    private Integer passed;
    private Date updateTime;
}
