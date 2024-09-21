package com.anyview.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author: lintao
 * @date: 2024/9/21 11:38
 * @description:
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
@TableName("exam_ip_table")
public class ExamIP {

    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer sid;
    @TableField("exam_IP")
    private String examIP;
    private Integer examId;
}
