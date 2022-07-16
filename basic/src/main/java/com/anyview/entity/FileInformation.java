package com.anyview.entity;

import com.anyview.entity.base.MultiRoleControllable;
import lombok.Data;

import java.util.Date;

/**
 * 文件信息类
 * @author fzw
 * @date 2022-02-27 9:22
 */
@Data
public class FileInformation extends MultiRoleControllable {

    /** id */
    private Long id;

    /** 文件名称 */
    private String name;

    /** 文件在服务器上存储的名称 */
    private String realityName;

    /** 文件读取的次数 */
    private Integer readFrequency;

    /** 文件最近读取的时间 */
    private Date recentReadTime;
}
