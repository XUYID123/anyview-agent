package com.anyview.dto;

import com.anyview.entity.ExamPlan;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * @author junfu
 * @description
 * @date 2021/10/16 10:50
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExamRedisMsg<T> {

    private T content;

    private Long roleId;

    private Long userId;
}
