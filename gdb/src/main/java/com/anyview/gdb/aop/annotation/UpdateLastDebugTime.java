package com.anyview.gdb.aop.annotation;

import java.lang.annotation.*;

/**
 * @author kyr
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
@Documented
public @interface UpdateLastDebugTime {
}
