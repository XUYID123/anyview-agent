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
    private Long sId;
    @TableField("cid")
    private Long cId;
    private Long testId;
    @TableField("eid")
    private Long eId;
    @TableField("pid")
    private Long pId;
    private Integer passed;
    private Date updateTime;
}
