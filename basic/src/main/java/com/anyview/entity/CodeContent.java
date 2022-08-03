package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 代码内容
 * @author ojj
 * @date 2022-05-01 19:41
 * @update 2022-08-03 15:30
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
     * 格式示例 json {1,2,3}
     */
    private String breakPoint;

    /** 文件相对路径 **/
    private String path;

}
