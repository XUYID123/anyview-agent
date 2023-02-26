package com.anyview.gdb.utils.debugger.GDB;

import com.alibaba.fastjson.JSON;
import com.anyview.gdb.utils.debugger.GDB.utils.GdbLab;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.SocketMsg;
import com.anyview.gdb.utils.debugger.core.dto.VisualData;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.PointChangeInfo;
import com.anyview.gdb.utils.debugger.core.dto.codeData.WatchPointInfo;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.AnalLocal;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.lab.BreakPointInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.DebugInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;
import com.anyview.gdb.utils.debugger.core.enums.SocketMsgEnum;
import com.anyview.gdb.utils.debugger.core.utils.Killer;
import com.anyview.gdb.utils.debugger.core.utils.XMLUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.dom4j.DocumentException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import static com.anyview.gdb.utils.debugger.GDB.constant.FileSuffixConstants.*;
import static com.anyview.gdb.utils.debugger.core.constants.PointOperateConstant.ADD;
import static com.anyview.gdb.utils.debugger.core.constants.PointOperateConstant.DEL;

/**
 * @author ojj
 */
@Slf4j
public class GdbLabCodeHandler extends CodeHandler {

    /** gdb操作类 */
    private GdbLab gdb;
    /** 调试进程 */
    private Process p_debug;
    /** 运行进程 */
    private Process p_run;
    /** 编译线程 */
    private Thread cmpThread;
    /** 运行线程 */
    private Thread runThread;
    /** 调试线程 */
    private Thread debugThread;
    /** 输入线程 */
    private Thread inputThread;
    /** 前后端交互数据集 */
    private AtomicReference<Data> data = new AtomicReference<>(new Data());

    public GdbLabCodeHandler(String id) {
        this.id = id;
        gdb = new GdbLab(this.id);
        debugging = false;
        handlerLastUsedTimeStamp = System.currentTimeMillis();
    }

    public GdbLabCodeHandler(String id, Integer workType){
        this.id = id;
        this.workType = workType;
        gdb = new GdbLab(this.id);
        debugging = false;
        handlerLastUsedTimeStamp = System.currentTimeMillis();
    }

