package com.anyview.gdb.service.impl;

import com.alibaba.fastjson.JSON;
//import com.anyview.entity.VisualRelationship;
//import com.anyview.entity.VisualType;
import com.anyview.entity.Visualization;
import com.anyview.gdb.controller.DebugController;
import com.anyview.gdb.dto.*;
import com.anyview.gdb.dto.dataProcessing.AnalLocal;
import com.anyview.gdb.dto.dataProcessing.Data;
import com.anyview.gdb.enums.SocketMsgEnum;
import com.anyview.gdb.service.CodeService;
import com.anyview.gdb.utils.Gdb;
import com.anyview.gdb.utils.Killer;
import com.anyview.gdb.utils.Mail;
import com.anyview.gdb.utils.XMLUtil;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;

import javax.persistence.criteria.CriteriaBuilder;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-03-19 15:38
 * @Modified By: ShallCanyon
 * @Modified time: 2021-11-4 16:08
 */
//@Service
@Slf4j
public class CodeServiceImpl implements CodeService {


    /*
     * @Description:  将题目各块内容分别写入对应文件 调用本地gcc命令完成编译
     * @param questionRes 解析后的题目内容
     * @param cmdList 编译命令
     * @return: SocketMsg
     */

    private final String ID;

    private Gdb gdb;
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
    private String studentCode;
    private Integer eid;
    private String  questionName;
    private AtomicReference<Data> data = new AtomicReference<>(new Data());
    private Mail mail=new Mail();
    private String username;

    public CodeServiceImpl(String id) {
        ID = id;
        gdb = new Gdb(ID);
    }

    public String getID() {
        return this.ID;
    }


    @Override
    public void setRandom(long randomSeed, Map<String, String> errorOrder) {
        this.randomSeed = randomSeed;
        errorOrder.remove("0");
        this.errorOrder = errorOrder;
    }

    @Override
    //用户第一次编译当前题目，使用此方法
    public String compile(CompileFormat compileFormat, String econtent,String username) {
        log.info("eID为{}用户开始调用编译方法",compileFormat.getEID());
        QuestionRes questionRes = compileFormat.getQuestionRes();
        String fullName = questionRes.getQuestionFullName();
        this.username=username;
        String path = parentDir + ID + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        Map<String, String> files;
        File filePath = new File(path);
        if (!filePath.exists()) {
            filePath.mkdirs();
        }

        //下面这个循环相当于复制这道题目的所有文件到用户对应eid的文件夹里面去。
        try {
            //把econtent转化成一个个文件，包括tool.o，std.o等文件
            files = XMLUtil.getFiles(econtent);
            System.out.println(files.keySet());
            for (String fileName : files.keySet()) {
                //找到所有以.o为结尾的文件，用gdb来编译，生成本道题目的Dx.exe文件
                if (fileName.endsWith(".o")) {
                    //获取当前.o文件的内容
                    String fileContent = files.get(fileName);
                    byte[] bytes = JSON.toJavaObject(JSON.parseArray(fileContent), byte[].class);
                    //往目标路径写入当前这个文件
                    Files.write(Paths.get(path + fileName), bytes);
                } else {
                    //非.o文件也要写入对应路径，因为非.o文件不是二进制，而是字符的。所有.o文件和非.o文件要分开处理
                    Files.write(Paths.get(path + fileName), files.get(fileName).trim().getBytes());
                }
            }
        } catch (DocumentException | IOException e) {
            //e.printStackTrace();
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.error("Compile Exception: {}", errors);
            return "编译失败：创建文件/线程失败!<br>";
        }
        log.info("eID为{}用户结束调用编译方法",compileFormat.getEID());
        return compile(compileFormat,username);
    }

