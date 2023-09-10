package com.anyview.gdb.handler;

import com.alibaba.fastjson.JSON;
import com.anyview.dto.ResultDto;
import com.anyview.dto.UserInfo;
import com.anyview.gdb.aop.annotation.UpdateXdbLastOperateTime;
import com.anyview.gdb.executor.PriorityThreadPoolExecutor;
import com.anyview.gdb.executor.task.XdbTask;
import com.anyview.gdb.service.CodeService;
import com.anyview.gdb.service.DebugService;
import com.anyview.gdb.service.LabCodeService;
import com.anyview.gdb.service.LabDebugService;
import com.anyview.gdb.service.impl.CodeServiceImpl;
import com.anyview.gdb.service.impl.DebugServiceImpl;
import com.anyview.gdb.service.impl.LabCodeServiceImpl;
import com.anyview.gdb.service.impl.LabDebugServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;

import javax.annotation.Resource;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Future;

/**
 * @author kyr
 * @date 2023/8/15
 */
@Slf4j
@Component
public class XdbWebsocketHandler {

    @Resource
    private CodeService codeService;

    @Resource
    private DebugService debugService;

    @Resource
    private LabCodeService labCodeService;

    @Resource
    private LabDebugService labDebugService;

    private static Map<String, Method> methodMap = new HashMap<>();

    private static PriorityThreadPoolExecutor pool;

    static {
        Arrays.stream(ReflectionUtils.getDeclaredMethods(CodeServiceImpl.class)).forEach((Method m) -> methodMap.put(m.getName(), m));
        Arrays.stream(ReflectionUtils.getDeclaredMethods(DebugServiceImpl.class)).forEach((Method m) -> methodMap.put(m.getName(), m));
        Arrays.stream(ReflectionUtils.getDeclaredMethods(LabCodeServiceImpl.class)).forEach((Method m) -> methodMap.put("lab-" + m.getName(), m));
        Arrays.stream(ReflectionUtils.getDeclaredMethods(LabDebugServiceImpl.class)).forEach((Method m) -> methodMap.put("lab-" + m.getName(), m));

        int processors = Runtime.getRuntime().availableProcessors();
        log.info("正在初始化线程池，CPU内核数为：" + processors);
        pool = new PriorityThreadPoolExecutor(processors, processors);
    }

    @UpdateXdbLastOperateTime
    public ResultDto handle(String methodName, String content, UserInfo userInfo) {
        // 获取Method对象
        Method method = methodMap.get(methodName);
        // 获取对应的Service对象
        Object service = getService(method);
        // 获取方法参数类型
        Class<?> parameterType = method.getParameterTypes()[0];
        // 根据方法参数类型将json字符串转换成java对象
        Object parameter = JSON.parseObject(content, parameterType);

        // 调用方法
        ResultDto result = null;
        try {
            // 后续需取消注释
//            if (isEnterQueue(methodName)) {
//                // 编译、运行、开始调试需要进入队列
//                Future submit = pool.submit(new XdbTask(method, service, parameter, userInfo),1);
//                result = (ResultDto) submit.get();
//            } else {
                result = (ResultDto<?>) ReflectionUtils.invokeMethod(method, service, parameter);
//            }
        } catch (Exception e) {
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.error(errors.toString());
        }

        return result;
    }

    /**
     * 根据Method对象返回其实例
     *
     * @param method
     * @return
     */
    private Object getService(Method method) {
        if (CodeServiceImpl.class.equals(method.getDeclaringClass())) {
            return codeService;
        } else if (DebugServiceImpl.class.equals(method.getDeclaringClass())) {
            return debugService;
        } else if (LabCodeServiceImpl.class.equals(method.getDeclaringClass())) {
            return labCodeService;
        } else if (LabDebugServiceImpl.class.equals(method.getDeclaringClass())) {
            return labDebugService;
        }
        return null;
    }

    /**
     * 编译、运行、开始调试需要进入队列
     * @param methodName
     * @return
     */
    private boolean isEnterQueue(String methodName) {

        if (methodName.contains("executeCompile")
          || methodName.contains("executeRun")
          || methodName.contains("executeStartDebug")) {
            return true;
        }
        return false;
    }

}
