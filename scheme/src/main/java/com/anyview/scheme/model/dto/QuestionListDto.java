package com.anyview.scheme.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 题目列表的dto
 * 在知识点地图中查看某一个知识点所关联的题目的时候使用
 * @author fzw
 * @date 2021-11-27 19:36
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class QuestionListDto {

    /** ID */
    private Long id;

    /** 题目名称 */
    private String name;

    /** 难度 */
    private Integer difficulty;

    /** 题目类型 */
    private Integer type;

    /** 编程语言类型 */
    private Integer language;

    /** 备注 */
    private String remark;

    /** 是否递归 */
    private Integer isRecursion;

    /** 题目描述 , 对应Excel文件中Sheet: subject的内容 , 不再通过解析content属性获取 */
    private String subject;

    /** 题目的标准答案, 对应Stds.cpp文件的内容 , 不再通过解析content属性获取 */
    private String stdAnswer;

    /**
     * 所属题库的名字
     */
    private String questionBankName;


}
