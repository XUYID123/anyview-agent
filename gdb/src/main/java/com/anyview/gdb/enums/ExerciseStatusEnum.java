package com.anyview.gdb.enums;

import lombok.Getter;

/**
 * @author kyr
 */
@Getter
public enum ExerciseStatusEnum {

    NOTSTARTED(0, "未开始"),
    PROCESSING(1, "进行中"),
    COMPLETED(2, "已完成");

    private Integer status;
    private String msg;

    ExerciseStatusEnum(int status, String msg){
        this.status = status;
        this.msg = msg;
    }
}
