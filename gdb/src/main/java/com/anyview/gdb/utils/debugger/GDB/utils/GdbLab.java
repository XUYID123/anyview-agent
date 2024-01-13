package com.anyview.gdb.utils.debugger.GDB.utils;

import com.anyview.gdb.exception.NullBackTraceInfoException;
import com.anyview.gdb.utils.debugger.core.dto.VisualData;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.AnalLocal;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Variate;
import com.anyview.gdb.utils.debugger.core.enums.WokeTypeEnum;
import com.anyview.gdb.utils.debugger.core.utils.Killer;
import lombok.extern.slf4j.Slf4j;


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
public class GdbLab {
    private final String ID;

    public Process p;

    public GdbReader gdbReader;

    private BufferedWriter writer;

    private BufferedReader reader;

    private Map<String, Object> watchPoints;
    //行号
    private String lineNum;


    /**
     * 文件路径
     */
    private String path;

    /**
     * 学生所有文件的文件名
     */
    private List<String> currentUserFileNameList;

    private String status;

    private String cmd;

    private StringBuilder outputText = new StringBuilder();

    private Data data;

    private List<VisualData> visualData;

    private List<String> freedAddresses;

    /**
     * 作业类型
     */
    private WokeTypeEnum wokeTypeEnum;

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

    public GdbLab(String id) {
        this.ID = id;
    }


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
     * @param codeFileBreakPointInfo 断点信息
     * @param dir                    程序所在目录
     * @param status                 运行\调试
     * @return
     * @throws IOException
     */
    public Data startLab(Map<String, List<String>> codeFileBreakPointInfo, String dir, String status,
                         List<VisualData> visualData, List<String> watchPoints) throws IOException {
        //初始化成员变量
        this.visualData = visualData;
        freedAddresses = new ArrayList<>();

        //状态可以用运行，debug
        this.status = status;
        cmd = "start\n";
        //lineNum记录当前GDB运行到第几行
        lineNum = "";

        //data是返回前端的数据
        data = new Data();
        data.setStatus(status);
        //给GDB类赋值观察点数据
        initWatchPoints(watchPoints);

        //这是GDB输出信息
        outputText = new StringBuilder();

        //配置一下gdb的基础信息，比如输出格式等等
        configGdb(dir);


        //启动gdb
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


        //阻塞在scanf，通知前端输入数据
        writer.write("b scanf\n");
        writer.flush();
        gdbReader.read(data);
        //阻塞在getchar，通知前端输入数据
        writer.write("b getchar\n");
        writer.flush();
        gdbReader.read(data);
        //阻塞在av_scan，通知前端输入数据
        writer.write("b av_scan\n");
        writer.flush();
        gdbReader.read(data);
        //阻塞在av-getchar，通知前端输入数据
        writer.write("b av_getchar\n");
        writer.flush();
        gdbReader.read(data);
        if (status.contains("Debug")) {
            writer.write("b av_free\n");
            writer.flush();
            gdbReader.read(data);
        }

        writer.write("p anyview_main\n");
        writer.flush();
        // 改变断点信息
        changeBreakPoints(codeFileBreakPointInfo, "add");
        // 开始运行
        writer.write("run\n");
        writer.flush();
        //将gdb中的输出信息先清空
        gdbReader.read(data);
        writer.write("\n");
        writer.flush();
        // 读取题目代码的输出
        gdbReader.flush(data);

        if (!data.isEnd()) {
            redirect();
        }
        // 回到学生文件后，设置调试细节信息
        setDebugDetailsLab();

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
        this.cmd = cmd;
        data.setStatus(status);
        data.setLineNum(lineNum);
        String lastLineNum = lineNum;
        String lastPath = path;

        writer.write(cmd);
        writer.flush();
        gdbReader.flush(data);


        if (!data.isEnd()) {
            redirect();
        }

        //如果下一步中调用了库函数，并且有赋值等其他操作，程序会在这一行停留两次，这里我们再次执行下一步
        // 若断点设在循环条件处，下一次循环时会停两次
        // 如果需要用户输入，此时行号有可能会与之前相同，但是这里不能再次执行下一步
        setLineNum();
        if (lastLineNum.equals(lineNum)
                && lastPath.equals(path)
                && !data.isNeedInput()
                && !cmd.contains("continue")
                && !data.isEnd()) {
            writer.write(cmd);
            writer.flush();
            gdbReader.flush(data);
        }
        setDebugDetailsLab();
        return data;
    }

