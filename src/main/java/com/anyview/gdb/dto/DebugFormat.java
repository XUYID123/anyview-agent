package com.anyview.gdb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-04-01 03:23
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DebugFormat extends RunFormat {
    private String bp;                  //断点

    public DebugFormat(String questionFullName, Integer eID, Boolean isTeacher, String bp) {
        super(questionFullName, eID, isTeacher);
        this.bp = bp;
    }
}
