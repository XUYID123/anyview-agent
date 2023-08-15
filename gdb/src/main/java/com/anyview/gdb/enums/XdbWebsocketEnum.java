package com.anyview.gdb.enums;

/**
 * @author kyr
 * @date 2023/5/12
 */
public enum XdbWebsocketEnum {

    // 心跳
    ping("ping", null),
    // 初始化CodeHandle
    init("init", "executeInitDebugger"),
    // 清除资源
    release("release", null),

    /**
     * 以下对应codeService中的方法
     */
    compile("compile", "executeCompile"),
    // runGroup是OJ题的接口
    runGroup("runGroup", "executeRunGroup"),
    // run是实验题的接口
    run("run", "executeRun"),
    exeInput("exeInput", "executeExeInput"),
    interruptInput("interruptInput", "executeInterruptInput"),

    /**
     *  以下对应debugService中的方法
     */
    start("start", "executeStartDebug"),
    nextStep("nextStep", "executeNextStep"),
    restartDebug("restartDebug", "executeRestartDebug"),
    skipOut("skipOut", "executeSkipOut"),
    quitDebug("quitDebug", "executeQuitDebug"),
    getFollowVariate("getFollowVariate", "executeGetFollowVariate"),
    setWatchPoint("setWatchPoint", "executeSetWatchPoint"),
    changeBreakPoint("changeBreakPoint", "executeChangeBreakPoint");

    private final String request;
    private final String method;
    XdbWebsocketEnum(String request, String method) {
        this.request = request;
        this.method = method;
    }

    public String getRequest() {
        return request;
    }

    public String getMethod() {
        return method;
    }


}