    /**
     * 跳出当前函数 若在其他函数执行finish，若在主函数执行continue 因为主函数不能执行finish
     *
     * @return Data
     * @throws IOException
     */
    public Data skipOut() throws IOException {
        //当前在哪个函数
        String function;
        List<String> bts = getBackTrace(false);
        if (bts.size() > 0) {
            int start = 0, end = 0;
            String funcStr = bts.get(0);
            if ((start = funcStr.indexOf(" at ")) != -1) {
                start += 4;
            } else if ((start = funcStr.indexOf(" from ")) != -1) {
                start += 6;
            }
            end = funcStr.indexOf("(");
            //函数名
            function = end == -1 ? funcStr : funcStr.substring(0, end).trim();

        } else {
            function = "main";
        }
        gdbReader.setInterrupted(false);
        data.clear();
        data.setStatus(status);
        if ("main".equals(function)) {
            writer.write("continue\n");
            writer.flush();
            gdbReader.flush(data);
        } else {
            writer.write("finish\n");
            writer.flush();
            gdbReader.flush(data);
            //            若当前函数有返回值，执行finish会停留在调用处，所以需要再执行next
            boolean equals = "void".equals(getFuncType(function));
            if (!equals) {
                writer.write("next\n");
                writer.flush();
                gdbReader.flush(data);
            }
        }
        if (!data.isEnd()) {
            redirect();
        }
        setDebugDetailsLab();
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
        data.clear();
        data.setStatus(status);
        writer.write("run\n");
        writer.flush();
        writer.write("y\n");
        writer.flush();
        gdbReader.flush(data);

        if (!data.isEnd()) {
            redirect();
        }
        setDebugDetailsLab();

        return data;
    }

    /**
     * 当程序停在scanf、getchar等函数时，阻塞程序，让用户进行输入
     * 当程序跳出属于学生的文件（例如进入库函数），直接退出，返回到学生的文件
     *
     * @throws IOException
     */
    private void redirect() throws IOException {

        String function, fileName;
        //获取当前gdb中调用栈的信息，用于判断gdb停留在哪个函数。
        List<String> bts = getBackTrace(false);
        //提取出gdb停留在哪个函数
        if (bts.size() > 0) {
            int start, end;
            String funcStr = bts.get(0);

            if ((start = funcStr.indexOf(" at ")) != -1) {
                start += 4;
            } else if ((start = funcStr.indexOf(" from ")) != -1) {
                start += 6;
            }
            end = funcStr.lastIndexOf(":");
            if (start >= 0) {
                //获取文件名
                fileName = end > 0 ? funcStr.substring(start, end).trim() : funcStr.substring(start).trim();
                if ((start = fileName.lastIndexOf("/")) != -1) {
                    fileName = fileName.substring(start + 1);
                }
            } else {
                fileName = "unknownFile";
                throw new NullBackTraceInfoException("获取文件名错误\n获取的栈信息为：" + bts);
            }

            end = funcStr.indexOf("(");
            //获取函数名
            function = end == -1 ? funcStr : funcStr.substring(0, end).trim();

        } else {
            throw new NullBackTraceInfoException("获取不到栈信息");
        }

        //gdb停留在scanf、getchar等函数处，判断用户是否需要输入
        // 如果需要输入，gdb阻塞在scanf函数，后端返回给前端让用户输入
        if (function.contains("scanf") || function.contains("getchar")
                || function.contains("av_scan") || function.contains("av_getchar")) {
            //finish就是执行完scanf等函数，然后判断是否需要用户输入
            writer.write("finish\n");
            writer.flush();
            //如果需要输入，在这里给data的needInput字段设置为true，并且直接返回前端，让用户输入
            gdbReader.judgeInput(data);
            //若需要输入直接return回去
            //若用户不需要输入，此时c语言是不会报错的，所以我们也不会直接退出调试或者运行，而是continue或者step继续往下走。
            if (!data.isNeedInput()) {
                if (cmd.equals("continue\n") || status.contains("Run")) {
                    writer.write("continue\n");
                } else {
                    writer.write("step\n");
                }
                writer.flush();
                gdbReader.flush(data);
                //回到学生的文件中
                if (!data.isEnd()) {
                    redirect();
                }
            }
            return;
        }

        //停在不属于学生的文件中
        if (!currentUserFileNameList.contains(fileName)) {
            writer.write("finish\n");
            writer.flush();
            gdbReader.flush(data);
            //再次确认是否回到学生函数
            if (!data.isEnd()) {
                redirect();
            }
        }
    }

