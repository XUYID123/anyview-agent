package com.anyview.gdb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


/**
 * @author kyr
 * @date 2023/8/29
 */
@AllArgsConstructor
@NoArgsConstructor
@Data
public class ExerciseCodeFormat {
    private Integer eID;
    private String studentCode;
    private Integer autoSave;

    public void seteID(Integer eID) {
        this.eID = eID;
    }
}
