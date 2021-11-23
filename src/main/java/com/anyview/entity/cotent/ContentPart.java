package com.anyview.entity.cotent;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 部分内容
 * @author fzw
 * @date 2021-11-08 22:10
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ContentPart {

    /** 内容类型 0为字符串， 1为文件 */
    private Integer type;

    private String value;
}
