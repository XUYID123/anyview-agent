package com.anyview.exam.exception;

import java.lang.annotation.*;

/**
 * @author Makonike
 * @date   2022-03-27 21:45:15
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
@Documented
public @interface ExamControllerLog {

    /**
     * 描述接口信息
     * @return 接口描述信息
     */
    String description() default "";
}
