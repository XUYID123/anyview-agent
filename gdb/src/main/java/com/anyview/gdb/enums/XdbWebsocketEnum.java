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
    runGroup("runGroup", "executeRunGroup"),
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
    changeBreakPoint("changeBreakPoint", "executeChangeBreakPoint"),

    /**
     * 以下对应LabCodeService中的方法
     */
    labCompile("lab-compile", "lab-executeCompile"),
    labRun("lab-run", "lab-executeRun"),
    labExeInput("lab-exeInput", "lab-executeExeInput"),
    labInterruptInput("lab-interruptInput", "lab-executeInterruptInput"),

    /**
     *  以下对应LabDebugService中的方法
     */
    labStart("lab-start", "lab-executeStartDebug"),
    labNextStep("lab-nextStep", "lab-executeNextStep"),
    labRestartDebug("lab-restartDebug", "lab-executeRestartDebug"),
    labSkipOut("lab-skipOut", "lab-executeSkipOut"),
    labQuitDebug("lab-quitDebug", "lab-executeQuitDebug"),
    labGetFollowVariate("lab-getFollowVariate", "lab-executeGetFollowVariate"),
    labSetWatchPoint("lab-setWatchPoint", "lab-executeSetWatchPoint"),
    labChangeBreakPoint("lab-changeBreakPoint", "lab-executeChangeBreakPoint");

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
    
    public static String getMethodByRequest(String request) {
        XdbWebsocketEnum[] values = values();

        for (XdbWebsocketEnum value : values) {
            if (value.getRequest().equals(request)) {
                return value.getMethod();
            }
        }
        return null;
    }
}
