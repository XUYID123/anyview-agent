package com.anyview.gdb.aop.annotation;

import java.lang.annotation.*;

/**
 * @author 欧家骏
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
@Documented
public @interface UpdateXdbLastOperateTime {
}
