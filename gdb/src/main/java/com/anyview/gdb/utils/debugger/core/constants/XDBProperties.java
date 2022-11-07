package com.anyview.gdb.utils.debugger.core.constants;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 获取配置文件中的值
 * @author kyr
 */
@Component
public class XDBProperties {
    @Value("${XDB.GDB.threadSleepTime}")
    public int GdbThreadSleepTime;
}
