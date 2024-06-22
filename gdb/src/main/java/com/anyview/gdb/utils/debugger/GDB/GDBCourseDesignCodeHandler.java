package com.anyview.gdb.utils.debugger.GDB;

import com.anyview.dto.ResultDto;
import com.anyview.gdb.utils.debugger.GDB.utils.Gdb;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.CompileFormat;
import com.anyview.gdb.utils.debugger.core.dto.SocketMsg;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CourseDesignCompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CourseDesignRunInfo;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @author: lintao
 * @date: 2024/5/12 14:16
 * @description:
 */
@Slf4j
public class GDBCourseDesignCodeHandler  extends CodeHandler {



    /**
     * gdb操作类
     */
    private Gdb gdb;
    /**
     * 未通过测试数据集
     */
    private Map<String, String> errorOrder = new HashMap<>();
    /**
     * 调试进程
     */
    private Process p_debug;
    /**
     * 运行进程
     */
    private Process p_run;
    /**
     * 编译线程
     */
    private Thread cmpThread;
    /**
     * 运行线程
     */
    private Thread runThread;
    /**
     * 调试线程
     */
    private Thread debugThread;
    /**
     * 输入线程
     */
    private Thread inputThread;
    /**
     * 前后端交互数据集
     */
    private AtomicReference<Data> data = new AtomicReference<>(new Data());


    public GDBCourseDesignCodeHandler(String id) {
        this.id = id;
        gdb = new Gdb(this.id);
        debugging = false;
        handlerLastUsedTimeStamp = System.currentTimeMillis();
    }

    public GDBCourseDesignCodeHandler(String id, Integer workType, Integer languageId) {
        this.id = id;
        this.workType = workType;
        this.languageId = languageId;
        gdb = new Gdb(this.id);
        debugging = false;
        handlerLastUsedTimeStamp = System.currentTimeMillis();
    }

    public GDBCourseDesignCodeHandler(String id, Long time) {
        this.id = id;
        gdb = new Gdb(this.id);
        debugging = false;
        handlerLastUsedTimeStamp = time;
    }

    public String getID() {
        return this.id;
    }

    @Override
    public long getHandlerLastUsedTimeStamp() {
        return handlerLastUsedTimeStamp;
    }




    @Override
    public String compileCourseDesignNew(CourseDesignCompileInfo compileFormat) {
        String fullName = compileFormat.getQuestionFullName();
        String path = CodeHandler.FILES_PATH + this.id + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        String cmpResult;
        boolean isTeacher = compileFormat.getIsTeacher();
        File filePath = new File(path);
        //比较题库文件更新时间与用户的编译文件时间，以确定是否需要更新用户的编译文件
        Date folderLastModified = new Date(filePath.lastModified());

        log.info("courseDesignId{}的用户关于课程设计题目{}的编译文件最新时间为: {}",
                compileFormat.getPid(), fullName, folderLastModified);

        Date questionLastUpdated = compileFormat.getQuestionLastUpdated();
        log.info("课程设计题目{}的文件最新时间为: {}", fullName, questionLastUpdated);
        // 删除文件，避免之前的编译文件残留
        cleanFiles();


        cmpResult = runCompileLab(compileFormat, compileFormat.getCodeInfos());
        return cmpResult;
    }



    @Override
    public ResultDto<?> executeRun(CourseDesignRunInfo runInfo) {


    }









    @Override
    public void interruptCompile() {

    }

    @Override
    public void interruptRun() {

    }

    @Override
    public SocketMsg<?> getFollowVariate(String name) {
        return null;
    }

    @Override
    public Data exeInput(String inputStr) {
        return null;
    }

    @Override
    public void interruptInput() {

    }

    @Override
    public void changeLastDebugDate(long timeStamp) {

    }

    @Override
    public void cleanAllResource() throws IOException {

    }

    @Override
    public boolean isHandlerOutDated() {
        return false;
    }

    @Override
    public boolean judgeDebugOutDatedAndReleaseDebug() {
        return false;
    }

    @Override
    public boolean isDebugging() {
        return false;
    }
}
