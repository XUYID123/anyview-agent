package com.anyview.gdb.utils.debugger.core.dto.codeData;

import lombok.*;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 项目根目录 多级目录下的数据结构参考
 * @author ojj
 */
@Getter
@Setter
@ToString
public class CodingRootDirectory extends File {

    /**
     * 创建者 anyview用户
     */
    private String creator;

    /**
     * 多级文件目录
     */
    private List<CodingFile> codeFiles;


    public CodingRootDirectory(String pathname) {
        super(pathname);
    }
}
