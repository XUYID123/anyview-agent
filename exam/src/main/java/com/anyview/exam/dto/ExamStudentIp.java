package com.anyview.exam.dto;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author: lintao
 * @date: 2024/4/18 18:44
 * @description:
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExamStudentIp {
    @TableId(value = "id",type = IdType.AUTO)
    private Long id;
    private Long userid;
    private Long epid;
    private String ip;
}
