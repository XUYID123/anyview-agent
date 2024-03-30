package com.anyview.exam.dto;

import com.baomidou.mybatisplus.annotation.TableField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author: lintao
 * @date: 2024/3/29 21:06
 * @description:
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class ExcelCidAndVidObject {
    private Integer cid;
    private String className;

    @TableField(exist = false)
    private List<VidObject> vidList;
    @TableField(exist = false)
    private List<ExcelStudent> studentList;

}