    public GdbLabCodeHandler(String id, Long time) {
        this.id = id;
        gdb = new GdbLab(this.id);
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

    public String runCompileLab(CompileInfo compileInfo, String questionContent) {
        log.info("eID为{}用户开始调用预编译方法", compileInfo.getLabExerciseId());
        String fullName = compileInfo.getQuestionFullName();
        String path = FILES_PATH + id + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        Map<String, String> files;
        File filePath = new File(path);
        if (!filePath.exists()) {
            if(!filePath.mkdirs()){
                log.info("创建EXE文件失败");
            }
        }

        //下面这个循环相当于复制这道题目的所有文件到用户对应eid的文件夹里面去。
        try {
            //把econtent转化成一个个文件，包括tool.o，std.o等文件
            files = XMLUtil.getFiles(questionContent);
            log.info("从数据库中获取题目文件: {}", files.keySet());
            for (String fileName : files.keySet()) {
                // 找到所有以.o为结尾的文件，用gdb来编译，生成本道题目的Dx.exe文件
                // 实验题只需要.o
                if (fileName.endsWith(O)) {
                    //获取当前.o文件的内容
                    String fileContent = files.get(fileName);
                    byte[] bytes = JSON.toJavaObject(JSON.parseArray(fileContent), byte[].class);
                    //往目标路径写入当前这个文件
                    Files.write(Paths.get(path + fileName), bytes);
                }
            }
        } catch (DocumentException | IOException e) {
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.error("Compile Exception: {}", errors);
            return "编译失败：创建文件/线程失败!<br>";
        }
        log.info("eID为{}用户结束调用预编译方法", compileInfo.getLabExerciseId());
        return runCompileLab(compileInfo);
    }

    public String runCompileLab(CompileInfo compileInfo) {
        //原子操作
        log.info("labExerciseId为{}用户开始调用编译方法", compileInfo.getLabExerciseId());
        AtomicReference<String> cmpResult = new AtomicReference<>("");
        String fullName = compileInfo.getQuestionFullName();
        String path = FILES_PATH + id + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        List<CodingFileInfo> answerCodeInfos = compileInfo.getCodeInfos();
        // 设置当前运行的所有文件名
        setCurrentFileNamesOfGdb(answerCodeInfos);
        this.codingFileInfos = answerCodeInfos;
        questionName = compileInfo.getQuestionFullName();
        //计时线程，在sleepTime时间过后若编译线程cmpThread还在超时运行，则中止编译线程
        Thread timer = new Thread(() -> {
            try {
                //设定编译时间上限
                Thread.sleep(sleepTime);
            } catch (InterruptedException e) {
                StringWriter errors = new StringWriter();
                e.printStackTrace(new PrintWriter(errors));
                log.info("TimerThread计时器 睡眠被中断: {}", errors);
                return;
            }
            catch (Exception e) {
                StringWriter errors = new StringWriter();
                e.printStackTrace(new PrintWriter(errors));
                log.info("TimerThread RuntimeException: {}", errors);
                return;
            }
            if (cmpThread != null && cmpThread.isAlive()) {
                cmpThread.interrupt();
                cmpResult.set("编译失败：超时!<br>");
            }
        });
        cmpThread = new Thread(() -> {
            try {
                // 遍历代码 往当前用户对应这道题的文件夹中的Stu.cpp写入用户自己的答案
                for (CodingFileInfo answerCodeInfo : answerCodeInfos) {
                    String codeContent = answerCodeInfo.getCodeContent();
                    if(!answerCodeInfo.getPath().endsWith(CPP) && !answerCodeInfo.getPath().endsWith(H)){
                        continue;
                    }
                    if (StringUtils.isEmpty(codeContent)) {
                        cmpResult.set("编译失败：编译内容为空!<br>");
                        return;
                    }
                    //学生答案要加回车符
                    if (!codeContent.endsWith("\n")) {
                        answerCodeInfo.setCodeContent(codeContent + "\n");
                    }
                    Files.write(Paths.get(path + answerCodeInfo.getPath()), codeContent.getBytes());
                }
                File dir = new File(path);
                List<String> cmdList = new ArrayList<>();
                //cmdList是用于gdb命令拼接
                cmdList.add("g++");
                for (File file : dir.listFiles()) {
                    String fileName = file.getName();
                    //编译所有.o文件和.cpp文件
                    if (fileName.endsWith(O) || fileName.endsWith(CPP)) {
                        cmdList.add(fileName);
                    }
                }
                cmdList.add("-std=c++11");
                cmdList.add("-O0");
                cmdList.add("-w");
                cmdList.add("-g");
                cmdList.add("-o");
                cmdList.add("Dx");

                ProcessBuilder processBuilder = new ProcessBuilder(cmdList);
                //设置这个process的工作环境
                processBuilder.directory(dir);
                Process process = processBuilder.start();
                //获取执行完命令后的输出流
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()));
                List<String> lines = new ArrayList<>();

                String line;
                while ((line = reader.readLine()) != null) {
                    lines.add(line);
                }

                //对gdb编译结果的处理。具体规则可以自己去服务器手动运行gdb观察输出，对照着看。
                StringBuilder sb = new StringBuilder();
                for (String l : lines) {
                    StringBuilder lsb = new StringBuilder(l);
                    int index;
                    if ((index = lsb.indexOf("In function")) != -1) {
                        int pathInfoEndIndex = lsb.indexOf(":");
                        lsb.insert(pathInfoEndIndex,"</i>");
                        lsb.insert(0,"<i;psbn&class=\"path\">");
                    }
                    if (lsb.indexOf("error:") != -1) {
                        int pathInfoEndIndex = lsb.indexOf(":");
                        lsb.insert(pathInfoEndIndex,"</i>");
                        lsb.insert(0,"<i;psbn&class=\"path\">");
                        lsb.insert(0,"<i;psbn&class=\"el-icon-error\"></i>");
                    } else if (l.contains("note:")) {
                        lsb.insert(0,"<i;psbn&class=\"el-icon-info\"></i>");
                    }
                    sb.append(lsb).append("\n");
                }

                process.destroyForcibly();
                reader.close();

                //判断编译是否出错
                String result = sb.toString();
                String gets = "warning: the `gets' function is dangerous and should not be used.";
                if (result.contains(gets) || result.contains("error:")) {
                    result = "编译失败\n" + result.replace(gets, "error" + gets.substring(7));
                } else {
                    result = "编译成功\n" + result;
                }
                //这是返回前端格式转换的过程
                result = result.replace(" ", "&nbsp;")
                        .replace("\t", "&nbsp;&nbsp;")
                        .replace("^", "^\n")
                        .replace("~\n", "")
                        .replace("~", "")
                        .replace("\n", "<br>")
                        .replace(";psbn&", " ");

                cmpResult.set(result);
                if (timer.isAlive()) {
                    timer.interrupt();
                }
            } catch (IOException e) {
                //e.printStackTrace();
                StringWriter errors = new StringWriter();
                e.printStackTrace(new PrintWriter(errors));
                log.error("CompileThread Exception: {}", errors);
                cmpResult.set("编译失败：创建文件/线程失败!<br>");
            }
        });

