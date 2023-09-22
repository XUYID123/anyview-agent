package com.anyview.gdb.utils.debugger.PDB;

import com.anyview.gdb.utils.debugger.PDB.utils.FileUtil;
import com.anyview.gdb.utils.debugger.PDB.utils.Pdb;
import com.anyview.gdb.utils.debugger.PDB.utils.XMLUtil;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.dto.*;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.lab.CompileInfo;
import com.anyview.gdb.utils.debugger.core.dto.lab.RunInfo;
import com.anyview.gdb.utils.debugger.core.enums.SocketMsgEnum;
import com.anyview.gdb.utils.debugger.core.utils.Killer;
import org.dom4j.DocumentException;

import java.io.*;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * @program: pdb
 * @description: pdb处理器
 * @author: hhb
 * @create: 2022-02-24 17:38
 **/

public class PdbCodeHandler  extends CodeHandler {

    int sleepTime= 1000*10;
    private Thread runThread;

    public Thread getRunThread() {
        return runThread;
    }

    public Thread getDebugThread() {
        return debugThread;
    }

    public Thread getInputThread() {
        return inputThread;
    }

    public Process getP_debug() {
        return p_debug;
    }

    public Process getP_run() {
        return p_run;
    }

    private Thread debugThread;
    private Thread inputThread;
    private Process p_debug;
    private Process p_run;
    public static String parentDir = "/var/be_pdb/";
    //public static String parentDir = "D:/研究生文件/PDB/";
    //本地版本pdb
    Pdb pdb;
    String ID;
    AtomicReference<Data> data;


    public PdbCodeHandler(String id){
        ID=id;
        pdb=new Pdb(id);
    }

    public PdbCodeHandler(String id, Integer workType, Integer languageId){
        ID=id;
        this.workType = workType;
        this.languageId = languageId;
        pdb=new Pdb(id);
    }

    @Override
    public String compile(CompileFormat compileFormat) {
        return null;
    }

    @Override
    public String compileLab(CompileInfo compileInfo) {
        return null;
    }

    @Override
    public void interruptCompile() {

    }

