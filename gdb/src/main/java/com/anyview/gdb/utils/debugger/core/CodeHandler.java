package com.anyview.gdb.utils.debugger.core;

import com.anyview.gdb.utils.SpringUtil;
import com.anyview.gdb.utils.debugger.core.constants.XDBProperties;
import com.anyview.gdb.utils.debugger.core.dto.*;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.WatchPointInfo;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CourseDesignCompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.lab.BreakPointInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.DebugInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;
import com.anyview.gdb.utils.debugger.core.utils.Killer;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * 用于gdb pdb等的基类
 * @author
 */
@Slf4j
public abstract class CodeHandler {

    /** 题目文件路径 */
    public static final String FILES_PATH = "/var/my_anyview1/linux_any/";


    /** 课程设计题目的文件路径 系统自己的  学生的不放 **/
    public static final String COURSE_DESIGN_FILES_PATH = "/var/ltgdbtest/";


    /** CodeHandler唯一标识 */
    protected String id;

    public long getRandomSeed() {
        return randomSeed;
    }

    public Map<String, String> getErrorOrderMap() {
        return errorOrderMap;
    }

    /** 随机数种子 */
    protected long randomSeed = 0;
    /**
     * 作业类型
     * 0 原始性 即实验题
     * 1 Oj作业
     */
    protected int workType;
    /**
     * 语言类型
     */
    protected int languageId;
    /** 题目内容id */
    protected Integer eid;
    /**
     * 做题数据id
     */
    protected Long exerciseId;
    /** 用户名 */
    protected String username;
    /** 错误数据 */
    private Map<String, String> errorOrderMap=new HashMap<>();
    /** 题目名 */
    protected String questionName;
    /** 用户代码内容 */
    protected String studentCode;
    /**
     * 用户代码信息
     */
    protected List<CodingFileInfo> codingFileInfos;
    /** 调试时标识符 */
    protected boolean debugging;
    /** handler最近使用时间戳 */
    protected long handlerLastUsedTimeStamp;
    /** 最新编译时间 */
    protected long lastDebugDate;
    /** Handler最长存在时间 */
    protected final static long HANDLER_OUTDATED_TIMESTAMP = TimeUnit.MINUTES.toMillis(10);
    /** 调试线程最长存在时间 */
    protected final static long DEBUG_OUTDATED_TIMESTAMP = TimeUnit.MINUTES.toMillis(5);
    /** 进行编译、运行、调试等操作的上限时间 */
    protected final int sleepTime = SpringUtil.getBean(XDBProperties.class).GdbThreadSleepTime;


    protected static ExecutorService executorService = Executors.newCachedThreadPool(new ThreadFactoryBuilder()
            .setNameFormat("XDB-pool-thread-%d")
            .build());
    protected static ExecutorService executorService1 = Executors.newSingleThreadExecutor();



    public CodeHandler(){}

    /**
     * 开始编译
     *
     * @param compileFormat 编译数据结构
     * @return 编译结果
     */
    public String compile(CompileFormat compileFormat){
        throw new UnsupportedOperationException("compile");
    }

    public int getLanguageId() {
        return languageId;
    }

    public void setLanguageId(int languageId) {
        this.languageId = languageId;
    }

    /**
     * 开始编译
     *
     * @param compileInfo 编译数据结构
     * @return 编译结果
     */
    public String compileLab(CompileInfo compileInfo){
        throw new UnsupportedOperationException("compileLab");
    }

    /**
     * 开始编译
     *
     * @param compileInfo 编译数据结构
     * @return 编译结果
     */
    public String compileCourseDesign(CompileInfo compileInfo){
        throw new UnsupportedOperationException("compileCourseDesign");
    }
    /**
     * 开始编译
     *
     * @param compileInfo 编译数据结构
     * @return 编译结果
     */
    public String compileCourseDesignNew(CourseDesignCompileInfo compileInfo){
        throw new UnsupportedOperationException("compileCourseDesign");
    }

    /**
     * 中断编译
     */
    public abstract void interruptCompile();

    /**
     * 开始成组运行
     * @param runFormat 运行数据结构
     * @return 运行结果
     */
    public Data runGroup(RunFormat runFormat){
        throw new UnsupportedOperationException("runGroup");
    }

    /**
     * 开始运行
     * @param runInfo 运行数据
     * @return gdb中运行和调试的结果
     */
    public Data runLab(RunInfo runInfo){
        throw new UnsupportedOperationException("runLab");
    }

    /**
     * 开始运行
     * @param runInfo 运行数据
     * @return gdb中运行和调试的结果
     */
    public Data runCourseDesign(RunInfo runInfo){
        throw new UnsupportedOperationException("runCourseDesign");
    }


    /**
     * 中断运行
     */
    public abstract void interruptRun();

