package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
import com.anyview.entity.VisualRelationship;
import com.anyview.entity.VisualType;
import com.anyview.gdb.dto.*;
import com.anyview.gdb.dto.dataProcessing.AnalLocal;
import com.anyview.gdb.dto.dataProcessing.Data;
import com.anyview.gdb.enums.SocketMsgEnum;
import com.anyview.gdb.service.CodeService;
import com.anyview.gdb.service.CodeServiceHttp;
import com.anyview.gdb.utils.Gdb;
import com.anyview.gdb.utils.Killer;
import com.anyview.gdb.utils.XMLUtil;
import org.dom4j.DocumentException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-03-19 15:38
 */
@Service
@Transactional
public class CodeServiceHttpImpl implements CodeServiceHttp {


    /*
     * @Description:  将题目各块内容分别写入对应文件 调用本地gcc命令完成编译
     * @param questionRes 解析后的题目内容
     * @param cmdList 编译命令
     * @return: SocketMsg
     */

    private static Map<Long,Gdb> gdbMap=new ConcurrentHashMap<>();

    private static String parentDir = "/var/my_anyview1/linux_any/";

    private Map<String, String> errorOrder = new HashMap<>();
    private long randomSeed = 0;
    private Process p_debug;
    private Process p_run;
    private Thread cmpThread;
    private Thread runThread;
    private Thread debugThread;
    private Thread inputThread;
    private int sleepTime = 1000 * 10;
    private AtomicReference<Data> data = new AtomicReference<>(new Data());




    @Override
    public void setRandom(long randomSeed, Map<String, String> errorOrder) {
        this.randomSeed = randomSeed;
        errorOrder.remove("0");
        this.errorOrder = errorOrder;
    }

    @Override
    public String compile(CompileFormat compileFormat, String econtent,Long userId) {
        QuestionRes questionRes = compileFormat.getQuestionRes();
        String fullName = questionRes.getQuestionFullName();
        String path = parentDir + userId + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        Map<String, String> files;
        File filePath = new File(path);
        if (!filePath.exists()) {
            filePath.mkdirs();
        }

        try {
            files = XMLUtil.getFiles(econtent);
            System.out.println(files.keySet());
            for (String fileName : files.keySet()) {
                if (fileName.endsWith(".o")) {
                    String fileContent = files.get(fileName);
                    byte[] bytes = JSON.toJavaObject(JSON.parseArray(fileContent), byte[].class);
                    Files.write(Paths.get(path + fileName), bytes);
                } else {
                    Files.write(Paths.get(path + fileName), files.get(fileName).trim().getBytes());
                }
            }
        } catch (DocumentException | IOException e) {
            e.printStackTrace();
            return "编译失败：创建文件/线程失败!<br>";
        }
        return compile(compileFormat,userId);
    }

