package com.anyview.gdb.utils.debugger.core.dto.codeData;

import lombok.*;

import java.io.File;
import java.util.List;

/**
 * 多级目录下的数据结构参考
 * @author ojj
 * @date 2022/4/27
 */
@Getter
@Setter
@ToString
public class CodingFile extends File {

    /**
     * 代码内容
     */
    private String codeContent;

    /**
     * 断点行数
     * 格式 a,b,c... 如1,6,7,9表示断点在第1、6、7、9行
     */
    private String breakPoints;

    /**
     * 多级文件目录
     */
    private List<CodingFile> codeFiles;

    /**
     * 是否为文件夹
     */
    private boolean isDirectory;

    /**
     * CodingFile 构造器
     * @param pathname 路径
     */
    public CodingFile(String pathname) {
        super(pathname);
    }
}
