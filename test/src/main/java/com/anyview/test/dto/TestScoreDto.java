package com.anyview.test.dto;

import com.anyview.test.entity.TestScore;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author 23217
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TestScoreDto extends TestScore {
    private Float problemScore;
}
