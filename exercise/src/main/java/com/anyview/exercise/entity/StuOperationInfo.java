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
        this.vid = Long.parseLong(split[1]);
        this.pid = Long.parseLong(split[2]);
        if (split.length > 4) {
            this.errorDataCount = Integer.parseInt(split[3]);
        }
    }
}
