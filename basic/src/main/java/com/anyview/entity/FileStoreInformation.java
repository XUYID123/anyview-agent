package com.anyview.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author cjm
 * @date 2024-05-16 16:49
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileStoreInformation {
    /**
     * 文件在服务器上存储的名称
     * */
    private String realityName;

    /**
     * 服务器保存的目录
     */
    private String dir;
}