    /**
     * 退出gdb
     *
     * @throws IOException
     */
    public void quit() throws IOException {
        if (reader != null) {
            reader.close();
        }
        if (writer != null) {
            writer.close();
        }
        if (p != null && p.isAlive()) {
            p.destroy();
        }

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
        data.setStatus("quitDebug");
        return data;
    }

    public Data exeInput(String inputStr) throws IOException {
        data.clear();
        gdbReader.setInterrupted(false);
        if (!inputStr.endsWith("\n")) {
            inputStr += "\n";
        }
        writer.write(inputStr);
        writer.flush();
        gdbReader.judgeInput(data);
        if (!data.isNeedInput()) {
            if (cmd.equals("continue\n") || status.contains("Run")) {
                writer.write("continue\n");
                writer.flush();
                gdbReader.flush(data);
            }
            if (!data.isEnd()) {
                redirect();
            }
        }
        setDebugDetailsLab();
        return data;
    }

    public void changeBreakPoints(Map<String, List<String>> codeFileBreakPointInfo, String action) throws IOException {
        if (Objects.isNull(codeFileBreakPointInfo) || codeFileBreakPointInfo.isEmpty()) {
            return;
        }
        for (Map.Entry<String, List<String>> entry : codeFileBreakPointInfo.entrySet()) {
            String filePath = entry.getKey();
            List<String> breakPoints = entry.getValue();
            if (breakPoints.isEmpty()) {
                continue;
            }
            //b 是 break缩写
            String cmd = "add".equals(action) ? "b " : "clear ";
            for (String b : breakPoints) {
                writer.write(cmd + filePath + ":" + b + "\n");
                writer.flush();
                gdbReader.read(data);
            }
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
                    if (!"".equals(del[i].trim())) {
                        watchPoints.remove(del[i]);
                    }
                }
            }

            if (addWP != null) {
                String[] add = addWP.split(",");
                for (i = 0; i < add.length; i++) {
                    if (!"".equals(add[i].trim())) {
                        watchPoints.put(add[i], "");
                    }
                }
            }