    /**
     * 开始调试
     *
     * @param debugFormat 调试数据结构
     * @param visualData  变量可视化数据表
     * @param watchPoints 观察点
     * @return 运行后的Data信息
     */
    public Data startDebug(DebugFormat debugFormat, List<VisualData> visualData, List<String> watchPoints){
        throw new UnsupportedOperationException("startDebug");
    }

    /**
     * 开始调试
     *
     * @param debugInfo 调试数据结构
     * @param visualData  变量可视化数据表
     * @param watchPoints 观察点
     * @return 运行后的Data信息
     */
    public Data startDebugLab(DebugInfo debugInfo, List<VisualData> visualData, List<String> watchPoints){
        throw new UnsupportedOperationException("startDebugLab");
    }

    /**
     * 开始调试
     *
     * @param debugInfo 调试数据结构
     * @param visualData  变量可视化数据表
     * @param watchPoints 观察点
     * @return 运行后的Data信息
     */
    public Data startDebugCourseDesign(DebugInfo debugInfo, List<VisualData> visualData, List<String> watchPoints){
        throw new UnsupportedOperationException("startDebugCourseDesign");
    }

    /**
     * 调试——下一步
     *
     * @param cmd next\step\continue
     * @return 运行后的Data信息
     */
    public Data nextStepOj(String cmd){
        throw new UnsupportedOperationException("nextStepOj");
    }

    /**
     * 调试——下一步
     *
     * @param cmd next\step\continue
     * @return 运行后的Data信息
     */
    public Data nextStepLab(String cmd){
        throw new UnsupportedOperationException("nextStepLab");
    }

    /**
     * 调试——下一步
     *
     * @param cmd next\step\continue
     * @return 运行后的Data信息
     */
    public Data nextStepCourseDesign(String cmd){
        throw new UnsupportedOperationException("nextStepCourseDesign");
    }


    /**
     * 跳出当前函数
     * @return Data
     */
    public Data skipOutOj(){
        throw new UnsupportedOperationException("skipOutOj");
    }

    /**
     * 跳出当前函数
     * @return Data
     */
    public Data skipOutLab(){
        throw new UnsupportedOperationException("skipOutOjLab");
    }

    /**
     * 跳出当前函数
     * @return Data
     */
    public Data skipOutCourseDesign(){
        throw new UnsupportedOperationException("skipOutCourseDesign");
    }


    /**
     * 重新开启调试
     * @return
     */
    public Data restartDebugOj(){
        throw new UnsupportedOperationException("restartDebugOj");
    }

    /**
     * 重新开启调试
     * @return
     */
    public Data restartDebugLab(){
        throw new UnsupportedOperationException("restartDebugLab");
    }

    /**
     * 重新开启调试
     * @return
     */
    public Data restartDebugCourseDesign(){
        throw new UnsupportedOperationException("restartDebugCourseDesign");
    }


    /**
     * 退出调试
     *
     * @return 运行后的Data信息
     */
    public Data quitDebugOj(){
        throw new UnsupportedOperationException("quitDebugOj");
    }

    /**
     * 退出调试
     *
     * @return 运行后的Data信息
     */
    public Data quitDebugLab(){
        throw new UnsupportedOperationException("quitDebugLab");
    }

    /**
     * 退出调试
     *
     * @return 运行后的Data信息
     */
    public Data quitDebugCourseDesign(){
        throw new UnsupportedOperationException("quitDebugCourseDesign");
    }