    @Override
    public Data runGroup(RunFormat runFormat) {
        data= new AtomicReference<Data>(new Data());
        String stuCode=runFormat.getStuCode();
        String questionName=runFormat.getQuestionFullName();
        String path=parentDir+ ID + "/" + questionName.substring(questionName.indexOf("-") + 1) + "/";
        this.pdb.setDir(path);
        File filePath = new File(path);
        if (!filePath.exists()) {
            Boolean result=creatFile(runFormat.getContent());
            if(!result){
                Data data=new Data();
                data.setException("创建文件失败");
                this.data.set(data);
                return this.data.get();
            }
        }
        FileUtil.InsertContentByIndex(this.pdb.getDir()+ "Stu.py",stuCode);
        if (p_debug != null && p_debug.isAlive()) p_debug.destroy();
        if (p_run != null && p_run.isAlive()) p_run.destroy();
        //设置pdb工作路径
        Thread timer =new Thread(()->{
            try {
                System.out.print("开始休眠了");
                Thread.sleep(sleepTime);
                System.out.print("我被叫醒了");
                if (runThread != null && runThread.isAlive()) {
//                  kill(userId);
                    runThread.interrupt();
                    Thread.sleep(300);
                    data.set(pdb.getData());
                    data.get().setEnd(true);
                    data.get().setException("题目存在死循环，程序执行超时!");
                    pdb.quit();
                }

            } catch (InterruptedException | IOException e) {
                e.printStackTrace();
            }
        });
        runThread =new Thread(()->{
            try {
                System.out.println("运行线程开始");
                //这里应该是从数据里面去找才对！

                if(getErrorOrderMap().size()==0) {
                    data.set(pdb.start("run"));
                    data.get().setStatus("run");
                }
                else {
                    data.set(pdb.start("RepeatStart"));
                    data.get().setStatus("RepeatStart");
                }
                if (timer.isAlive()) timer.interrupt();
            } catch (InterruptedIOException e) {
                e.printStackTrace();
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
//            if (runThread.isInterrupted()) {
//                data.set(pdb.getData());
//
//            }
        } finally {
//            checkData(data,userId);
        }

        p_run = data.get().getP();
        data.get().setOutput(data.get().getOutput().replace("\r\n","<br>"));
        return data.get();
    }

    @Override
    public Data runLab(RunInfo runInfo) {
        return null;
    }

    public boolean creatFile(String econtent) {
        Boolean result=true;
        Map<String, String> files;
        String path=this.pdb.getDir();
        File filePath = new File(path);
        filePath.mkdirs();
        try {
            files = XMLUtil.getFiles(econtent);
            System.out.println(files.keySet());
            for (String fileName : files.keySet()) {
                if (fileName.endsWith(".py")) {
                    String fileContent = files.get(fileName);
                    //往目标路径写入当前这个文件
                    File file = new File(path + fileName);
                    file.createNewFile();
                    FileOutputStream writerStream = new FileOutputStream(path + fileName);
                    BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(writerStream, "UTF-8"));
                    writer.write(fileContent);
                    writer.close();
                }
            }
        } catch (DocumentException | IOException e) {
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            result=false;
        }
        return result;
    }

    @Override
    public void interruptRun() {

    }

    @Override
    public Data startDebug(DebugFormat debugFormat, List<VisualData> visualData, List<String> watchPoints) {
        data= new AtomicReference<>(new Data());
        String questionName=debugFormat.getQuestionFullName();
        String path=parentDir+ ID + "/" + questionName.substring(questionName.indexOf("-") + 1) + "/";
        this.pdb.setDir(path);
        File filePath = new File(path);
        if (!filePath.exists()) {
            Boolean result=creatFile(debugFormat.getContent());
            if(!result){
                Data data=new Data();
                data.setException("创建文件失败");
                this.data.set(data);
                return this.data.get();
            }
        }
        FileUtil.InsertContentByIndex(this.pdb.getDir()+ "Stu.py",debugFormat.getStuCode());
        if (p_debug != null && p_debug.isAlive()) p_debug.destroy();
        if (p_run != null && p_run.isAlive()) p_run.destroy();
        Thread timer =new Thread(()->{
            try {
                System.out.print("开始休眠了");
                Thread.sleep(sleepTime);
                System.out.print("我被叫醒了");
                if (debugThread != null && debugThread.isAlive()) {
//                  kill(userId);
                    debugThread.interrupt();
                    Thread.sleep(300);
                    data.set(pdb.getData());
                    data.get().setEnd(true);
                    data.get().setException("调试超时!");
                    pdb.quit();
                }

            } catch (InterruptedException | IOException e) {
                e.printStackTrace();
            }
        });
        debugThread =new Thread(()->{
            try {
                System.out.println("调试线程开始");
                //这里应该是从数据里面去找才对！
                if(getErrorOrderMap().size()==0) {
                    data.set(pdb.startDebug("debug",debugFormat.getBp(),watchPoints));
                    data.get().setStatus("debug");
                }
                else {
                    data.set(pdb.Repeat("RepeatDebug",debugFormat.getBp(), this.pdb.getRandomSeed(),this.pdb.getErrorOrderMap(),watchPoints));
                    data.get().setStatus("RepeatDebug");
                }
                if (timer.isAlive()) timer.interrupt();
            } catch (InterruptedIOException e) {
                e.printStackTrace();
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
//            if (runThread.isInterrupted()) {
//                data.set(pdb.getData());
//
//            }
        } finally {
//            checkData(data,userId);
        }
        p_debug = data.get().getP();
        data.get().setOutput(data.get().getOutput().replace("\r\n","<br>"));
        return data.get();
    }

    @Override
    public Data nextStepOj(String cmd) {
        data= new AtomicReference<>(new Data());
        if (p_debug != null && p_debug.isAlive()) {
            Thread timer =new Thread(()->{
                try {
                    System.out.print("开始休眠了");
                    Thread.sleep(sleepTime);
                    System.out.print("我被叫醒了");
                    if (debugThread != null && debugThread.isAlive()) {
//                  kill(userId);
                        debugThread.interrupt();
                        Thread.sleep(300);
                        data.set(pdb.getData());
                        data.get().setEnd(true);
                        data.get().setException("执行下一步超时!");
                        pdb.quit();
                    }

                } catch (InterruptedException | IOException e) {
                    e.printStackTrace();
                }
            });
            debugThread =new Thread(()->{
                try {
                    data.set(pdb.nextStep(cmd));
                    if (timer.isAlive()) timer.interrupt();
                } catch (InterruptedIOException e) {
                    e.printStackTrace();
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
//            if (runThread.isInterrupted()) {
//                data.set(pdb.getData());
//
//            }
            } finally {
//            checkData(data,userId);
            }
        }
        else {

            data.get().setException("调试进程异常中断！<br>");
        }
        p_debug = data.get().getP();
        data.get().setOutput(data.get().getOutput().replace("\r\n","<br>").replace("\n",""));
        return data.get();
    }

    @Override
    public Data nextStepLab(String cmd) {
        return null;
    }

    @Override
    public Data quitDebugOj() {
        Data data = new Data();
        try {
            if (debugThread.isAlive()) {
                //杀死系统中与此用户相关进程
                kill();
                debugThread.interrupt();
            }
            data = pdb.end();
        } catch (Exception e) {
            //e.printStackTrace();
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
        }
        return data;
    }

    @Override
    public Data quitDebugLab() {
        return null;
    }

    @Override
    public SocketMsg changeBreakPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat) {
        SocketMsg<Data> socketRes = new SocketMsg<>(SocketMsgEnum.ChangeBPRes.getType());
        if (p_debug != null && p_debug.isAlive()) {
            try {
                pdb.changeBp(breakPointOrWatchpointFormat.getAddPoints(), breakPointOrWatchpointFormat.getDelPoints());
            } catch (IOException e) {
                //e.printStackTrace();
                StringWriter errors = new StringWriter();
                e.printStackTrace(new PrintWriter(errors));

            }
        }

        return socketRes;
    }

    @Override
    public SocketMsg<Map<String, Object>> setWatchPoint(BreakPointOrWatchpointFormat breakPointOrWatchpointFormat) {
        SocketMsg<Map<String, Object>> socketMsg = new SocketMsg<>(SocketMsgEnum.SetWatchPointRes.getType());
        Map<String, Object> wpMap=null;
        if (p_debug != null && p_debug.isAlive()) {
            try {
                wpMap  = pdb.setWatchPoint(breakPointOrWatchpointFormat.getAddPoints(), breakPointOrWatchpointFormat.getDelPoints());
            } catch (IOException e) {
                //e.printStackTrace();
                StringWriter errors = new StringWriter();
                e.printStackTrace(new PrintWriter(errors));
            }
        }
        socketMsg.setContent(wpMap);
        return socketMsg;
    }

    @Override
    public SocketMsg getFollowVariate(String name) {
        return null;
    }

    @Override
    public void setRandomSeedAndErrorOrder(long randomSeed, Map<String, String> errorOrder) {

    }

    @Override
    public void setRandomSeedAndErrorOrder(Data data) {

    }

    @Override
    public void clearRandomSeedAndErrorOrder() {

    }

    @Override
    public Map<String, String> handleErrorOrder(String order, String action, Map<String, String> errorOrder) {
        return null;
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
                        data.set(pdb.getData());
                        data.get().setException("程序执行超时!");
                        data.get().setEnd(true);
                        pdb.quit();
                    }
                } catch (InterruptedException | IOException e) {
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
                }
            });

            inputThread = new Thread(() -> {
                try {
                    data.set(pdb.exeInput(inputStr));
                    if (timer.isAlive())
                        timer.interrupt();
                } catch (IOException e) {
                    //e.printStackTrace();
                    StringWriter errors = new StringWriter();
                    e.printStackTrace(new PrintWriter(errors));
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

            }

        } else
            data.get().setException("程序异常终止!");
        if (p_debug != null && p_debug.isAlive()) p_debug = data.get().getP();
        else if (p_run != null && p_run.isAlive()) p_run = data.get().getP();

        data.get().setOutput(data.get().getOutput().replace("\r\n","<br>"));
        return data.get();
    }

    private void kill() {
        new Killer(ID).run();
    }

    @Override
    public void interruptInput() {

    }

    @Override
    public void changeLastDebugDate(long timeStamp) {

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

    @Override
    public void cleanAllResource() throws IOException {
        if(Objects.nonNull(p_debug) && p_debug.isAlive()){
            p_debug.destroy();
        }
        if(Objects.nonNull(p_run) && p_run.isAlive()){
            p_run.destroy();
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
        if(Objects.nonNull(pdb.getReader())){
            pdb.getReader().close();
        }
        if(Objects.nonNull(pdb.getReader())){
            pdb.getWriter().close();
        }
    }

    public Pdb getPdb() {
        return pdb;
    }
}