            setWPValue();
            return watchPoints;
        }
    }

    private void initWatchPoints(List<String> watchPoints) {
        this.watchPoints = new LinkedHashMap<>();
        synchronized (watchPoints) {
            for (String wp : watchPoints) {
                if (!"".equals(wp.trim()) && !this.watchPoints.containsKey(wp)) {
                    this.watchPoints.put(wp, "");
                }
            }
        }
    }


    /**
     * 设置观察点的值
     *
     * @throws IOException
     */
    private void setWPValue() throws IOException {
        synchronized (watchPoints) {
            AnalLocal analLocal = new AnalLocal(p, data);
            analLocal.setFreedAddresses(freedAddresses);
            //System.out.println("set wp: "+watchPoints);
            List<String> names = new ArrayList<>();
            List<Variate> variates = null;
            for (String key : watchPoints.keySet()) {
                writer.write("p " + key + "\n");
                writer.flush();
                String value = gdbReader.read(data);

                if (value.contains("No symbol")
                        || value.contains("There is no member named ")
                        || value.contains("Cannot access memory")
                        || value.contains("cannot subscript")) {
                    watchPoints.put(key, "未找到");
                } else {
                    names.add(key);
                }
            }

            if (names.size() > 0) {
                variates = analLocal.divideType(names);
                for (Variate var : variates) {
                    watchPoints.put(var.getName(), var);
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
                } else {
                    start++;
                }
            }
        }

        List<String> backTrace = Arrays.asList(bts);

        return backTrace;
    }

    /**
     * 设置调试信息 文件路径 行数
     *
     * @throws IOException
     */
    private void setDebugCurrentIndexInfo() throws IOException {
        if (!data.isEnd() && !data.isNeedInput()) {
            List<String> bts = getBackTrace(false);
            if (bts.size() > 0) {
                String line = bts.get(0);
                int lineIndex = line.lastIndexOf(":");
                if (lineIndex != -1) {
                    lineNum = line.substring(lineIndex + 1).trim();
                }
                int pathIndex = line.lastIndexOf(" ");
                if (pathIndex != -1 && lineIndex != -1) {
                    path = line.substring(pathIndex + 1, lineIndex).trim();
                }
            }

            data.setLineNum(lineNum);
            data.setPath(path);
        }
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
                if (index != -1) {
                    lineNum = line.substring(index + 1).trim();
                }
            }
        }

        data.setLineNum(lineNum);
    }

    /**
     * 处理获取的运行结果，删去不必要的信息
     */
    private void dealOutput() {
        String outputText = data.getOutput();
        List<String> regex = new ArrayList<>();
        int i, start, end;

        if ((start = outputText.indexOf("[Inferior")) != -1) {
            regex.add(outputText.substring(start));
        }

        if ((start = outputText.indexOf("[New Thread")) != -1) {
            end = outputText.lastIndexOf("[New Thread");
            end = outputText.indexOf("\n", end);
            regex.add(outputText.substring(start, end + 1));
        }


        if ((start = outputText.indexOf("[Thread")) != -1) {
            end = outputText.indexOf("\n", start);
            regex.add(outputText.substring(start, end + 1));
        }

        if ((start = outputText.indexOf("Missing")) != -1) {
            end = outputText.indexOf("\n", start);
            regex.add(outputText.substring(start, end + 1));
            while ((start = outputText.indexOf("Missing", end)) != -1) {
                end = outputText.indexOf("\n", start);
                regex.add(outputText.substring(start, end + 1));
            }
        }

        if ((start = outputText.indexOf("Starting program:")) != -1) {
            end = outputText.indexOf("\n", start);
            regex.add(outputText.substring(start, end + 1));
        }

        //用户打多个断点时，会输出信息中会出现多个 "Breakpoint...."
        if ((start = outputText.indexOf("Breakpoint")) != -1) {
            end = outputText.indexOf("\n", outputText.indexOf("\n", start) + 2);
            regex.add(outputText.substring(start, end + 1));
            while ((start = outputText.indexOf("Breakpoint", end)) != -1) {
                end = outputText.indexOf("\n", outputText.indexOf("\n", start) + 2);
                regex.add(outputText.substring(start, end + 1));
            }
        }

        regex.add("Continuing.\n");

        for (i = 0; i < regex.size(); i++) {
            outputText = outputText.replace(regex.get(i), "");
        }
        data.replaceOutput(outputText);
    }

    /**
     * 设置data行号、局部变量、堆栈和观察点等信息
     *
     * @throws IOException
     */
    private void setDebugDetailsLab() throws IOException {
        //只用在Debug或者RepeatDebug，不需要输入，前面没有出错，没有结束才会有调试信息
        if (!data.isNeedInput() && "".equals(data.getException()) && !data.isEnd() && p.isAlive() &&
                ("Debug".equals(status))) {
            //存储变量的对象，里面还包括了p的输入输出流，因为getLocal方法是在AnaLocal类中独自解析变量，所以需要输入输出流来与gdb进行信息互传
            AnalLocal analLocal = new AnalLocal(p, data);
            //这一部分和可视化相关
            analLocal.setFreedAddresses(freedAddresses);
            //System.out.println("freed addr");
            //System.out.println(freedAddresses);
            //解析局部遍历
            analLocal.getLocalNew(visualData);
            List<String> bts = getBackTrace(true);
            if (bts.get(bts.size() - 1).contains("execute")) {
                bts = bts.subList(0, bts.size() - 1);
            }
            data.setBackTrace(bts);
            setWPValue();
        }
        //设置行号，更新一下GDB运行到哪一行
        setDebugCurrentIndexInfo();
        //处理获取的运行结果，删去不必要的信息
        dealOutput();
        data.setP(p);
        outputText.append(data.getOutput());
        if (data.isEnd()) {
            quit();
        }
    }

    public List<String> getFreedAddresses() {
        return freedAddresses;
    }

    public Process getP() {
        return this.p;
    }

    public Data getData() {
        return this.data;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public void setCurrentUserFileNameList(List<String> currentUserFileNameList) {
        this.currentUserFileNameList = currentUserFileNameList;
    }

    public BufferedWriter getWriter() {
        return writer;
    }

    public BufferedReader getReader() {
        return reader;
    }
}
