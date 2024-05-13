package com.anyview.gdb.utils.debugger.GDB.utils;

import com.anyview.gdb.utils.debugger.core.dto.VisualData;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.AnalLocal;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Variate;
import com.anyview.gdb.utils.debugger.core.utils.Killer;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.io.*;
import java.net.URL;
import java.util.*;

/**
 * @author ?
 * @description
 * @created ?
 * @Modified By ShallCanyon
 * @Modified time 2021-11-4 16:17
 */
@Slf4j
public class Gdb {
    private final String ID;

    public Process p;

    public GdbReader gdbReader;

    private BufferedWriter writer;

    private BufferedReader reader;

    //private StringBuilder s;

    private long randomSeed;

    private List<String> breakPoints;

    //第一个是名字  第二个才是所对应的东西 比如类
    private Map<String, Object> watchPoints;

    private int right_num;//正确结果次数

    private int error_num;//错误结果次数

    private int order;//当前调试的数据组次

    private String funcName;//学生文件入口函数的名称

    private String stuFileName = "Stu.cpp";//学生文件名

    private String lineNum;//行号

    private String status;
    private String cmd;
    private int errorOrder;
    private Map<String, String> errorOrderMap;


    private List<Integer> errorOrderList;
    private StringBuilder outputText = new StringBuilder();
    private Data data;
    //private List<VisualType> visualTypes;
    //private List<VisualRelationship> visualRelationships;
    private List<VisualData> visualData;
    private List<String> freedAddresses;

    // 记录malloc开辟出来的内存空间的首地址和大小
    private Map<String, String> allocAddressAndSize;

    //Debug下一步专用，记录还没开始下一步时程序所在的函数
    private String preFuncName;

    //进入check函数的次数
    private Integer checkNumber = 0;


    private boolean anyview_main = false;

    private static String initScript;