    /**
     * 修改断点信息
     *
     * @param breakPointOrWatchpointFormat 断点数据结构
     * @return Socket信息
     */
    public SocketMsg<?> changeBreakPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat){
        throw new UnsupportedOperationException("changeBreakPoint");
    }

    /**
     * 修改断点信息
     *
     * @param breakPointInfo 断点信息
     * @return Socket信息
     */
    public SocketMsg<?> changeBreakPointLab(BreakPointInfo breakPointInfo){
        throw new UnsupportedOperationException("changeBreakPointLab");
    }

    /**
     * 修改断点信息
     *
     * @param breakPointInfo 断点信息
     * @return Socket信息
     */
    public SocketMsg<?> changeBreakPointCourseDesign(BreakPointInfo breakPointInfo){
        throw new UnsupportedOperationException("changeBreakPointCourseDesign");
    }

    /**
     * 设定观察点给gdb，将设定完后返回的信息保存到SocketMsg并返回
     *
     * @param breakPointOrWatchpointFormat 断点或观察点信息
     * @return Socket信息
     */
    public SocketMsg<Map<String, Object>> setWatchPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat){
        throw new UnsupportedOperationException("setWatchPoint");
    }

    /**
     * 设定观察点给gdb，将设定完后返回的信息保存到SocketMsg并返回
     *
     * @param watchPointInfo 观察点信息
     * @return Socket信息
     */
    public SocketMsg<Map<String, Object>> setWatchPointLab(WatchPointInfo watchPointInfo){
        throw new UnsupportedOperationException("setWatchPointLab");
    }

    /**
     * 设定观察点给gdb，将设定完后返回的信息保存到SocketMsg并返回
     *
     * @param watchPointInfo 观察点信息
     * @return Socket信息
     */
    public SocketMsg<Map<String, Object>> setWatchPointCourseDesign(WatchPointInfo watchPointInfo){
        throw new UnsupportedOperationException("setWatchPointCourseDesign");
    }


    /**
     * 获取进程中指定变量的信息，返回给前端
     *
     * @param name 要查询的变量名
     * @return Socket信息
     */
    public abstract SocketMsg<?> getFollowVariate(String name);


    // todo 需要分离
    /**
     * 设置随机数种子和未通过测试数据
     *
     * @param randomSeed 随机数种子
     * @param errorOrder 未通过测试数据
     */
    public void setRandomSeedAndErrorOrder(long randomSeed, Map<String, String> errorOrder){
        throw new UnsupportedOperationException();
    }

    // TODO需要分离
    /**
     * 设置随机数种子和未通过测试数据
     *
     * @param data 携带随机数种子和未通过测试数据的Data
     */
    public void setRandomSeedAndErrorOrder(Data data){
        throw new UnsupportedOperationException("setRandomSeedAndErrorOrder");
    }

    // TODO 需要分离
    /**
     * 清除随机数种子和未通过测试数据
     */
    public void clearRandomSeedAndErrorOrder(){
        throw new UnsupportedOperationException("clearRandomSeedAndErrorOrder");
    }

    // TODO 需要分离
    /**
     * @param order 测试数据
     * @param action 操作类型
     * @param errorOrder 错误测试数据
     * @return 操作后的错误数据
     */
    public Map<String, String> handleErrorOrder(String order, String action, Map<String, String> errorOrder){
        throw new UnsupportedOperationException();
    }

    /**
     * 处理用户输入
     *
     * @param inputStr 用户输入的字符串
     * @return 处理完成后的Data
     */
    public abstract Data exeInput(String inputStr);

    /**
     * 中断输入线程
     */
    public abstract void interruptInput();

    /**
     * 修改最后编译时间戳
     *
     * @param timeStamp 用于修改的时间戳
     */
    public abstract void changeLastDebugDate(long timeStamp);

    /**
     * 删除指定用户的题目文件目录
     */
    public void cleanFiles() {
        log.info("正在清除[{}]文件和数据", id);
        //删除该用户文件
        String path = FILES_PATH + id + "/";
        File filePath = new File(path);
        try {
            FileUtils.deleteDirectory(filePath);
        } catch (IOException e) {
            log.error("文件删除[{}]失败:", filePath.getName());
            log.error("ERROR FOUND:", e);
        }
        Killer.KILLER_THREAD_POOL.submit(new Killer(id));
        log.info("清除[{}]文件和数据完毕", id);
    }

    /**
     * 清除所有占用的资源
     */
    public abstract void cleanAllResource() throws IOException;

    /**
     * 确认Handler运行是否超时
     *
     * @return 超时返回true，反之为false
     */
    public abstract boolean isHandlerOutDated();

    /**
     * 确认编译是否超时，超时则释放编译资源
     *
     * @return 超时返回true，反之为false
     */
    public abstract boolean judgeDebugOutDatedAndReleaseDebug();

    /**
     * 确认Handler是否处于编译状态
     *
     * @return 处于编译状态返回true，反之为false
     */
    public abstract boolean isDebugging();

    /**
     * 清除linux_any中原有文件（用于重启使用）
     */
    public static void cleanAllFiles() {
        log.info("正在清除所有用户题目文件和数据");
        File filePath = new File(FILES_PATH);
        try {
            FileUtils.deleteDirectory(filePath);
        } catch (IOException e) {
            log.error("文件删除[{}]失败:", filePath.getName());
            log.error("ERROR FOUND:", e);
        }
        log.info("清除所有用户题目文件和数据完毕");
    }

    public long getHandlerLastUsedTimeStamp() {
        return handlerLastUsedTimeStamp;
    }

    public void setRandom(long randomSeed, Map<String, String> errorOrder) {
        this.randomSeed=randomSeed;
        errorOrder.remove("0");
        this.errorOrderMap=errorOrder;
    }

    public void setUsername(String username){
        this.username = username;
    }

    public int getWorkType(){
        return this.workType;
    }

    public void setWorkType(int workType){
        this.workType = workType;
    }

    public void setHandlerLastUsedTimeStamp(long handlerLastUsedTimeStamp){
        this.handlerLastUsedTimeStamp = handlerLastUsedTimeStamp;
    }

    public long getHandlerOutdatedTimestamp(){
        return this.handlerLastUsedTimeStamp;
    }

    public String getId() {
        return id;
    }
}