    @Override
    public String compile(CompileFormat compileFormat,Long userId) {
        AtomicReference<String> cmpResult = new AtomicReference<>("");
        QuestionRes questionRes = compileFormat.getQuestionRes();
        String fullName = questionRes.getQuestionFullName();
        String path = parentDir + userId + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        String answerCode = compileFormat.getStuCode();
        if (answerCode == null || answerCode.trim().equals("")) {
            cmpResult.set("编译失败：编译内容为空!<br>");
        } else {
            if (!answerCode.endsWith("\n")) answerCode += "\n";
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                } finally {
                    if (cmpThread != null && cmpThread.isAlive()) {
                        cmpThread.interrupt();
                        cmpResult.set("编译失败：超时!<br>");
                    }
                }
            });
            String finalAnswerCode = answerCode;
            cmpThread = new Thread(() -> {
                try {
                    Files.write(Paths.get(path + "Stu.cpp"), finalAnswerCode.getBytes());
                    File dir = new File(path);
                    List<String> cmdList = new ArrayList<>();
                    cmdList.add("g++");
                    for (File file : dir.listFiles()) {
                        String fileName = file.getName();
                        if (fileName.endsWith(".o") || fileName.endsWith(".cpp"))
                            cmdList.add(fileName);
                    }
                    cmdList.add("-std=c++11");
                    cmdList.add("-O0");
                    cmdList.add("-w");
                    cmdList.add("-g");
                    cmdList.add("-o");
                    cmdList.add("Dx");

                    ProcessBuilder processBuilder = new ProcessBuilder(cmdList);
                    processBuilder.directory(dir);
                    Process process = processBuilder.start();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(process.getErrorStream()));
                    List<String> lines = new ArrayList<>();

                    String line;
                    while ((line = reader.readLine()) != null) {
                        lines.add(line);
                    }

                    StringBuilder s = new StringBuilder();
                    for (String l : lines) {
                        int index;
                        if ((index = l.indexOf("In function")) != -1) {
                            l = l.substring(index);
                        } else if ((index = l.indexOf("Stu.cpp")) != -1) {
                            l = l.substring(index + 8);
                        }
                        if (l.contains("error:")) {
                            l = "<i;psbn&class=\"el-icon-error\"></i>" + l;
                        } else if (l.contains("note:")) {
                            l = "<i;psbn&class=\"el-icon-info\"></i>" + l;
                        }
                        s.append(l).append("\n");
                    }

                    process.destroyForcibly();
                    reader.close();

                    //判断编译是否出错
                    String result = s.toString();
                    String gets = "warning: the `gets' function is dangerous and should not be used.";
                    if (result.contains(gets) || result.contains("error:")) {
                        result = "编译失败\n" + result.replace(gets, "error" + gets.substring(7));
                    } else {
                        result = "编译成功\n" + result;
                    }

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
                    e.printStackTrace();
                    cmpResult.set("编译失败：创建文件/线程失败!<br>");
                }
            });

            cmpThread.start();
            //timer.start();
            try {
                //timer.join();
                cmpThread.join();
            } catch (InterruptedException e) {
                return "编译中断!<br>";
            }
        }
        return cmpResult.get();
    }

    @Override
    public void interruptCompile() {
        if (cmpThread != null && cmpThread.isAlive()) cmpThread.interrupt();
    }


    @Override
    public Data runGroup(RunFormat runFormat,Long userId) {
        Gdb gdb=new Gdb(userId.toString());
        gdbMap.put(userId,gdb);
        AtomicReference<Data> data = new AtomicReference<>(new Data());
        String fullName = runFormat.getQuestionFullName();
        String path = parentDir + userId + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        File exeFile = new File(path + "/Dx");

        if (p_debug != null && p_debug.isAlive()) p_debug.destroy();
        if (p_run != null && p_run.isAlive()) p_run.destroy();

        if (exeFile.exists()) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);

                    if (runThread != null && runThread.isAlive()) {
                        kill(userId);
                        runThread.interrupt();
                        Thread.sleep(300);
                        data.set(gdb.getData());
                        data.get().setEnd(true);
                        data.get().setException("程序执行超时!");
                        gdb.quit();
                    }
                } catch (InterruptedException | IOException e) {
                    e.printStackTrace();
                }
            });

            runThread = new Thread(() -> {
                try {
                    List<String> breakPoints = new ArrayList<>();
                    if (errorOrder != null && !errorOrder.isEmpty()) { // && !random.equals("")
                        Map<String, String> errorOrderCopy = new HashMap<>(errorOrder);
                        data.set(gdb.repeat("", path, "RepeatRun", randomSeed, errorOrderCopy, null, null, breakPoints));
                        /*
                        if (!errorOrder.isEmpty()) {
                            data.replaceOutput(data.getOutput().replace("\n", "<br>"));
                            socketMsg.setContent(data);
                            return socketMsg;
                        }
                        data.replaceOutput(data.getOutput().replace("运行结束", ""));
                        */
                    } else {
                        // data = Data.combineData(data, gdb.start("", dir, stuFileName, "Run"));
                        data.set(gdb.start("", path, "Run", null, null, breakPoints));
                    }

                    if (timer.isAlive()) timer.interrupt();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });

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
                checkData(data,userId);
            }

        } else data.get().setException("未找到可执行程序!<br>");

        data.get().replaceOutput(formatOutput(data.get()));
        p_run = data.get().getP();
        return data.get();
    }


    @Override
    public void interruptRun(Long userId) {
        Gdb gdb=gdbMap.get(userId);
        gdb.gdbReader.setInterrupted(true);
        if (runThread != null && runThread.isAlive()) runThread.interrupt();
        kill(userId);
        try {
            gdb.quit();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    /*
     * @Description:  开启调试
     * @param debugFormat
     * @return: Data
     */
    @Override
    public Data startDebug(DebugFormat debugFormat, List<VisualType> visualTypes, List<VisualRelationship> visualRelationships, List<String> watchPoints,Long userId) {
        AtomicReference<Data> data = new AtomicReference<>(new Data());
        Gdb gdb=new Gdb(userId.toString());
        gdbMap.put(userId,gdb);
        String bp = debugFormat.getBp();
        String fullName = debugFormat.getQuestionFullName();
        String path = parentDir + userId + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        File exeFile = new File(path + "/Dx");

        if (p_debug != null && p_debug.isAlive()) p_debug.destroy();
        if (p_run != null && p_run.isAlive()) p_run.destroy();

        if (exeFile.exists()) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    if (debugThread != null && debugThread.isAlive()) {
                        kill(userId);
                        debugThread.interrupt();
                        Thread.sleep(300);
                        data.set(gdb.getData());
                        data.get().setException("程序执行超时!");
                        data.get().setEnd(true);
                        gdb.quit();
                    }
                } catch (InterruptedException | IOException ignored) {
                }
            });

            debugThread = new Thread(() -> {
                try {
                    if (errorOrder != null && !errorOrder.isEmpty()) {
                        Map<String, String> errorOrderCopy = new HashMap<>(errorOrder);
                        data.set(gdb.repeat(bp, path, "RepeatDebug", randomSeed, errorOrderCopy, visualTypes, visualRelationships, watchPoints));
                    } else data.set(gdb.start(bp, path, "Debug", visualTypes, visualRelationships, watchPoints));
                    if (timer.isAlive()) timer.interrupt();

                } catch (IOException e) {
                    e.printStackTrace();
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
                checkData(data,userId);
            }

        } else data.get().setException("未找到可执行程序！<br>");

        data.get().replaceOutput(formatOutput(data.get()));
        p_debug = data.get().getP();
        return data.get();
    }


    @Override
    public Data nextStep(String cmd,Long userId) {

        AtomicReference<Data> data = new AtomicReference<>(new Data());
        Gdb gdb=gdbMap.get(userId);

        if (p_debug != null && p_debug.isAlive()) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    if (debugThread != null && debugThread.isAlive()) {
                        kill(userId);
                        debugThread.interrupt();
                        Thread.sleep(300);
                        data.set(gdb.getData());
                        data.get().setException("程序执行超时!");
                        data.get().setEnd(true);
                        gdb.quit();
                    }
                } catch (InterruptedException | IOException ignored) {
                }
            });

            debugThread = new Thread(() -> {
                try {
                    data.set(gdb.nextStep(cmd));
                    if (timer.isAlive()) timer.interrupt();
                } catch (IOException e) {
                    e.printStackTrace();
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
                checkData(data,userId);
            }

        } else data.get().setException("调试进程异常中断！<br>");

        data.get().replaceOutput(formatOutput(data.get()));
        p_debug = data.get().getP();
        return data.get();
    }

    private void checkData(AtomicReference<Data> data,Long userId) {
        Gdb gdb=gdbMap.get(userId);

        if (data.get().isEmpty()) {
            data.set(gdb.getData());
            //data.get().setEnd(true);
            data.get().setException(" 线程异常 ");
        }

        setRandom(data.get());
    }

    @Override
    public Data quitDebug(Long userId) {
        Gdb gdb=gdbMap.get(userId);

        Data data = new Data();
        gdb.gdbReader.setInterrupted(true);
        try {
            if (debugThread.isAlive()) {
                kill(userId);
                debugThread.interrupt();
            }
            data = gdb.end();
            setRandom(data);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return data;
    }


    @Override
    public Data exeInput(String inputStr,Long userId) {
        data = new AtomicReference<>(new Data());
        Gdb gdb=gdbMap.get(userId);

        if ((p_run != null && p_run.isAlive()) || (p_debug != null && p_debug.isAlive())) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    if (inputThread != null && inputThread.isAlive()) {
                        kill(userId);
                        inputThread.interrupt();
                        Thread.sleep(300);
                        data.set(gdb.getData());
                        data.get().setException("程序执行超时!");
                        data.get().setEnd(true);
                        gdb.quit();
                    }
                } catch (InterruptedException | IOException ignored) {
                }
            });

            inputThread = new Thread(() -> {
                try {
                    data.set(gdb.exeInput(inputStr));
                    if (timer.isAlive()) timer.interrupt();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });

            try {
                inputThread.start();
                timer.start();
                timer.join();
                inputThread.join();
            } catch (InterruptedException ignored) {

            } finally {
                checkData(data,userId);
            }

        } else data.get().setException("程序异常终止!");

        data.get().replaceOutput(formatOutput(data.get()));
        if (p_debug != null && p_debug.isAlive()) p_debug = data.get().getP();
        else if (p_run != null && p_run.isAlive()) p_run = data.get().getP();
        return data.get();
    }


    @Override
    public void interruptInput(Long userId) {
        Gdb gdb=gdbMap.get(userId);

        gdb.gdbReader.setInterrupted(true);
        if (inputThread != null && inputThread.isAlive()) inputThread.interrupt();
        kill(userId);
        try {
            gdb.quit();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    @Override
    public SocketMsg changeBp(ChangeBpOrWpFormat changeBpOrWpFormat,Long userId) {
        SocketMsg<Data> socketRes = new SocketMsg<>(SocketMsgEnum.ChangeBPRes.getType());
        Gdb gdb=gdbMap.get(userId);

        if (p_debug != null && p_debug.isAlive()) {
            try {
                gdb.changeBp(changeBpOrWpFormat.getAddPoints(), changeBpOrWpFormat.getDelPoints());
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        return socketRes;
    }


    @Override
    public SocketMsg<Map<String, Object>> setWatchPoint(ChangeBpOrWpFormat changeBpOrWpFormat,Long userId) {
        Gdb gdb=gdbMap.get(userId);
        SocketMsg<Map<String, Object>> socketMsg = new SocketMsg<>(SocketMsgEnum.SetWatchPointRes.getType());

        if (p_debug != null && p_debug.isAlive()) {
            try {
                Map<String, Object> wpMap = gdb.setWatchPoint(changeBpOrWpFormat.getAddPoints(), changeBpOrWpFormat.getDelPoints());
                socketMsg.setContent(wpMap);
            } catch (IOException e) {
                e.printStackTrace();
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
                    System.out.println(data.getException());
                    throw new Exception();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else socketMsg.setContent("调试进程异常中断！<br>");

        return socketMsg;
    }


    @Override
    public Map<String, String> handleErrorOrder(String order, String action, Map<String, String> errorOrder,Long userId) {
        Gdb gdb=gdbMap.get(userId);

        Process p = gdb.getP();
        if (p != null && p.isAlive()) {
            errorOrder = gdb.getErrorOrder();
        }
        if (action.equals("disable")) {
            String temp = errorOrder.get(order);
            if (temp != null)
                errorOrder.replace(order, temp.charAt(0) + "1" + temp.substring(2));
        } else if (action.equals("enable")) {
            String temp = errorOrder.get(order);
            if (temp != null)
                errorOrder.replace(order, temp.charAt(0) + "0" + temp.substring(2));
        } else if (action.equals("remove")) {
            errorOrder.remove(order);

        }

        this.errorOrder = new HashMap<>(errorOrder);
        gdb.setErrorOrder(errorOrder);

        return errorOrder;
    }


    @Override
    public void setRandom(Data data) {
        if (data == null) return;
        randomSeed = data.getRandomSeed();
        errorOrder=data.getErrorOrder();
//        if (errorOrder == null) {
//            errorOrder = new HashMap<>(data.getErrorOrder());
//            return;
//        }
//
//        for (String i : data.getErrorOrder().keySet()) {
//            if (!errorOrder.containsKey(i))
//                errorOrder.put(i, data.getErrorOrder().get(i));
//            else if (data.getErrorOrder().get(i).trim().length() > 2)
//                errorOrder.replace(i, data.getErrorOrder().get(i));
//        }
//
//        if (data.getException().equals("") && data.isEnd()) {
//            int order = data.getOrder();
//            for (String o : errorOrder.keySet()) {
//                if (Integer.parseInt(o) > order) errorOrder.remove(o);
//            }
//        }
//
//        data.setErrorOrder(new HashMap<>(errorOrder));
    }

    @Override
    public Boolean releaseGdb(Long id) {
        gdbMap.remove(id);
        return gdbMap.get(id)==null;
    }

    private void kill(Long userId) {
        Thread killer = new Killer(userId.toString());
        //killer.setDaemon(true);
        try {
            killer.start();
            killer.join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    public void clearRandom() {
        errorOrder = new HashMap<>();
        randomSeed = 0;
    }

    private String formatOutput(Data data) {
        return data.getOutput()
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("`", "&#96;")
                .replace("\n", "<br>")
                .replace(" ", "&nbsp;")
                .replace("\t", "&nbsp;&nbsp;");
    }

    private void printData(boolean debug, Data data) {
        System.out.println("data = {");
        System.out.println("end: " + data.isEnd());
        System.out.println("output: " + data.getOutput());
        System.out.println("exception: " + data.getException());
        System.out.println("errorOrder: " + data.getErrorOrder());
        System.out.println("needInput: " + data.isNeedInput());
        System.out.println("order: " + data.getOrder());
        if (debug) {
            System.out.println("backtrace:" + data.getBackTrace());
            System.out.println("lineNum: " + data.getLineNum());
            System.out.println("variables: " + data.getVariables());
            System.out.println("watchPoint: " + data.getWatchPoint());
        }
        System.out.println("}");
    }

}
