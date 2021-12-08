package com.anyview.gdb.service;

import com.anyview.debugger.core.dto.*;
import com.anyview.debugger.core.dto.dataProcessing.Data;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import org.springframework.web.bind.annotation.RequestHeader;

import javax.xml.transform.TransformerConfigurationException;
import java.util.Date;
import java.util.Map;

//import com.anyview.gdb.dto.dataProcessing.Data;


public interface DebugService {

    void getRandom(Exercise exercise);

    void setRandom(Data data, Exercise exercise);

    void saveRecord(Data data, Exercise exercise);

    Date getDate();

    Map<String, Object> wrapData(boolean debug, Map<String, Object> dtoMap, Data data);

    Boolean isEndedExam(Exercise exercise);

    void saveRunResult(Data data, boolean isTeacher, Exercise exercise, Map errorOrder, boolean endedExam);

    void saveBp(BreakPointOrWatchpointFormat changeBpOrWpFormat);

    /**
     * 执行调试初始化
     * @param languageId 调试题目的语言id
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeInitDebugger(Integer languageId, String token);

    /**
     * 执行练习(回答)编译
     * @param compileFormat 编译信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeCompile(CompileFormat compileFormat, String token) throws TransformerConfigurationException;

    /**
     * 执行运行
     * @param runFormat 运行信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeRunGroup(RunFormat runFormat, String token);

    /**
     * 执行开始调试
     * @param debugFormat 调试信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeStartDebug(DebugFormat debugFormat, String token);

    /**
     * 执行调试下一步
     * @param nextStepFormat nextStepFormat
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeNextStep(NextStepFormat nextStepFormat, String token);

    /**
     * 执行退出调试
     * @param quitDebugFormat 退出调试信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeQuitDebug(QuitDebugFormat quitDebugFormat, String token);

    /**
     * 执行改变断电
     * @param breakPointOrWatchpointFormat 断电或观察点信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeChangeBreakPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat, String token);

    /**
     * 执行获取展开变量信息
     * @param name 名称
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeGetFollowVariate(String name, String token);

    /**
     * 执行设置观察点
     * @param breakPointOrWatchpointFormat 断点或观察点信息
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeSetWatchPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat, String  token);

    /**
     * 执行保存学生代码
     * @param exerciseId 练习(做题数据)id
     * @param studentCode 学生代码
     * @return 统一返回
     * @throws TransformerConfigurationException 转换异常
     */
    ResultDto<?> executeSaveStudentCode(Integer exerciseId, String studentCode) throws TransformerConfigurationException;

    /**
     * 执行获取学生错误测试集合
     * @param exerciseId 练习(做题数据)id
     * @return 统一返回
     */
    ResultDto<?> executeGetErrorOrder(Integer exerciseId);

    /**
     * 执行处理错误测试集合
     * @param order 测试集合
     * @param action action
     * @param exerciseId 练习id
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeHandleErrorOrder(String order, String action, Integer exerciseId, String token);

    /**
     * 获取通过的代码
     * @param exerciseId 练习id
     * @param type 获取操作的类型 0-首次通过的代码，1-上一次通过的代码
     * @return 统一返回
     */
    ResultDto<?> executeGetPastCode(Integer exerciseId, Integer type);

    /**
     * 获取练习的断点信息
     * @param exerciseId 练习id
     * @return 统一返回
     */
    ResultDto<?> executeGetBreakpoints(Integer exerciseId);

    /**
     * ?
     * @param exeInputFormat ?
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeExeInput(ExeInputFormat exeInputFormat, String token);

    /**
     * 执行终止程序输入
     * @param token token
     * @return 统一返回
     */
    ResultDto<?> executeInterruptInput(String token);
}
