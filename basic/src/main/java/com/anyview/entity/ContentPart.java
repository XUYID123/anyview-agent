package com.anyview.entity;
import lombok.Data;

/**
 * @author nbzw
 *  内容类型，type为1则value里面存储字符串
 *  2为图片，3为视频
 * @date 2022-01-19 16:55
 */

@Data
public class ContentPart{
    private int type;
    private String value;
    //文件名称
    private String name;
}