    static {
        try {
            URL resource = Gdb.class.getClassLoader().getResource("init.gdb");
            BufferedReader reader = new BufferedReader(new InputStreamReader(resource.openStream(), "utf-8"));
            String line;
            StringBuilder sb = new StringBuilder();

            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }

            initScript = sb.toString();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    public Gdb(String id) {
        this.ID = id;
    }

    public List<String> getFreedAddresses() {
        return freedAddresses;
    }

    public void setCheckNumber(Integer checkNumber) {
        this.checkNumber = checkNumber;
    }

    public Integer getCheckNumber() {
        return checkNumber;
    }

    public List<Integer> getErrorOrderList() {
        return errorOrderList;
    }

    public String dir;

    /**
     * 配置gdb的基础信息，比如输出格式等等
     *
     * @param dir 运行gdb的目标路径
     * @throws IOException
     */
    public void configGdb(String dir) throws IOException {
        BufferedWriter bw = new BufferedWriter(new FileWriter(dir + "init.gdb"));
        String fileStr = initScript;
        bw.write(fileStr);
        bw.flush();
        bw.close();
    }

    /**
     * 开启gdb并运行目标程序
     *
     * @param bp     断点
     * @param dir    程序所在目录
     * @param status 运行\调试\重复
     * @return
     * @throws IOException
     */
    public Data start(String bp, String dir, String status,
                      List<VisualData> visualData, List<String> watchPoints) throws IOException {
        //初始化成员变量
        this.dir = dir;
        this.visualData = visualData;
        freedAddresses = new ArrayList<>();
        allocAddressAndSize = new HashMap<>();
        breakPoints = new ArrayList<>();

        //前端传过来的断点是以，为分隔符的字符串，所以此处需要对断点进行切割
        String[] bps = bp.split(",");
        for (String b : bps) {
            b = b.trim();
            if (!b.equals("")) breakPoints.add(b);
        }


        //状态可以用重复运行，运行，debug，重复debug
        this.status = status;
        cmd = "start\n";
        funcName = "";
        //lineNum记录当前GDB运行到第几行
        lineNum = "";

        //data是返回前端的数据
        data = new Data();
        data.setStatus(status);
        //给GDB类赋值观察点数据
        init_watchPoints(watchPoints);

        //这是GDB输出信息
        outputText = new StringBuilder();

        //order代表当前运行的第order组数据
        right_num = error_num = order = 0;

        //如果状态中不包含Repeat则说明这道题没有做过，或者没有错题数据。所以要产生随机值
        if (!status.contains("Repeat")) {
            randomSeed = System.currentTimeMillis();
            errorOrderMap = new HashMap<>();
            errorOrderList = new ArrayList<>();
            errorOrder = -1;
        }


        data.setRandomSeed(randomSeed);

        //配置一下gdb的基础信息，比如输出格式等等
        configGdb(dir);


        //启动gdb
        //https://blog.csdn.net/chenthe1/article/details/131241341
        ProcessBuilder processBuilder = new ProcessBuilder("gdb", "-x", "init.gdb", dir + "Dx");
        processBuilder.directory(new File(dir));
        processBuilder.redirectErrorStream(true);
        p = processBuilder.start();
        //输出流，往GDB里面写命令，字符流
        writer = new BufferedWriter(new OutputStreamWriter(p.getOutputStream()));
        //输入流，读取GDB的输出，字符流
        reader = new BufferedReader(new InputStreamReader(p.getInputStream()));


        //把输出流和输入流都给Gdbreader统一管理
        gdbReader = new GdbReader(reader, writer);

        //这里读的就是"gdb", "-x", "init.gdb", dir + "Dx"这句话gdb的输出，判断有没有错误提示(如果有的话就结束)。把结果赋值给data
        gdbReader.read(data);

        log.info("data1:{} ",data.toString());


        //让gdb执行tb random(int)命令
        writer.write("tb random(int)\n");
        writer.flush();
        gdbReader.read(data);
        log.info("data2:{} ",data.toString());

        //每运行一次都要停在check函数中，以判断结果是否正确，以及根据不同状态做不同处理
        writer.write("b check_exec_printf\n");
        writer.flush();
        gdbReader.read(data);
        log.info("data3:{} ",data.toString());
        //阻塞在scanf，通知前端输入数据
        writer.write("b scanf\n");
        writer.flush();
        gdbReader.read(data);
        log.info("data4:{} ",data.toString());
        //阻塞在getchar，通知前端输入数据
        writer.write("b getchar\n");
        writer.flush();
        gdbReader.read(data);
        log.info("data5:{} ",data.toString());
        //阻塞在av_scan，通知前端输入数据
        writer.write("b av_scan\n");
        writer.flush();
        gdbReader.read(data);
        log.info("data6:{} ",data.toString());
        //阻塞在av-getchar，通知前端输入数据
        writer.write("b av_getchar\n");
        writer.flush();
        gdbReader.read(data);
        log.info("data7:{} ",data.toString());
        if (status.contains("Debug")) {
            writer.write("b av_free\n");
            writer.flush();
            gdbReader.read(data);
//            writer.write("b av_malloc\n");
//            writer.flush();
//            gdbReader.read(data);
//            writer.write("b av_realloc\n");
//            writer.flush();
//            gdbReader.read(data);
        }
        log.info("data8:{} ",data.toString());

        writer.write("p anyview_main\n");
        writer.flush();

        //确认这道题目的开始函数名
        anyview_main = !gdbReader.read(data).trim().equals("");

        //用户断点,调试的时候只有是当前运行是错误数据才会打断点
        if (!status.contains("Repeat") || (status.contains("Repeat") && order == errorOrder - 1))
            changeBp("add");

        //开始运行
        writer.write("run\n");
        writer.flush();
        //读取题目代码的输出
        gdbReader.flush(data);
        log.info("data9:{} ",data.toString());
        //判断是否已经结束，重定向(主要是对有断点，有可能停在其他文件中)
        if (!data.isEnd())
            redirect();

        //这里是回调

        //回到学生文件后，设置调试细节信息
        //这里获取所有信息

        log.info("data      9.9         :{} ",data.toString());
        setDebugDetails();

        log.info("data10:{} ",data.toString());
        return data;
    }


    /**
     * 下一步
     *
     * @param cmd next\step\continue
     * @return
     * @throws IOException
     */
    public Data nextStep(String cmd) throws IOException {
        gdbReader.setInterrupted(false);
        //s = new StringBuilder();
        data.clear();
        data.setRandomSeed(randomSeed);
        this.cmd = cmd;
        data.setStatus(status);
        data.setLineNum(lineNum);
        String lastLineNum = lineNum;

        //当前程序所在的函数
        preFuncName = getFuncName();

        writer.write(cmd);
        writer.flush();
        gdbReader.flush(data);

        // 若断点设在循环条件处，下一次循环时会停两次，这里还不太懂
        setLineNum();
        String newLineNum = data.getLineNum();
        if (newLineNum.equals(lastLineNum) && !cmd.equals("continue\n")) {
            writer.write(cmd);
            writer.flush();
            gdbReader.flush(data);
        }
        //

        data.setLineNum(lastLineNum);

        //回调函数到学生文件
        if (!data.isEnd())
            redirect();


        setDebugDetails();

        return data;
    }

    /**
     * 跳出当前函数，若在其他函数执行finish，若在主函数执行continue 因为主函数不能执行finish
     *
     * @return Data
     * @throws IOException
     */
    public Data skipOut() throws IOException {
        cmd = "skipOut";
        //当前在哪个函数
        preFuncName = getFuncName();
        gdbReader.setInterrupted(false);
        data.clear();
        data.setRandomSeed(randomSeed);
        data.setStatus(status);
        data.setLineNum(lineNum);

        if ("main".equals(preFuncName)) {
            writer.write("continue\n");
            writer.flush();
            gdbReader.flush(data);
        } else {
            writer.write("finish\n");
            writer.flush();
            gdbReader.flush(data);
//            若当前函数有返回值，执行finish会停留在调用处，所以需要再执行next
            boolean equals = "void".equals(getFuncType(preFuncName));
            if (!equals) {
                writer.write("next\n");
                writer.flush();
                gdbReader.flush(data);
            }
        }
        if (!data.isEnd()) {
            redirect();
        }
        setDebugDetails();
        return data;
    }

    /**
     * 根据函数名获取函数返回类型
     *
     * @param name 函数名
     * @return
     * @throws IOException
     */
    private String getFuncType(String name) throws IOException {
        writer.write("ptype " + name + "\n");
        writer.flush();
        String read = gdbReader.read(data);
//        read:type = double (void)
        int start = read.indexOf("=");
        int end = read.indexOf("(");
        return read.substring(start + 2, end - 1).trim();
    }

    /**
     * 重新开启调试
     *
     * @return
     * @throws IOException
     */
    public Data restartDebug() throws IOException {
        gdbReader.setInterrupted(false);
        //s = new StringBuilder();
        data.clear();
        data.setRandomSeed(randomSeed);
        data.setStatus(status);

        //如果gdb中有正在运行的程序，再次输入run会重新开启调试，并且保留断点等信息
        writer.write("run\n");
        writer.flush();
        writer.write("y\n");
        writer.flush();
        ;
        gdbReader.flush(data);

        //重定向，回到用户代码中来
        if (!data.isEnd()) {
            redirect();
        }
        //获取调试信息
        setDebugDetails();
        return data;
    }

    /**
     * 退出gdb
     *
     * @throws IOException
     */
    public void quit() throws IOException {
        if (reader != null) reader.close();
        if (writer != null) writer.close();
        if (p != null) p.destroy();

        Killer.KILLER_THREAD_POOL.submit(new Killer(ID));
        data.setEnd(true);
    }


    /**
     * 结束调试
     *
     * @return
     */
    public Data end() throws IOException {
        data = new Data();
        quit();
        data.setP(p);
        data.setErrorOrder(errorOrderMap);
        data.setRandomSeed(randomSeed);
        data.setStatus("quitDebug");
        return data;
    }


    /**
     * 复原至第一组错误数据
     *
     * @param bp
     * @param dir
     * @param status
     * @param randomSeed
     * @param errorOrderMap
     * @return
     * @throws IOException
     */
    public Data repeat(String bp, String dir, String status, long randomSeed, Map<String, String> errorOrderMap,
                       List<VisualData> visualData, List<String> watchPoints) throws IOException {

        //如果是重复运行，首先需要给gdb赋值随机值和错误数据
        this.randomSeed = randomSeed;
        this.errorOrderMap = new HashMap<>(errorOrderMap);

        this.errorOrderList = new ArrayList<>();
        //errorOrderMap是包含错误数据具体内容的，errorOrderList是记录错误记录下标的
        for (String key : errorOrderMap.keySet()) {
            errorOrderList.add(Integer.parseInt(key));
        }

        this.errorOrder = -1;
        //获取下一组错误数据的下标，以方便判断当前运行数据是不是错误运行数据
        getNextErrorOrder();

        data = start(bp, dir, status, visualData, watchPoints);
        data.setErrorOrder(this.errorOrderMap);

        return data;
    }


    public Data exeInput(String inputStr) throws IOException {
        data.clear();
        gdbReader.setInterrupted(false);
        if (!inputStr.endsWith("\n")) inputStr += "\n";
        writer.write(inputStr);
        writer.flush();
        gdbReader.judgeInput(data);
        System.out.print("336此时长度为" + this.errorOrderMap.size() + "\n");
        if (!data.isNeedInput()) {
            if (cmd.equals("continue\n") || status.contains("Run")) {
                writer.write("continue\n");
                writer.flush();
                gdbReader.flush(data);
            } /*else {
                writer.write("step\n");
                writer.flush();
                gdbReader.flush(data);
            }*/

            if (!data.isEnd()) redirect();
        }
        setDebugDetails();
        return data;
    }


    /**
     * 更改调试进程中的断点
     *
     * @param addBp 增加的断点
     * @param delBp 删除的断点
     * @throws IOException
     */
    public void changeBp(String addBp, String delBp) throws IOException {
        setBP(addBp, "add");
        setBP(delBp, "del");
    }


    /**
     * 重复调试过程用户断点的清除和添加
     *
     * @param action
     * @throws IOException
     */
    private void changeBp(String action) throws IOException {
        if (breakPoints.isEmpty()) return;
        //b 是 break缩写
        String cmd = action.equals("add") ? "b " : "clear ";

        for (String b : breakPoints) {
            writer.write(cmd + stuFileName + ":" + b + "\n");
            writer.flush();
            gdbReader.read(data);
        }
    }


    /**
     * 调试进程中设置断点
     *
     * @param bp     断点
     * @param action 增加/删除 add/del
     * @throws IOException
     */
    private void setBP(String bp, String action) throws IOException {
        if (bp == null || bp.equals("")) return;

        String[] bps = bp.split(",");
        String cmd = action.equals("add") ? "b " : "clear ";

        for (String value : bps) {
            if (action.equals("add") && !breakPoints.contains(value) && !value.equals("")) breakPoints.add(value);
            else if (action.equals("del")) breakPoints.remove(value);

            writer.write(cmd + stuFileName + ":" + value + "\n");
            writer.flush();
            gdbReader.read(data);
        }
    }


    /**
     * 设置观察点
     *
     * @param addWP 增加的观察点名称
     * @param delWP 删除的观察点名称
     *              多个观察点用英文逗号分隔
     * @return
     * @throws IOException
     */
    public Map<String, Object> setWatchPoint(String addWP, String delWP) throws IOException {

        synchronized (watchPoints) {
            int i;
            if (delWP != null) {
                String[] del = delWP.split(",");

                for (i = 0; i < del.length; i++) {
                    if (!del[i].trim().equals("")) {
                       /* for (String key : watchPoints.keySet()) {
                            String currentKey = key.replaceAll("\\s*|\r|\n|\t", "");
                            String delKey = del[i].replaceAll("\\s*|\r|\n|\t", "");
                            if (currentKey.equals(delKey)) {
                                watchPoints.remove(key);
                                break;
                            }
                        }*/
                        watchPoints.remove(del[i]);
                    }
                }
            }

            if (addWP != null) {
                String[] add = addWP.split(",");
                for (i = 0; i < add.length; i++) {
                    Boolean flag = true;
                    if (!add[i].trim().equals("")) {
                        for (String key : watchPoints.keySet()) {
                            String keyNew = key.replaceAll("\\s*|\r|\n|\t", "");
                            if (keyNew.equals(add[i].replaceAll("\\s*|\r|\n|\t", "")))
                                flag = false;
                        }
                    }
                    if (flag) watchPoints.put(add[i], "");
                }
            }

            this.setWPValue();
            return watchPoints;
        }
    }

    private void init_watchPoints(List<String> watchPoints) {
        this.watchPoints = new LinkedHashMap<>();
        synchronized (watchPoints) {
            for (String wp : watchPoints) {
                if (!wp.trim().equals("") && !this.watchPoints.containsKey(wp))
                    this.watchPoints.put(wp, "");
            }
        }
    }


    /**
     * 设置观察点的值
     *
     * @throws IOException
     */
    private void setWPValue() throws IOException {
        //来到这里是 watchPoint整合了add 和 del
        synchronized (watchPoints) {
            AnalLocal analLocal = new AnalLocal(p, data);
            analLocal.setFreedAddresses(freedAddresses);

            List<String> names = new ArrayList<>();
            List<Variate> variates = null;
            for (String key : watchPoints.keySet()) {
                String processedKey = key.replaceAll("\\s*|\r|\n|\t", "");
                writer.write("p " + processedKey + "\n");
                writer.flush();
                String value = gdbReader.read(data);

                if (value.contains("No symbol")
                        || value.contains("There is no member named ")
                        || value.contains("Cannot access memory")
                        || value.contains("cannot subscript")) {
                    watchPoints.put(key, "未找到");
                } else {
                    names.add(processedKey);
                }
            }

            if (names.size() > 0) {
                variates = analLocal.divideType(names);
                for (Variate var : variates) {
                    for (String key : watchPoints.keySet()) {
                        String currentKey = key.replaceAll("\\s*|\r|\n|\t", "");
                        if (currentKey.equals(var.getName().replaceAll("\\s*|\r|\n|\t", ""))) {
                            var.setName(key);
                            watchPoints.put(var.getName(), var);
                            break;
                        }
                    }
                }
            }

            data.setWatchPoint(watchPoints);
        }
    }


    /**
     * 设置函数调用栈信息
     */
    private List<String> getBackTrace(boolean trim) throws IOException {
        writer.write("bt\n");
        writer.flush();
        String[] bts = gdbReader.read(data).replaceFirst("#", "").split("\n");
        log.info("data9.5:{}",data.toString());
        for (int i = 0; i < bts.length; i++) {
            int start = bts[i].indexOf(" in "), end;
            start = start == -1 ? bts[i].indexOf(" ") + 1 : start + 4;
            if (trim) {
                end = bts[i].indexOf(" at ", start);

                String lineNumber = null;
                if (bts[i].contains("at")) {
                    int lineIndex = bts[i].lastIndexOf(":");
                    if (lineIndex != -1) {
                        lineNumber = bts[i].substring(lineIndex + 1).trim();
                    }
                }

                if (end != -1) {
                    bts[i] = bts[i].substring(start, end);
                }

                bts[i] = bts[i].replace("\n", "").replace("\t", "").trim();
                if (lineNumber != null) {
                    bts[i] = bts[i] + " Line " + lineNumber;
                }

            } else {
                bts[i] = bts[i].substring(start).replace("\n", "")
                        .replace("\t", "").trim();
            }

            String temp;
            while ((start = bts[i].indexOf("\\", start + 1)) != -1) {
                if (!(bts[i].charAt(start + 1) == '\\')) { //除去无效字符
                    end = bts[i].indexOf("\"", start);
                    if (end > start) {
                        temp = bts[i].substring(start, end);
                        bts[i] = bts[i].replace(temp, "");
                    }
                } else start++;
            }
        }

        List<String> backTrace = Arrays.asList(bts);
        if (!anyview_main) backTrace = backTrace.subList(0, backTrace.size() - 1);

        return backTrace;
    }

    /**
     * 获取当前程序所在的函数
     *
     * @return
     * @throws IOException
     */
    private String getFuncName() throws IOException {
        String bt = getBackTrace(true).get(0);
        int end = bt.indexOf("(");

        return end == -1 ? bt : bt.substring(0, end).trim();
    }


    /**
     * 设置行号
     */
    private void setLineNum() throws IOException {
        if (!data.isEnd() && !data.isNeedInput()) {
            List<String> bts = getBackTrace(false);
            if (bts.size() > 0) {
                String line = bts.get(0);
                int index = line.lastIndexOf(":");
                if (index != -1) lineNum = line.substring(index + 1).trim();
            }
        }

        data.setLineNum(lineNum);
    }


    /**
     * 判断是否执行到非学生文件并返回至学生文件
     *
     * @throws IOException
     */
    private void redirect() throws IOException {
        String fileName, function;
        //获取gdb当前的调用栈信息，用于判断当前gdb停留在哪个文件。下面都是对GDB的输出做处理，以便以提取出目前停留再哪个文件和哪个函数
        List<String> bts = getBackTrace(false);
        log.info("bts:{}",bts.toString());
        if (bts.size() > 0) {
            int start, end;
            String funcStr = bts.get(0);
            //System.out.println("str: " + funcStr);
            if ((start = funcStr.indexOf(" at ")) != -1) start += 4;
            else if ((start = funcStr.indexOf(" from ")) != -1) start += 6;
            end = funcStr.lastIndexOf(":");
            if (start >= 0) {
                fileName = end > 0 ? funcStr.substring(start, end).trim() : funcStr.substring(start).trim();//文件名
                if ((start = fileName.lastIndexOf("/")) != -1) fileName = fileName.substring(start + 1);
            } else fileName = "unknownFile";

            end = funcStr.indexOf("(");
            function = end == -1 ? funcStr : funcStr.substring(0, end).trim();//函数名

        } else {
            fileName = "Dx.cpp";
            function = "main";
        }


        //获取学生入口函数名，如果gdb停留在Stu.cpp那肯定当前的函数名就是学生入口函数名
        //这里无需担心Run或者RepeatRun的时候无法获取funcName。因为在这两个状态中，不需要用到这个变量
        if (funcName.equals("") && status.contains("Debug") && fileName.equals(stuFileName)) {
            funcName = function;
        }

        //如果gdb程序停留在Tool.cpp中的random函数中
        //先调用srand函数把随机值种子赋值，然后可还原出用户原本的随机数据值
        if (function.equals("random") && fileName.equals("Tools.cpp")) {
            System.out.println("call srand " + randomSeed + " " + status);
            writer.write("call (void)srand(" + randomSeed + ")\n");
            writer.flush();
            gdbReader.read(data);
            writer.write("continue\n");
            writer.flush();
            gdbReader.flush(data);
            //因为GDB执行完上述命令后，会继续往下走。可能停在其他文件或者函数，所以再redirect，确保它回到学生函数。
            if (!data.isEnd()) redirect();
            return;
        }

        if (function.contains("av_malloc") || function.contains("av_realloc")) {
            writer.write("next\n");
            writer.flush();
            gdbReader.read(data);
            writer.write("p size\n");
            writer.flush();
            String size = gdbReader.read(data);
            writer.write("p p\n");
            writer.flush();
            String address = gdbReader.read(data);

            size = size.substring(size.indexOf("=") + 2).trim();
            address = address.substring(address.indexOf(")") + 2).trim();

            allocAddressAndSize.put(address, size);

            writer.write("finish\n");
            writer.flush();
            gdbReader.flush(data);
            writer.write("next\n");
            writer.flush();
            gdbReader.flush(data);
            if (!data.isEnd()) {
                continueByCmd();
                redirect();
            }

            return;
        }

        //av_free
        if (function.equals("av_free") && fileName.equals("Tools.cpp") && !bts.get(1).contains("Stds.cpp")) {
            writer.write("p ptr\n");
            writer.flush();
            String freedAddr = gdbReader.read(data);
            freedAddr = freedAddr.substring(freedAddr.indexOf(")") + 2).trim();
            int index = freedAddr.indexOf("\"");
            if (index != -1) freedAddr = freedAddr.substring(0, index).trim();
            freedAddresses.add(freedAddr);
            writer.write("finish\n");
            writer.flush();
            gdbReader.flush(data);

            if (!data.isEnd()) {
                continueByCmd();
                redirect();
            }
            return;
        }

        //scanf | getchar
        //之所以要在scanf和getchar上打断点(停留在scanf和getchar函数体内)原因是:阻塞在scanf中，对于不同运行状态，分情况处理。并不是遇到scanf都需要用户输入的
        //在Repeat中，如果当前数据不是错误数据，那么便不需要用户输入。
        if (function.contains("scanf") || function.contains("getchar")
                || function.contains("av_scan") || function.contains("av_getchar")) {
            System.out.print("609此时长度为" + this.errorOrderMap.size() + "\n");
            //如果状态中不包含Repeat，说明此时是Run或者Debug。说明它没有错误数据，那便需要用户输入。
            //还有一种状态需要用户输入，便是当前状态包含Repeate，而且当前运行数据是错误数据。
            if (!status.contains("Repeat") || (status.contains("Repeat") && order == errorOrder - 1)) {
                writer.write("finish\n");
                writer.flush();
                //finish就是执行完scanf等函数，然后判断是否需要用户输入
                //按照正常逻辑遇到scanf(不是Repeat)的时候肯定是需要输入的，为何这里还要判断是否需要输入呢？原因是因为：
                // c语言scanf如果输入类型错误，会导致之后所有的scanf语句无效，所以这里还是要简单判断一下的。
                //假设学生代码只有一个scanf(不是Repeat)则肯定是需要输入的
                gdbReader.judgeInput(data);
                //若需要输入直接return回去
                //若用户不需要输入，此时c语言是不会报错的，所以我们也不会直接退出调试或者运行，而是continue或者step继续往下走。
                if (!data.isNeedInput()) {
                    if (cmd.equals("continue\n") || status.contains("Run")) {
                        writer.write("continue\n");
                        writer.flush();
                        gdbReader.flush(data);
                    } else {
                        writer.write("step\n");
                        writer.flush();
                        gdbReader.flush(data);
                    }
                    if (!data.isEnd()) redirect();
                }

            } else {
                //如果是包含repeat则不需要用户重新输入，所以执行return
                writer.write("return\n");
                writer.flush();
                gdbReader.read(data);
                //return出去之后，是刚好停留在scanf的下一行，所以需要执行continue。
                writer.write("continue\n");
                writer.flush();
                gdbReader.flush(data);
                if (!data.isEnd()) redirect();
            }
            //这里return是指当用需要输入时候，先把gdb阻塞在av_scan中，然后直接返回前端，让用户输入后执行exeInput函数来给gdb输入数据。
            return;
        }

        //停在非学生文件
        if (!fileName.equals(stuFileName) && !data.isEnd()) {
            String mainFileName = "Dx.cpp";

            //停在主文件 && !function.contains("visit")
            //执行完学生代码，再点下一步就到了Dx.cpp中的save_exe(),但是这个函数我们是不给学生调式的，所以在funcName(学生函数入口)打一个断点，然后continue到check函数
            if (fileName.equals(mainFileName) && !function.contains("visit")) {
                assert !funcName.equals("");
                //之所以要在学生函数这里打断点是因为，用户当前点击的是step或者next。按照预期设想，做题页面的高亮行应该停在学生代码的第一行。那个在学生函数头这里打上断点后
                //再执行continue，那就可以回到学生代码的第一行。如果不在学生函数那里打断点，直接执行continue，做题页面的高亮行会回到学生第一处断点。
                if (status.equals("Debug")) {
                    writer.write("tb " + funcName + "\n");
                    writer.flush();
                    gdbReader.read(data);
                }

                writer.write("continue\n");
                writer.flush();
                gdbReader.flush(data);
                //按逻辑来说上面continue就到了check，在这过程中是不会出现错误的，所以应该不用判断是否结束
                if (data.isEnd()) return;
            }
            //停在非主文件，也就是Tool.cpp文件中，直接退出
            else {

                //进入check函数次数，用于统计测试数据组数(没有exception的情况下)
                checkNumber++;
                writer.write("finish\n");
                writer.flush();
                gdbReader.flush(data);

                //按照目前的代码，不会发生停留在Dx.cpp且不是check函数的
                if (!function.contains("check_exec_printf")) {
                    if (!data.getLineNum().isEmpty() && cmd.equals("step\n")) {
                        String lastLineNum = data.getLineNum();
                        setLineNum();
                        String newLineNum = data.getLineNum();

                        if (newLineNum.equals(lastLineNum) && !data.isEnd()) {
                            writer.write("next\n");
                            writer.flush();
                            gdbReader.flush(data);
                        }
                    }
                }
                //停在check函数
                else {
                    //if (function.contains("check_exec_printf")) {
                    judgeResult();
                    freedAddresses = new ArrayList<>();
//                    if (status.contains("Repeat") && order == errorOrder) {//已运行完最后一个错误数据组，因为在  judgeResult已经获取了下一组错误数据
//                        //如果还是相等，说明已经没有下一组数据了
//                        quit();
//                        return;
//                    }
                    //没有错误数据的调试或者运行
                    if (status.equals("Debug") || status.equals("Run")) {
                        if (status.equals("Debug") && !cmd.equals("continue\n")) {
                            //给学生入口函数打断点，因为你是没错误数据，你执行这次肯定要重新回到学生函数，再次调试
                            writer.write(("tb " + funcName + "\n"));
                            writer.flush();
                            gdbReader.read(data);
                        }

                        writer.write("continue\n");
                        writer.flush();
                        gdbReader.flush(data);
                        if (data.isEnd()) {
                            return;
                        }
                    }
                    if (status.contains("Repeat")) {
                        switch (status) {
                            case "RepeatRun":
                                //如果只是重复运行的话，直接continue便会把学生函数再运行一遍后，又再次停在check函数(假如学生函数没有输入的话)
                                writer.write("continue\n");
                                writer.flush();
                                gdbReader.flush(data);
                                break;
                            case "RepeatRunSingle":
                                if (order < errorOrder && data.getOutput().isEmpty()) {
                                    writer.write("continue\n");
                                    writer.flush();
                                    gdbReader.flush(data);
                                }
                                break;
                            case "RepeatDebug":
                                if (order < errorOrder) {
                                    if (order == errorOrder - 1) {
                                        //这里就是要对错误数据重新添加断点，之前在judgelResult那里全面清空断点，这里加回去
                                        changeBp("add");
                                        //给学生函数打断点，重新回到学生函数再次调试，因为order==errorOrder=1
                                        if (cmd.equals("step\r\n") || cmd.equals("next\r\n")) {
                                            //给学生入口函数打断点
                                            writer.write("tb " + funcName + "\n");
                                            writer.flush();
                                            gdbReader.read(data);
                                        }
                                    }
                                    //执行continue，将会再次到达学生函数第一行，这样开启新一轮的调试，从学生函数的第一行开始
                                    writer.write("continue\n");
                                    writer.flush();
                                    gdbReader.flush(data);
                                }
                                break;
                        }
                    }
                }

            }

            if (!data.isEnd()) redirect();//二次确认是否已经回到学生文件

        }
    }

    /**
     * 调试时，我们给av_malloc、av_free等函数打了断点
     * 要根据操作的类型（start、continue、next、skipOut）来决定应该让程序停留在哪个地方
     */
    private void continueByCmd() throws IOException {


        if (cmd.equals("start\n") || cmd.equals("continue\r\n")) {
            writer.write("continue\n");
            writer.flush();
            gdbReader.flush(data);
        }

        //获取当前程序所在的函数
        String nowFuncName = getFuncName();
        //调试中，进行next正常应该进入当前程序的下一行
        //但如果要next的是一个函数A ，并且函数中还调用了free/alloc函数，则程序会在free/alloc函数中停下，然后在进行finish跳出free/alloc函数
        //此时程序应该是停留在函数A中free()/alloc()的下一行，所以还应该做一些处理让程序回到函数A的下一行
        //skipOut也是类似next的逻辑
        if (StringUtils.isNotEmpty(preFuncName) && !preFuncName.equals(nowFuncName) && (cmd.contains("next") || "skipOut".equals(cmd))) {

            //因为函数A中也有可能调用了其他函数B，而函数B中有free()/malloc()，所以要用一个循环保证程序能够回到函数A的下一行
            while (!data.isEnd() && !nowFuncName.equals(preFuncName)) {
                writer.write("finish\n");
                writer.flush();
                gdbReader.flush(data);
                if (!data.isEnd()) redirect();
                // 如果程序停留在断点处，则停止finish
                String bt = getBackTrace(false).get(0);
                String breakPointLine = bt.substring(bt.indexOf(":") + 1);
                if (breakPoints.contains(breakPointLine)) return;
                nowFuncName = getFuncName();

            }

            //此时程序是在函数A的下一行，如果是进行next操作就已经结束了，但如果是skipOut则要再进行一次finish
            if (!data.isEnd() && "skipOut".equals(cmd)) {
                if ("main".equals(nowFuncName)) {
                    writer.write("continue\n");
                    writer.flush();
                    gdbReader.flush(data);
                } else {
                    writer.write("finish\n");
                    writer.flush();
                    gdbReader.flush(data);
                }
            }
        }

        if (!data.isEnd()) redirect();
    }

    /**
     * 判断运行结果是right还是error
     *
     * @throws IOException
     */
    private void judgeResult() throws IOException {
        //无论正确与否，order都要加1，因为你执行到这步肯定已经执行完了一组数据
        order += 1;
        //下面746-753行是对这次运行是否正确，以及不同运行状态下对本次运行结果的取舍问题
        //data.getOutput().replace(outputText, "")这步是把check函数之前的输出先暂时隐藏，只看本次结果是否有riht或者error，以此判断是否正确
        boolean flag = data.getOutput().replace(outputText, "").contains("=RIGHT=");
        //保存输出结果，如果不包含repeat(既第一次运行或者调试)把之前的运行结果添加至outputText(gdb类里面的)
        if (!status.contains("Repeat")) {
            outputText.append(data.getOutput().replace(outputText, ""));
        }
        //在重复调试或者运作中，如果当前的运行数据不是错误数据，则这组数据的输出要做处理
        else if (order != errorOrder) {
            data.clearUnusefulOutput();
        }
        //在重复调试或者运作中，当前的运行数据是错误数据，除了要把之前的运行结果添加至outputText(gdb类里面的)，还要添加一个换行符号
        else if (order == errorOrder) {
            outputText.append(data.getOutput().replace(outputText, "").trim()).append("\n");
        }
        //如果错了
        if (!flag) {
            //运行错误次数加1
            error_num += 1;
            //如果是第一次运行且错了，如果是重复运行且当前运行数据是错误数据
            if (!status.contains("Repeat") || (status.contains("Repeat") && order == errorOrder)) {
                //如果是第一次运行且错了
                if (!errorOrderList.contains(order)) {
                    //把这个错误记录添加至errorOrderMap.
                    errorOrderMap.put(String.valueOf(order), getErrorResult());
                    //如果是重复运行且当前错误数据还是错了，把前端的标识符号变成2(说明用户重复运行后还是错了)
                } else if (errorOrderMap.get(String.valueOf(order)).charAt(1) == '0') {
                    errorOrderMap.replace(String.valueOf(order), "2" + getErrorResult().substring(1));
                }
            }

        }
        //如果本组数据是正确的
        else {
            right_num += 1;
            //如果是重复运行且当前错误数据对了。如果你是Repeat的，对于之前已经正确的数据，无论你本次正确与否，我们都不会管
            if (status.contains("Repeat") && order == errorOrder) {
                errorOrderMap.replace(String.valueOf(order), "1" + errorOrderMap.get(String.valueOf(order)).substring(1));
            }
        }
        data.setErrorOrder(errorOrderMap);


        //设置非重复状态的正误次数
        if (!status.contains("Repeat")) {
            data.setRight_num(right_num);
            data.setError_num(error_num);
        }

        //设置重复状态的正误次数
        if (status.contains("Repeat") && order == errorOrder) {
            int right = 0, error = 0;

            for (Integer i : errorOrderList) {
                if (errorOrderMap.get(String.valueOf(i)).charAt(0) != '1') error++;
                else right++;

                if (i == order) break;
            }

            data.setRight_num(right);
            data.setError_num(error);
        }

        //获取下一个错误数据组次
        if (order == errorOrder) {
            getNextErrorOrder();

            //如果用户此时是重复调试的话，这组数据结束了所以要把断点清空，在redirect在遇到下一组错误数据时候会再次打上断点。但每次运行完都要清空断点
            if (status.equals("RepeatDebug")) {
                changeBp("del");
            }
        }

    }


    /**
     * 设置运行出错数据的结果
     */
    private String getErrorResult() {
        String outputText = this.outputText.toString();
        List<Integer> indexes = new ArrayList<>();
        String result = "";

        while (outputText.contains("=RIGHT=") || outputText.contains("-ERROR-")) {
            int i = outputText.indexOf("=RIGHT=");
            int j = outputText.indexOf("-ERROR-");
            if (i != -1) {
                indexes.add(i);
                outputText = outputText.replaceFirst("=RIGHT=", "=THGIR=");
            }
            if (j != -1) {
                indexes.add(j);
                outputText = outputText.replaceFirst("-ERROR-", "-RORRE-");
            }
        }

        Collections.sort(indexes);
        int size = indexes.size();
        if (size == 1) {
            result = outputText;
        } else if (size > 1) {
            result = outputText.substring(indexes.get(size - 2) + 14);
        }

        //第一位标识是否通过，0未通过，1通过；第二位标识是否被禁用，0未被禁用，1已禁用
        return "00" + result.replace("\n", "<br>")
                .replace("-RORRE-", "-ERROR-")
                .replace(" ", "&nbsp;");
    }


    /**
     * 处理获取的运行结果，删去不必要的信息
     */
    private void dealOutput() {
        String outputText = data.getOutput();
        String[] regex = new String[]{"", "", "", "", "Continuing."};
        int i, start, end;

        if ((start = outputText.indexOf("Starting program:")) != -1) {
            end = outputText.indexOf("\n", start);
            regex[0] = outputText.substring(start, end + 1);
        }

        if ((start = outputText.indexOf("[New Thread")) != -1) {
            end = outputText.lastIndexOf("[New Thread");
            end = outputText.indexOf("\n", end);
            regex[1] = outputText.substring(start, end + 1);
        }

        if ((start = outputText.indexOf("[Inferior")) != -1) {
            regex[2] = outputText.substring(start);
        }

        if ((start = outputText.indexOf("[Thread")) != -1) {
            end = outputText.indexOf("\n", start);
            regex[3] = outputText.substring(start, end + 1);
        }

        for (i = 0; i < 5; i++) {
            outputText = outputText.replace(regex[i], "");
        }

        data.replaceOutput(outputText);
    }

    /**
     * 设置data行号、局部变量、堆栈和观察点等信息
     *
     * @throws IOException
     */
    private void setDebugDetails() throws IOException {
        //只用在Debug或者RepeatDebug，不需要输入，前面没有出错，没有结束才会有调试信息
        if (!data.isNeedInput() && data.getException().equals("") && !data.isEnd() && p.isAlive() &&
                (status.equals("Debug") || (status.equals("RepeatDebug") && order == errorOrder - 1))) {
            //存储变量的对象，里面还包括了p的输入输出流，因为getLocal方法是在AnaLocal类中独自解析变量，所以需要输入输出流来与gdb进行信息互传
            AnalLocal analLocal = new AnalLocal(p, data);

            //这一部分和可视化相关
            analLocal.setFreedAddresses(freedAddresses);
            analLocal.setAllocAddressMap(allocAddressAndSize);

            log.info("analLocal            :{} ",analLocal.toString());
            log.info("freedAddresses            :{} ",freedAddresses);
            log.info("allocAddressAndSize            :{} ",allocAddressAndSize);
            log.info("visualData            :{} ",visualData);
            //解析局部遍历
            analLocal.getLocalNew(visualData);
            log.info("analLocal            :{} ",analLocal.toString());
            List<String> bts = getBackTrace(true);
            if (bts.get(bts.size() - 1).contains("execute"))
                bts = bts.subList(0, bts.size() - 1);
            data.setBackTrace(bts);

            setWPValue();
        }
        //设置行号，更新一下GDB运行到哪一行
        setLineNum();

        //处理获取的运行结果，删去不必要的信息
        dealOutput();
        data.setP(p);

        if (data.isEnd())
            data.setOrder(order);
        else
            data.setOrder(order + 1);
        if (!data.getException().equals("")) {
            outputText.append(data.getOutput()).append("<br>--------ERROR--------");
            errorOrderMap.put(String.valueOf(order + 1),
                    getErrorResult() + "<br>" +
                            data.getException().replace("please check your code", ""));
        }


        if (status.contains("Repeat") && order == errorOrder - 1 && !data.getOutput().trim().equals("")
                && !outputText.toString().contains(data.getOutput().trim())) {
            outputText.append(data.getOutput());
        }

        if (!status.contains("Repeat") && !outputText.toString().contains(data.getOutput().trim())) {
            outputText.append(data.getOutput());
        }

        if (data.isEnd())
            quit();
    }


    /**
     * 获取下一个未被禁用的错误数据组次
     */
    private void getNextErrorOrder() {
        Collections.sort(errorOrderList);
        for (Integer i : errorOrderList) {
            if (i > errorOrder && (errorOrderMap.get(String.valueOf(i)).charAt(1) == '0')) {
                errorOrder = i;
                break;
            }
        }
    }


    public void setErrorOrder(Map<String, String> errorOrderMap) {
        this.errorOrderMap = errorOrderMap;
    }

    public Map<String, String> getErrorOrder() {
        return this.errorOrderMap;
    }

    public Process getP() {
        return this.p;
    }

    public Data getData() {
        return this.data;
    }

    public int getOrder() {
        return order;
    }

    public int getErrorOrderIndex() {
        return errorOrder;
    }


    public BufferedWriter getWriter() {
        return writer;
    }

    public BufferedReader getReader() {
        return reader;
    }
}
