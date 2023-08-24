package com.anyview.gdb.task;

import com.anyview.dto.UserInfo;
import com.anyview.gdb.utils.GdbApplicationHelper;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Method;
import java.util.concurrent.Callable;

/**
 * @author kyr
 * @date 2023/8/24
 */
public class XdbTask<ResultDto> implements Callable<com.anyview.dto.ResultDto<?>> {
    private Method method;
    private Object service;
    private Object parameter;
    private UserInfo userInfo;


    public XdbTask(Method method, Object service, Object parameter, UserInfo userInfo) {
        this.method = method;
        this.service = service;
        this.parameter = parameter;
        this.userInfo = userInfo;
    }

    @Override
    public com.anyview.dto.ResultDto<?> call() throws Exception {
        GdbApplicationHelper.setCurrentUserInfo(userInfo);
        com.anyview.dto.ResultDto<?> result = (com.anyview.dto.ResultDto<?>) ReflectionUtils.invokeMethod(method, service, parameter);
        GdbApplicationHelper.removeCurrentUserInfo();
        return result;
    }
}
