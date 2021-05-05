package com.anyview.gdb.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
@AllArgsConstructor
public class SaveBPFormat {
    private String bp;
    private Integer eID;
}
