package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 代码内容
 * @author Makonike
 * @date 2022-05-01 19:41
 **/
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CodeContent implements AnyviewEntity {

    private Long codeContentId;

    private Long labExerciseId;

    /** 直接存代码内容 **/
    private String eContent;

    /**
     * 断点信息
     * 格式示例 1,2,3
     */
    private String breakPoint;

    /** 相对路径 **/
    private String path;

    /** 文件名 **/
    private String fileName;

}
