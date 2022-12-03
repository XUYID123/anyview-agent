package com.anyview.gdb.utils.debugger.core.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author kyr
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RestartFormat {
    private Integer eID;
    private Boolean isTeacher;
}
