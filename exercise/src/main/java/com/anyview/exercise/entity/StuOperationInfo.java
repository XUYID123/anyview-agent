package com.anyview.exercise.entity;

import lombok.Data;

@Data
public class StuOperationInfo {

    private Long sid;

    private Long vid;

    private Long pid;

    private Integer errorDataCount;

    public StuOperationInfo(String stuOperationInfoString) {
        String[] split = stuOperationInfoString.split("-");
        this.sid = Long.parseLong(split[0]);
        this.pid = Long.parseLong(split[1]);
        if (split.length > 3) {
            this.errorDataCount = Integer.parseInt(split[2]);
        }
    }
}
