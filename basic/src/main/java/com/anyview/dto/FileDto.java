package com.anyview.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.swing.plaf.nimbus.NimbusLookAndFeel;
import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * @author dada
 * @date 2020/11/28-14:20
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileDto implements Comparable<FileDto>{

    /** 文件名称*/
    private String filename;

    /** 文件日期*/
    private Date lastUpdateDate;

    /** 文件内容*/
    private String fileValue;

    /** 是否为必要文件 */
    private Boolean requiredFile;

    /**
     * 是否可以被删除
     * 1可删，0不可删
     */
    private Integer canDel;

    public FileDto(String filename, Date lastUpdateDate, String fileValue) {
        this.filename = filename;
        this.lastUpdateDate = lastUpdateDate;
        this.fileValue = fileValue;
    }

    @Override
    public int compareTo( FileDto that) {
        if (that == null) {
            return -1;
        }

        if (this.requiredFile && that.requiredFile) {
            return 0;
        } else if (this.requiredFile) {
            return -1;
        } else if (that.requiredFile) {
            return 1;
        }
        return 0;
    }
}
