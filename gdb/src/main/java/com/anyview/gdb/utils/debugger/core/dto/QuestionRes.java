package com.anyview.gdb.utils.debugger.core.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author jingshanccc
 * @description: 解析后的题目内容
 * @create: 2019-03-21 22:29
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionRes {
    private String questionFullName;

    private String doc;

    private String stuCode;
}
