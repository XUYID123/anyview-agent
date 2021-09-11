package com.anyview.gdb.dto;

import com.anyview.gdb.service.CodeService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * @author junfu
 * @description
 * @date 2021/9/10 23:25
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CodeServiceWithCache {
    private CodeService codeService;
    private Long createOrChangeTime;
}