        cmpThread.start();
        timer.start();
        try {
            timer.join();
            cmpThread.join();
        } catch (InterruptedException e) {
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.warn("CompileThread Exception: {}", errors);
            return "编译中断!<br>";
        }
        log.info("labExerciseId为{}用户结束调用编译方法", compileInfo.getLabExerciseId());
        return cmpResult.get();
    }

    @Override
    public void interruptCompile() {
        if (cmpThread != null && cmpThread.isAlive()) {
            cmpThread.interrupt();
        }
    }

    @Override
    public Data runLab(RunInfo runInfo) {
        log.info("eID为{}用户开始调用运行方法", runInfo.getLabExerciseId());
        AtomicReference<Data> data = new AtomicReference<>(new Data());
        String fullName = runInfo.getQuestionFullName();
        String path = FILES_PATH + id + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        File exeFile = new File(path + "/Dx");

        //如果上一个调试进程或者运行进程还没结束，这边要强制结束，以防对本次运行造成影响。
        if (p_debug != null && p_debug.isAlive()) {
            p_debug.destroy();
        }
        if (p_run != null && p_run.isAlive()) {
            p_run.destroy();
        }
        // 设置当前运行的我所有文件名
        setCurrentFileNamesOfGdb(runInfo.getCodeInfos());
        if (exeFile.exists()) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    //防止执行超时
                    if (runThread != null && runThread.isAlive()) {
                        kill();
                        runThread.interrupt();
                        Thread.sleep(300);
                        data.set(gdb.getData());
                        data.get().setEnd(true);
                        data.get().setException("程序执行超时!<br>请重试");
                        gdb.quit();
                    }
                } catch (InterruptedException | IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.info("TimerThread Exception: {}", errors);
                }
            });

            runThread = new Thread(() -> {
                try {
                    List<String> watchPoints = new ArrayList<>();
                    // gdb start
                    data.set(gdb.startLab(null, path, "Run", null, watchPoints));
                    if (data.get().getException().contains("please check your code")) {
                        data.get().setException(data.get().getException().replace("please check your code", ""));
                    }
                    if (timer.isAlive()) {
                        timer.interrupt();
                    }
                } catch (IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.error("RunThread Exception: {}", errors);
                }
            });

            // 启动线程
            try {
                runThread.start();
                timer.start();
                timer.join();
                runThread.join();
            } catch (InterruptedException e) {
                if (runThread.isInterrupted()) {
                    data.set(gdb.getData());
                    data.get().setException("运行中断!<br>");
                }
            } finally {
                checkData(data);
            }

        } else {
            data.get().setException("未找到可执行程序!<br>");
        }

        data.get().replaceOutput(formatOutput(data.get()));
        p_run = data.get().getP();
        log.info("eID为{}用户结束调用运行方法", runInfo.getLabExerciseId());
        return data.get();
    }

    @Override
    public String compileLab(CompileInfo compileInfo) {
        String fullName = compileInfo.getQuestionFullName();
        String path = CodeHandler.FILES_PATH + this.id + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        String cmpResult;
        boolean isTeacher = compileInfo.getIsTeacher();
        File filePath = new File(path);
        //比较题库文件更新时间与用户的编译文件时间，以确定是否需要更新用户的编译文件
        Date folderLastModified = new Date(filePath.lastModified());
        log.info("labExerciseId{}的用户关于实验题{}的编译文件最新时间为: {}", compileInfo.getLabExerciseId(), fullName, folderLastModified);
        Date questionLastUpdated = compileInfo.getQuestionLastUpdated();
        log.info("题目{}的文件最新时间为: {}", fullName, questionLastUpdated);
        // 删除文件，避免之前的编译文件残留
        cleanFiles();
        cmpResult = runCompileLab(compileInfo, compileInfo.getContent());
        return cmpResult;
    }

    @Override
    public Data startDebugLab(DebugInfo debugInfo, List<VisualData> visualData, List<String> watchPoints) {
        AtomicReference<Data> data = new AtomicReference<>(new Data());
        List<CodingFileInfo> breakPointInfo = debugInfo.getBreakPointInfo();
        String fullName = debugInfo.getQuestionFullName();
        String path = FILES_PATH + id + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        File exeFile = new File(path + "/Dx");

        if (p_debug != null && p_debug.isAlive()) {
            p_debug.destroy();
        }
        if (p_run != null && p_run.isAlive()) {
            p_run.destroy();
        }
        // 设置当前运行的我所有文件名
        setCurrentFileNamesOfGdb(debugInfo.getBreakPointInfo());

        if (exeFile.exists()) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    if (debugThread != null && debugThread.isAlive()) {
                        kill();
                        debugThread.interrupt();
                        Thread.sleep(300);
                        data.set(gdb.getData());
                        data.get().setException("程序执行超时!");
                        data.get().setEnd(true);
                        gdb.quit();
                    }
                } catch (InterruptedException | IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.info("TimerThread Exception: {}", errors);
                }
            });
            debugThread = new Thread(() -> {
                try {
                    debugging = true;
                    changeLastDebugDate(System.currentTimeMillis());
                    data.set(gdb.startLab(formatCodeFileInfoToMapAndFilterEmptyBreakPointFile(debugInfo.getBreakPointInfo()), path, "Debug", visualData, watchPoints));
                    if (timer.isAlive()) {
                        timer.interrupt();
                    }

                } catch (IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.error("DebugThread Exception: {}", errors);
                }
            });
            try {
                debugThread.start();
                timer.start();
                timer.join();
                debugThread.join();
            } catch (InterruptedException e) {
                if (debugThread.isInterrupted()) {
                    p_debug.destroy();
                    data.set(gdb.getData());
                    data.get().setException("调试中断！<br>");
                }
            } finally {
                checkData(data);
            }

        } else {
            data.get().setException("未找到可执行程序！<br>");
        }

        //formatOutput是对GDB的输出格式进行微调，以适应前端的显示要求
        data.get().replaceOutput(formatOutput(data.get()));
        p_debug = data.get().getP();
        debugging = false;
        return data.get();
    }

    /**
     * 转换断点格式
     * @param codingFileInfos 代码信息
     * @return Map格式
     */
    private Map<String, List<String>> formatCodeFileInfoToMapAndFilterEmptyBreakPointFile(List<CodingFileInfo> codingFileInfos){
        Map<String, List<String>> fileNameToBreakPoints = new HashMap<>();
        for (CodingFileInfo codingFileInfo : codingFileInfos) {
            if(StringUtils.isEmpty(codingFileInfo.getBreakPoints())){
                continue;
            }
            List<String> breakPoints = new ArrayList<>();
            //前端传过来的断点是以，为分隔符的字符串，所以此处需要对断点进行切割
            String[] bps = codingFileInfo.getBreakPoints().split(",");
            for (String b : bps) {
                b = b.trim();
                if (!"".equals(b)) {
                    breakPoints.add(b);
                }
            }
            fileNameToBreakPoints.put(codingFileInfo.getPath(), breakPoints);
        }
        return fileNameToBreakPoints;
    }

    @Override
    public void interruptRun() {
        gdb.gdbReader.setInterrupted(true);
        if (runThread != null && runThread.isAlive()) {
            runThread.interrupt();
        }
        kill();
        try {
            gdb.quit();
        } catch (IOException e) {
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.warn("GDB Exception: {}", errors);
        }
    }

    @Override
    public Data nextStepLab(String cmd) {

        AtomicReference<Data> data = new AtomicReference<>(new Data());

        if (p_debug != null && p_debug.isAlive()) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    if (debugThread != null && debugThread.isAlive()) {
                        kill();
                        debugThread.interrupt();
                        Thread.sleep(300);
                        data.set(gdb.getData());
                        data.get().setException("程序执行超时!");
                        data.get().setEnd(true);
                        gdb.quit();
                    }
                } catch (InterruptedException | IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.info("TimerThread Exception: {}", errors);
                }
            });

            debugThread = new Thread(() -> {
                try {
                    data.set(gdb.nextStep(cmd));
                    if (timer.isAlive()) {
                        timer.interrupt();
                    }
                } catch (IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.error("DebugThread Exception: {}", errors);
                }
            });

            try {
                debugThread.start();
                timer.start();
                timer.join();
                debugThread.join();
            } catch (InterruptedException e) {
                if (debugThread.isInterrupted()) {
                    data.set(gdb.getData());
                    data.get().setException("调试中断！<br>");
                }
            } finally {
                checkData(data);
            }

        } else {
            data.get().setException("调试进程异常中断！<br>");
        }

        data.get().replaceOutput(formatOutput(data.get()));
        p_debug = data.get().getP();
        return data.get();
    }

    @Override
    public Data skipOutLab(){
        AtomicReference<Data> data = new AtomicReference<>(new Data());

        if (p_debug != null && p_debug.isAlive()) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    if (debugThread != null && debugThread.isAlive()) {
                        kill();
                        debugThread.interrupt();
                        Thread.sleep(300);
                        data.set(gdb.getData());
                        data.get().setException("程序执行超时!");
                        data.get().setEnd(true);
                        gdb.quit();
                    }
                } catch (InterruptedException | IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.info("TimerThread Exception: {}", errors);
                }
            });

            debugThread = new Thread(() -> {
                try {
                    data.set(gdb.skipOut());
                    if (timer.isAlive()) {
                        timer.interrupt();
                    }
                } catch (IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.error("DebugThread Exception: {}", errors);
                }
            });

            try {
                debugThread.start();
                timer.start();
                timer.join();
                debugThread.join();
            } catch (InterruptedException e) {
                if (debugThread.isInterrupted()) {
                    data.set(gdb.getData());
                    data.get().setException("调试中断！<br>");
                }
            } finally {
                checkData(data);
            }

        } else {
            data.get().setException("调试进程异常中断！<br>");
        }

        data.get().replaceOutput(formatOutput(data.get()));
        p_debug = data.get().getP();
        return data.get();
    }

    @Override
    public Data restartDebugLab(){

        AtomicReference<Data> data = new AtomicReference<>(new Data());

        if (p_debug != null && p_debug.isAlive()) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    if (debugThread != null && debugThread.isAlive()) {
                        kill();
                        debugThread.interrupt();
                        Thread.sleep(300);
                        data.set(gdb.getData());
                        data.get().setException("程序执行超时!");
                        data.get().setEnd(true);
                        gdb.quit();
                    }
                } catch (InterruptedException | IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.info("TimerThread Exception: {}", errors);
                }
            });

            debugThread = new Thread(() -> {
                try {
                    data.set(gdb.restartDebug());
                    if (timer.isAlive()) {
                        timer.interrupt();
                    }
                } catch (IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.error("DebugThread Exception: {}", errors);
                }
            });

            try {
                debugThread.start();
                timer.start();
                timer.join();
                debugThread.join();
            } catch (InterruptedException e) {
                if (debugThread.isInterrupted()) {
                    data.set(gdb.getData());
                    data.get().setException("调试中断！<br>");
                }
            } finally {
                checkData(data);
            }

        } else {
            data.get().setException("调试进程异常中断！<br>");
        }

        data.get().replaceOutput(formatOutput(data.get()));
        p_debug = data.get().getP();
        return data.get();
    }

    @Override
    public Data quitDebugLab() {
        Data data = new Data();
        gdb.gdbReader.setInterrupted(true);
        try {
            // 重置调试时间
            changeLastDebugDate(0);
            if (debugThread.isAlive()) {
                kill();
                debugThread.interrupt();
            }
            data = gdb.end();
        } catch (Exception e) {
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.warn("QuitDebug() Exception: {}", errors);
        }
        debugging = false;
        return data;
    }

    @Override
    public Data exeInput(String inputStr) {
        data = new AtomicReference<>(new Data());

        if ((p_run != null && p_run.isAlive()) || (p_debug != null && p_debug.isAlive())) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    if (inputThread != null && inputThread.isAlive()) {
                        kill();
                        inputThread.interrupt();
                        Thread.sleep(300);
                        data.set(gdb.getData());
                        data.get().setException("程序执行超时!");
                        data.get().setEnd(true);
                        gdb.quit();
                    }
                } catch (InterruptedException | IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.info("TimerThread Exception: {}", errors);
                }
            });

            inputThread = new Thread(() -> {
                try {
                    data.set(gdb.exeInput(inputStr));
                    if (timer.isAlive()) {
                        timer.interrupt();
                    }
                } catch (IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.error("InputThread Exception: {}", errors);
                }
            });

            try {
                inputThread.start();
                timer.start();
                timer.join();
                inputThread.join();
            } catch (InterruptedException e) {
                StringWriter errors = new StringWriter();
                e.printStackTrace(new PrintWriter(errors));
                log.warn("exeInput Exception: {}", errors);
            } finally {
                checkData(data);
            }

        } else {
            data.get().setException("程序异常终止!");
        }

        data.get().replaceOutput(formatOutput(data.get()));
        if (p_debug != null && p_debug.isAlive()) {
            p_debug = data.get().getP();
        } else if (p_run != null && p_run.isAlive()) {
            p_run = data.get().getP();
        }
        return data.get();
    }


    @Override
    public void interruptInput() {
        gdb.gdbReader.setInterrupted(true);
        if (inputThread != null && inputThread.isAlive()) {
            inputThread.interrupt();
        }
        kill();
        try {
            gdb.quit();
        } catch (IOException e) {
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.warn("GDB Exception: {}", errors);
        }
    }

    @Override
    public void changeLastDebugDate(long timeStamp) {
        lastDebugDate = timeStamp;
    }

    @Override
    public boolean isHandlerOutDated() {
        /*String path = FILES_PATH + userToken;
            cleanFiles(path);*/
        return System.currentTimeMillis() - handlerLastUsedTimeStamp >= HANDLER_OUTDATED_TIMESTAMP;
    }

    @Override
    public boolean judgeDebugOutDatedAndReleaseDebug() {
        // lastDebugDate为long初始值(0)时 说明未开启过调试
        if(lastDebugDate == 0) {
            return false;
        }
        if(System.currentTimeMillis() - lastDebugDate >= DEBUG_OUTDATED_TIMESTAMP) {
            quitDebugLab();
            return true;
        }
        return false;
    }

    @Override
    public boolean isDebugging() {
        return debugging;
    }

    @Override
    public SocketMsg<?> changeBreakPointLab(BreakPointInfo breakPointInfo) {
        SocketMsg<Data> socketRes = new SocketMsg<>(SocketMsgEnum.ChangeBPRes.getType());

        if (p_debug != null && p_debug.isAlive()) {
            try {
                gdb.changeBreakPoints(formatAddOrDelPointInfoToMap(breakPointInfo.getPointInfo(),ADD), ADD);
                gdb.changeBreakPoints(formatAddOrDelPointInfoToMap(breakPointInfo.getPointInfo(),DEL), DEL);
            } catch (IOException e) {
                //e.printStackTrace();
                StringWriter errors = new StringWriter();
                e.printStackTrace(new PrintWriter(errors));
                log.warn("ChangeBp Exception: {}", errors);
            }
        }

        return socketRes;
    }

    /**
     * 转换断点格式
     * @param pointChangeInfos 代码信息
     * @return Map格式
     */
    private Map<String, List<String>> formatAddOrDelPointInfoToMap(List<PointChangeInfo> pointChangeInfos,String action){
        Map<String, List<String>> fileNameToBreakPoints = new HashMap<>();
        for (PointChangeInfo pointChangeInfo : pointChangeInfos) {
            List<String> breakPoints = new ArrayList<>();
            //前端传过来的断点是以，为分隔符的字符串，所以此处需要对断点进行切割
            String[] bps;
            if(action.equals(ADD)) {
                bps = pointChangeInfo.getAddPoints().split(",");
            }
            else if(action.equals(DEL)) {
                bps = pointChangeInfo.getDelPoints().split(",");
            }
            else {
                return fileNameToBreakPoints;
            }
            for (String b : bps) {
                b = b.trim();
                if (!"".equals(b)) {
                    breakPoints.add(b);
                }
            }
            fileNameToBreakPoints.put(pointChangeInfo.getPath(), breakPoints);
        }
        return fileNameToBreakPoints;
    }


    @Override
    public SocketMsg<Map<String, Object>> setWatchPointLab(WatchPointInfo watchPointInfo) {
        SocketMsg<Map<String, Object>> socketMsg = new SocketMsg<>(SocketMsgEnum.SetWatchPointRes.getType());

        if (p_debug != null && p_debug.isAlive()) {
            try {
                Map<String, Object> wpMap = gdb.setWatchPoint(watchPointInfo.getAddPoints(), watchPointInfo.getDelPoints());
                socketMsg.setContent(wpMap);
            } catch (IOException e) {
                //e.printStackTrace();
                StringWriter errors = new StringWriter();
                e.printStackTrace(new PrintWriter(errors));
                log.warn("SetWatchPoint Exception: {}", errors);
            }
        }
        return socketMsg;
    }

    @Override
    public SocketMsg getFollowVariate(String name) {
        SocketMsg socketMsg = new SocketMsg<>(SocketMsgEnum.GetFollowVariateRes.getType());
        Data data = new Data();

        if (p_debug != null && p_debug.isAlive()) {
            try {
                AnalLocal analLocal = new AnalLocal(p_debug, data);
                socketMsg.setContent(analLocal.getVariate(name));

                if (!data.getException().isEmpty()) {
                    log.info("getFollowVariate() Exception: " + data.getException());
                    //System.out.println(data.getException());
                    throw new Exception();
                }
            } catch (Exception e) {
                //e.printStackTrace();
                StringWriter errors = new StringWriter();
                e.printStackTrace(new PrintWriter(errors));
                log.warn("GetFollowVariate Exception: {}", errors);
            }
        } else {
            socketMsg.setContent("调试进程异常中断！<br>");
        }

        return socketMsg;
    }

    @Override
    public void cleanAllResource() throws IOException {
        if(Objects.nonNull(p_debug) && p_debug.isAlive()){
            p_debug.destroy();
        }
        if(Objects.nonNull(p_run) && p_run.isAlive()){
            p_run.destroy();
        }
        if(Objects.nonNull(cmpThread) && cmpThread.isAlive()){
            cmpThread.interrupt();
        }
        if(Objects.nonNull(runThread) && runThread.isAlive()){
            runThread.interrupt();
        }
        if(Objects.nonNull(debugThread) && debugThread.isAlive()){
            debugThread.interrupt();
        }
        if(Objects.nonNull(inputThread) && inputThread.isAlive()){
            inputThread.interrupt();
        }
        if(Objects.nonNull(gdb.getReader())){
            gdb.getReader().close();
        }
        if(Objects.nonNull(gdb.getReader())){
            gdb.getWriter().close();
        }
    }

    //    public void handleOutTimeOrder(){
