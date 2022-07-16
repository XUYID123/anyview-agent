package com.anyview.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.checkerframework.checker.units.qual.A;

import java.io.Serializable;

/**
 * @author dada
 * @date 2021/11/17-11:35
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SimpleSchool implements Serializable {
    /** 学校id */
    Long id;

    /** 学校名称 */
    String name;
}
