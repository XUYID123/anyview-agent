package com.anyview.test.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author 23217
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TestCorrectExcelDataDto {
    private Long testId;
    private List<Long> classIds;
}