//        Map<String,String> errorOrder = this.gdb.getErrorOrder();
//        //获取当前超时的错误数据下标
//        int order=this.gdb.getOrder()+1;
//        if(!errorOrder.containsKey(String.valueOf(order))) {
//            errorOrder.put(String.valueOf(order), "00<br>程序执行超时<br>--------ERROR--------<br>");
//            Map<String, String> errorOrderByKey = new TreeMap<>((o1, o2) -> o2.compareTo(o1));
//            errorOrderByKey.putAll(errorOrder);
//            this.gdb.getData().setErrorOrder(errorOrderByKey);
//        }
//
//    }

    /**
     * 检查data中的数据，如果为空则将gdb的数据写入data
     *
     * @param data 原子类型的Data(gdb运行后得到的数据)
     */
    private void checkData(AtomicReference<Data> data) {
        if (data.get().isEmpty()) {
            data.set(gdb.getData());
            //data.get().setEnd(true);
            if (!data.get().isNeedInput()) {
                data.get().setException(" 线程异常 ");
            }
        }
    }

    /**
     *
     */
    private void kill() {
        new Killer(id).run();
    }


    /**
     * 对Data内的output进行格式化并返回
     *
     * @param data
     * @return 格式化后的Data output
     */
    private String formatOutput(Data data) {
        return data.getOutput()
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("`", "&#96;")
                .replace("\n", "<br>")
                .replace(" ", "&nbsp;")
                .replace("\t", "&nbsp;&nbsp;");
    }

    /**
     * 设置当前运行的文件名
     * @param currentFileInfos currentFileInfos
     */
    private void setCurrentFileNamesOfGdb(List<CodingFileInfo> currentFileInfos){
        //获取学生所有文件的文件名
        List<String> currentUserFileNameList = new ArrayList<>();
        for (CodingFileInfo codingFileInfo : currentFileInfos){
            currentUserFileNameList.add(codingFileInfo.getPath());
        }
        gdb.setCurrentUserFileNameList(currentUserFileNameList);
    }
}
