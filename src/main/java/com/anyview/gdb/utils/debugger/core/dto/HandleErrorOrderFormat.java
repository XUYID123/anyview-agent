package com.anyview.gdb.utils.debugger.core.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HandleErrorOrderFormat {
    private String order;  //错误组次
    private String action; //启用-enable 、 禁用-disable 、移除-remove
    private Integer eID;   //作业ID
}