    @Override
    public String compile(CompileFormat compileFormat,String username) {
        //原子操作
        log.info("eID为{}用户开始调用编译方法",compileFormat.getEID());
        this.username=username;
        AtomicReference<String> cmpResult = new AtomicReference<>("");
        QuestionRes questionRes = compileFormat.getQuestionRes();
        String fullName = questionRes.getQuestionFullName();
        String path = parentDir + ID + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        String answerCode = compileFormat.getStuCode();
        studentCode=answerCode;
        eid=compileFormat.getEID();
        questionName=compileFormat.getQuestionRes().getQuestionFullName();
        if (answerCode == null || answerCode.trim().equals("")) {
            cmpResult.set("编译失败：编译内容为空!<br>");
        } else {
            //学生答案要加回车符
            if (!answerCode.endsWith("\n")) answerCode += "\n";
            //计时线程，在sleepTime时间过后若编译线程cmpThread还在超时运行，则中止编译线程
            Thread timer = new Thread(() -> {
                try {
                    //设定编译时间上限
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    //e.printStackTrace();
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.info("TimerThread Exception: {}", errors);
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
                    //往当前用户对应这道题的文件夹中的Stu.cpp写入用户自己的答案
                    Files.write(Paths.get(path + "Stu.cpp"), finalAnswerCode.getBytes());
                    File dir = new File(path);
                    List<String> cmdList = new ArrayList<>();
                    //cmdList是用于gdb命令拼接
                    cmdList.add("g++");
                    for (File file : dir.listFiles()) {
                        String fileName = file.getName();
                        //编译所有.o文件和.cpp文件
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
            //timer.start();
            try {
                //timer.join();
                cmpThread.join();
            } catch (InterruptedException e) {
                StringWriter errors = new StringWriter();
                e.printStackTrace(new PrintWriter(errors));
                log.warn("CompileThread Exception: {}", errors);
                return "编译中断!<br>";
            }
        }
        log.info("eID为{}用户结束调用编译方法",compileFormat.getEID());
        return cmpResult.get();
    }

    @Override
    public void interruptCompile() {
        if (cmpThread != null && cmpThread.isAlive()) cmpThread.interrupt();
    }


    @Override
    public Data runGroup(RunFormat runFormat) {
        log.info("eID为{}用户开始调用运行方法",runFormat.getEID());
        AtomicReference<Data> data = new AtomicReference<>(new Data());
        String fullName = runFormat.getQuestionFullName();
        String path = parentDir + ID + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        File exeFile = new File(path + "/Dx");


        //如果上一个调试进程或者运行进程还没结束，这边要强制结束，以防对本次运行造成影响。
        if (p_debug != null && p_debug.isAlive()) p_debug.destroy();
        if (p_run != null && p_run.isAlive()) p_run.destroy();


        if (exeFile.exists()) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    //防止执行超时
                    if (runThread != null && runThread.isAlive()) {
                        kill();
                        runThread.interrupt();
                        Thread.sleep(300);
                        handleOutTimeOrder();
                        data.set(gdb.getData());
                        data.get().setEnd(true);
                        data.get().setException("程序执行超时!");
                        gdb.quit();
                    }
                } catch (InterruptedException | IOException e) {
                    //e.printStackTrace();
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.info("TimerThread Exception: {}", errors);
                }
            });

            runThread = new Thread(() -> {
                try {
                    List<String> breakPoints = new ArrayList<>();
                    //如果错误数据不为空，这里的errorOrder就是在CodeController中给codeservice赋值的
                    if (errorOrder != null && !errorOrder.isEmpty()) {
                        Map<String, String> errorOrderCopy = new HashMap<>(errorOrder);
                        data.set(gdb.repeat("", path, "RepeatRun", randomSeed, errorOrderCopy, null, breakPoints));
                    } else {
                        data.set(gdb.start("", path, "Run", null, breakPoints));
                    }

                    //清除学生代码外的异常数据
                    Map<String,String> errorOrderMap=data.get().getErrorOrder();
                    if(data.get().getException().isEmpty()&&data.get().getError_num()==0&&errorOrderMap.size()>0&&data.get().isEnd()){
                        List<String> keySet=new ArrayList<>(errorOrderMap.keySet());
                        for(String o:keySet){
                            if(errorOrderMap.get(o).charAt(0)!='1'&&errorOrderMap.get(o).charAt(1)!='1'){
                                errorOrderMap.remove(o);
                            }
                        }
                    }
                        data.get().setErrorOrder(new HashMap<>(errorOrderMap));
                    //判断是否需要发邮件
                        errorOrderMap=data.get().getErrorOrder();
                       Integer textDataNumber=0;
                       for (String key : errorOrderMap.keySet()) {
                           textDataNumber=Integer.parseInt(key);
                        }
                       //只要发现错误数据组数超过测试数据组数就发邮件
                       if((data.get().getException().isEmpty()&&this.gdb.getCheckNumber()<textDataNumber)||(data.get().getError_num()==0&&this.gdb.getCheckNumber()<textDataNumber&&data.get().getException().contains("please check your code"))){
                           mail.sendSimpleMail(String.valueOf(eid),questionName+"测试数据组数为:"+this.gdb.getCheckNumber()+"错误数据下标为"+textDataNumber,studentCode,username);
                       }
                       if(data.get().getError_num()==0&&this.gdb.getCheckNumber()<textDataNumber&&data.get().getException().contains("please check your code"))
                           data.get().setException(data.get().getException()+"即使您的程序已经通过部分甚至所有测试数据，但仍然存在运行时异常，往往与堆中内存的分配和访问有关\n");
                       if(data.get().getException().contains("please check your code"))
                           data.get().setException(data.get().getException().replace("please check your code",""));
                    if (timer.isAlive()) timer.interrupt();
                } catch (IOException e) {
                    //e.printStackTrace();
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                    log.error("RunThread Exception: {}", errors);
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
                gdb.setCheckNumber(0);
                checkData(data);
            }

        } else
            data.get().setException("未找到可执行程序!<br>");

        data.get().replaceOutput(formatOutput(data.get()));
        p_run = data.get().getP();
        log.info("eID为{}用户结束调用运行方法",runFormat.getEID());
        return data.get();
    }


    @Override
    public void interruptRun() {
        gdb.gdbReader.setInterrupted(true);
        if (runThread != null && runThread.isAlive())
            runThread.interrupt();
        kill();
        try {
            gdb.quit();
            gdb.setCheckNumber(0);
        } catch (IOException e) {
            //e.printStackTrace();
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.warn("GDB Exception: {}", errors);
        }
    }


    /*
     * @Description:  开启调试
     * @param debugFormat
     * @return: Data
     */
    @Override
    public Data startDebug(DebugFormat debugFormat, List<Visualization> visualizations, List<String> watchPoints) {
        log.info("eID为{}用户开始调用调试方法",debugFormat.getEID());
        AtomicReference<Data> data = new AtomicReference<>(new Data());
        String bp = debugFormat.getBp();
        String fullName = debugFormat.getQuestionFullName();
        String path = parentDir + ID + "/" + fullName.substring(fullName.indexOf("-") + 1) + "/";
        File exeFile = new File(path + "/Dx");

        if (p_debug != null && p_debug.isAlive())
            p_debug.destroy();
        if (p_run != null && p_run.isAlive())
            p_run.destroy();

        if (exeFile.exists()) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    if (debugThread != null && debugThread.isAlive()) {
                        kill();
                        debugThread.interrupt();
                        Thread.sleep(300);
                        handleOutTimeOrder();
                        data.set(gdb.getData());
                        data.get().setException("程序执行超时!<br>请重试");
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
                    if (errorOrder != null && !errorOrder.isEmpty()) {
                        Map<String, String> errorOrderCopy = new HashMap<>(errorOrder);
                        data.set(gdb.repeat(bp, path, "RepeatDebug", randomSeed,
                                errorOrderCopy, visualizations, watchPoints));
                    } else
                        data.set(gdb.start(bp, path, "Debug", visualizations, watchPoints));
                    if (timer.isAlive())
                        timer.interrupt();

                } catch (IOException e) {
                    //e.printStackTrace();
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

        } else
            data.get().setException("未找到可执行程序！<br>");

        //formatOutput是对GDB的输出格式进行微调，以适应前端的显示要求
        data.get().replaceOutput(formatOutput(data.get()));
        p_debug = data.get().getP();
        log.info("eID为{}用户结束调用调试方法",debugFormat.getEID());
        return data.get();
    }


    @Override
    public Data nextStep(String cmd) {

        AtomicReference<Data> data = new AtomicReference<>(new Data());

        if (p_debug != null && p_debug.isAlive()) {
            Thread timer = new Thread(() -> {
                try {
                    Thread.sleep(sleepTime);
                    if (debugThread != null && debugThread.isAlive()) {
                        kill();
                        debugThread.interrupt();
                        Thread.sleep(300);
                        handleOutTimeOrder();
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
                    if (timer.isAlive()) timer.interrupt();
                } catch (IOException e) {
                    //e.printStackTrace();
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

        } else data.get().setException("调试进程异常中断！<br>");

        data.get().replaceOutput(formatOutput(data.get()));
        p_debug = data.get().getP();
        //如果运行结束了，判断是否需要发邮件
        if(data.get().isEnd()){
            Map<String,String> errorOrderMap=data.get().getErrorOrder();
            if(data.get().getException().isEmpty()&&data.get().getError_num()==0&&errorOrderMap.size()>0){
                List<String> keySet=new ArrayList<>(errorOrderMap.keySet());
                for(String o:keySet){
                    if(errorOrderMap.get(o).charAt(0)!='1'&&errorOrderMap.get(o).charAt(1)!='1'){
                        errorOrderMap.remove(o);
                    }
                }
            }
            data.get().setErrorOrder(new HashMap<>(errorOrderMap));
            errorOrderMap=data.get().getErrorOrder();
            Integer textDataNumber=0;
            for (String key : errorOrderMap.keySet()) {
                textDataNumber=Integer.parseInt(key);
            }
            if((data.get().getException().isEmpty()&&this.gdb.getCheckNumber()<textDataNumber)||(data.get().getError_num()==0&&this.gdb.getCheckNumber()<textDataNumber&&data.get().getException().contains("please check your code"))){
                mail.sendSimpleMail(String.valueOf(eid),questionName+"测试数据组数为:"+this.gdb.getCheckNumber()+"错误数据下标为"+textDataNumber,studentCode,username);
            }
            if(data.get().getError_num()==0&&this.gdb.getCheckNumber()<textDataNumber&&data.get().getException().contains("please check your code"))
                data.get().setException(data.get().getException()+"虽然您的程序已经通过所有测试数据，但仍然存在运行时异常，往往与堆中内存的分配和访问有关\n");
            if(data.get().getException().contains("please check your code"))
                data.get().setException(data.get().getException().replace("please check your code",""));
            gdb.setCheckNumber(0);
        }
        return data.get();
    }

    /**
     * 检查data中的数据，如果为空则将gdb的数据写入data
     * @param data 原子类型的Data(gdb运行后得到的数据)
     */
    private void checkData(AtomicReference<Data> data) {
        if (data.get().isEmpty()) {
            data.set(gdb.getData());
            //data.get().setEnd(true);
            if(!data.get().isNeedInput())
                data.get().setException(" 线程异常 ");
        }

        setRandom(data.get());
    }

    @Override
    public Data quitDebug() {
        if(DebugController.SID_DX.containsKey(ID)) {
            DebugController.SID_DX.remove(ID);
        }
        Data data = new Data();
        gdb.gdbReader.setInterrupted(true);
        try {
            if (debugThread.isAlive()) {
                kill();
                debugThread.interrupt();
            }
            data = gdb.end();
            setRandom(data);
        } catch (Exception e) {
            //e.printStackTrace();
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.warn("QuitDebug() Exception: {}", errors);
        }
        gdb.setCheckNumber(0);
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
                    if (timer.isAlive())
                        timer.interrupt();
                } catch (IOException e) {
                    //e.printStackTrace();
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

        } else
            data.get().setException("程序异常终止!");

        data.get().replaceOutput(formatOutput(data.get()));
        if (p_debug != null && p_debug.isAlive()) p_debug = data.get().getP();
        else if (p_run != null && p_run.isAlive()) p_run = data.get().getP();
        return data.get();
    }


    @Override
    public void interruptInput() {
        gdb.gdbReader.setInterrupted(true);
        if (inputThread != null && inputThread.isAlive())
            inputThread.interrupt();
        kill();
        try {
            gdb.quit();
        } catch (IOException e) {
            //e.printStackTrace();
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.warn("GDB Exception: {}", errors);
        }
    }


    @Override
    public SocketMsg changeBp(ChangeBpOrWpFormat changeBpOrWpFormat) {
        SocketMsg<Data> socketRes = new SocketMsg<>(SocketMsgEnum.ChangeBPRes.getType());

        if (p_debug != null && p_debug.isAlive()) {
            try {
                gdb.changeBp(changeBpOrWpFormat.getAddPoints(), changeBpOrWpFormat.getDelPoints());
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
     * 设定观察点给gdb，将设定完后返回的信息保存到SocketMsg并返回
     * @param changeBpOrWpFormat
     * @return
     */
    @Override
    public SocketMsg<Map<String, Object>> setWatchPoint(ChangeBpOrWpFormat changeBpOrWpFormat) {
        SocketMsg<Map<String, Object>> socketMsg = new SocketMsg<>(SocketMsgEnum.SetWatchPointRes.getType());

        if (p_debug != null && p_debug.isAlive()) {
            try {
                Map<String, Object> wpMap = gdb.setWatchPoint(changeBpOrWpFormat.getAddPoints(), changeBpOrWpFormat.getDelPoints());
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

    /**
     * 获取进程中指定变量的信息，返回给前端
     * @param name 要查询的变量名
     * @return Socket信息
     */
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
        } else
            socketMsg.setContent("调试进程异常中断！<br>");

        return socketMsg;
    }

    public void handleOutTimeOrder(){
        Map<String,String> errorOrder = this.gdb.getErrorOrder();
        //获取当前超时的错误数据下标
        int order=this.gdb.getOrder()+1;
        if(!errorOrder.containsKey(String.valueOf(order))) {
            errorOrder.put(String.valueOf(order), "00<br>程序执行超时<br>--------ERROR--------<br>");
            Map<String, String> errorOrderByKey = new TreeMap<>((o1, o2) -> o2.compareTo(o1));
            errorOrderByKey.putAll(errorOrder);
            this.gdb.getData().setErrorOrder(errorOrderByKey);
        }



    }


    @Override
    public Map<String, String> handleErrorOrder(String order, String action, Map<String, String> errorOrder) {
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

    private void kill() {
        new Killer(ID).run();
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
