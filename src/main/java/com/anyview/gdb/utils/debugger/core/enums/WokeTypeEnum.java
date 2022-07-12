package com.anyview.gdb.utils.debugger.core.enums;

import static com.anyview.gdb.utils.debugger.core.constants.WorkTypeConstant.WORK_TYPE_LAB;
import static com.anyview.gdb.utils.debugger.core.constants.WorkTypeConstant.WORK_TYPE_OJ;

/**
 * @author OJJ
 */

public enum WokeTypeEnum {
    /**
     * OJ题
     */
    ONLINE_JUDGE(WORK_TYPE_OJ, "OJ题"),

    /**
     * 实验题
     */
    LAB(WORK_TYPE_LAB, "实验题");


    private int value;

    private String description;

    public int getValue() {
        return value;
    }

    public void setValue(int value) {
        this.value = value;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    WokeTypeEnum(int value, String description) {
        this.value = value;
        this.description = description;
    }
}
