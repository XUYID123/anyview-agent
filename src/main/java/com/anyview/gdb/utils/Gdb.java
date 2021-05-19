package com.anyview.gdb.utils;

import com.anyview.gdb.dto.dataProcessing.AnalLocal;
import com.anyview.gdb.dto.dataProcessing.Data;
import com.anyview.entity.VisualRelationship;
import com.anyview.entity.VisualType;

import java.io.*;
import java.util.*;


public class Gdb {
    private final String ID;

    public Process p;

    public GdbReader gdbReader;

    private BufferedWriter writer;

    private BufferedReader reader;

    //private StringBuilder s;

    private long randomSeed;

    private List<String> breakPoints;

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

    private List<VisualType> visualTypes;
    private List<VisualRelationship> visualRelationships;
    private List<String> freedAddresses;


    private boolean anyview_main = false;

    public Gdb(String id) {
        this.ID = id;
    }

    public List<String> getFreedAddresses() {
        return freedAddresses;
    }

    private void configGdb(String dir) throws IOException {
        BufferedWriter bw = new BufferedWriter(new FileWriter(dir + "init.gdb"));
        String fileStr = "set print elements 0\n" +
                "set print null-stop on\n" +
                "set print repeats 0\n" +
                "set print union on\n" +
                "set width 0\n";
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
    public Data start(String bp, String dir, String status, List<VisualType> visualTypes,
                      List<VisualRelationship> visualRelationships, List<String> watchPoints) throws IOException {
        //初始化成员变量
        this.visualTypes = visualTypes;
        this.visualRelationships = visualRelationships;
        freedAddresses = new ArrayList<>();
        breakPoints = new ArrayList<>();
        String[] bps = bp.split(",");
        for (String b : bps) {
            b = b.trim();
            if (!b.equals("")) breakPoints.add(b);
        }

        this.status = status;
        cmd = "start\n";
        funcName = "";
        lineNum = "";

        data = new Data();
        data.setStatus(status);
        //s = new StringBuilder();
        init_watchPoints(watchPoints);
        //System.out.println("watchpoints: "+watchPoints);
        outputText = new StringBuilder();
        right_num = error_num = order = 0;

        if (!status.contains("Repeat")) {
            randomSeed = System.currentTimeMillis();
            errorOrderMap = new HashMap<>();
            errorOrderList = new ArrayList<>();
            errorOrder = -1;
        }
        data.setRandomSeed(randomSeed);

        configGdb(dir);
        //启动gdb
        ProcessBuilder processBuilder = new ProcessBuilder("gdb", "-x", "init.gdb", dir + "Dx");
        processBuilder.directory(new File(dir));
        p = processBuilder.start();
        writer = new BufferedWriter(new OutputStreamWriter(p.getOutputStream()));
        reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
        gdbReader = new GdbReader(reader, writer);
        gdbReader.read(data);


        //设置断点
        writer.write("tb random(int)\n");
        writer.flush();
        gdbReader.read(data);
        writer.write("b check_exec_printf\n");
        writer.flush();
        gdbReader.read(data);
        writer.write("b scanf\n");
        writer.flush();
        gdbReader.read(data);
        writer.write("b getchar\n");
        writer.flush();
        gdbReader.read(data);
        writer.write("b av_scan\n");
        writer.flush();
        gdbReader.read(data);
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

        anyview_main = !gdbReader.read(data).trim().equals("");
        /*writer.write("tb " + start_bp + "\n");
        writer.flush();
        gdbReader.read(data);*/

        /*int flag = status.contains("Repeat") ? 1 : 0;
        writer.write("call init_random(" + flag + ", $gdb_rand_arr)\n");
        writer.flush();
        gdbReader.read(data);*/


        //用户断点
        if (!status.contains("Repeat") || (status.contains("Repeat") && order == errorOrder - 1)) changeBp("add");

        //开始运行
        writer.write("run\n");
        writer.flush();
        gdbReader.flush(data);

        if (!data.isEnd()) redirect();

        //设置调试细节信息
        setDebugDetails();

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

        writer.write(cmd);
        writer.flush();
        gdbReader.flush(data);

        // 若断点设在循环条件处，下一次循环时会停两次
        setLineNum();
        String newLineNum = data.getLineNum();
        if (newLineNum.equals(lastLineNum) && !cmd.equals("continue\n")) {
            writer.write(cmd);
            writer.flush();
            gdbReader.flush(data);
        }

        data.setLineNum(lastLineNum);

        if (!data.isEnd()) redirect();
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

        Thread killer = new Killer(ID);
        killer.setDaemon(true);
        killer.start();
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
                       List<VisualType> visualTypes, List<VisualRelationship> visualRelationships, List<String> watchPoints) throws IOException {

        this.randomSeed = randomSeed;
        this.errorOrderMap = new HashMap<>(errorOrderMap);

        this.errorOrderList = new ArrayList<>();
        for (String key : errorOrderMap.keySet()) {
            errorOrderList.add(Integer.parseInt(key));
        }

        this.errorOrder = -1;
        getNextErrorOrder();

        data = start(bp, dir, status, visualTypes, visualRelationships, watchPoints);

        return data;
    }


    public Data exeInput(String inputStr) throws IOException {
        data.clear();
        gdbReader.setInterrupted(false);
        if (!inputStr.endsWith("\n")) inputStr += "\n";
        writer.write(inputStr);
        writer.flush();
        gdbReader.judgeInput(data);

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
        int i;
        if (delWP != null) {
            String[] del = delWP.split(",");
            for (i = 0; i < del.length; i++) {
                if (!del[i].trim().equals("")) watchPoints.remove(del[i]);
            }
        }

        if (addWP != null) {
            String[] add = addWP.split(",");
            for (i = 0; i < add.length; i++) {
                if (!add[i].trim().equals("")) watchPoints.put(add[i], "");
            }
        }

        setWPValue();
        return watchPoints;
    }

    private void init_watchPoints(List<String> watchPoints) {
        this.watchPoints = new LinkedHashMap<>();
        for (String wp : watchPoints) {
            if (!wp.trim().equals("") && !this.watchPoints.containsKey(wp))
                this.watchPoints.put(wp, "");
        }
    }


    /**
     * 设置观察点的值
     *
     * @throws IOException
     */
    private void setWPValue() throws IOException {
        AnalLocal analLocal = new AnalLocal(p, data);
        analLocal.setFreedAddresses(freedAddresses);
        //System.out.println("set wp: "+watchPoints);
        for (String key : watchPoints.keySet()) {
            writer.write("p " + key + "\n");
            writer.flush();
            String value = gdbReader.read(data);

            if (value.equals("")) watchPoints.put(key, "未找到");
            else {
                watchPoints.put(key, analLocal.getVariate(key));
            }
        }

        data.setWatchPoint(watchPoints);
    }


    /**
     * 设置函数调用栈信息
     */
    private List<String> getBackTrace(boolean trim) throws IOException {
        writer.write("bt\n");
        writer.flush();
        String[] bts = gdbReader.read(data).replaceFirst("#", "").split("#");

        for (int i = 0; i < bts.length; i++) {
            int start = bts[i].indexOf(" in "), end;
            start = start == -1 ? bts[i].indexOf(" ") + 1 : start + 4;
            if (trim) {
                end = bts[i].indexOf(" at ", start);
                if (end != -1)
                    bts[i] = bts[i].substring(start, end);
                bts[i] = bts[i].replace("\n", "").replace("\t", "").trim();
            } else bts[i] = bts[i].substring(start).replace("\n", "")
                    .replace("\t", "").trim();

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
     * 设置行号
     */
    /*private void setLineNum() {
        String[] str = s.toString().split("\n");
        int i, j, len = str.length;

        for (i = 0; i < len; i++) {
            String[] temp = str[i].split("\t");
            int length = temp.length;

            for (j = 0; j < length; j++) {
                if (temp[j].trim().equals("")) length--;
            }

            if (length == 2 && temp[0].matches("^[0-9]+$")) {
                lineNum = temp[0];
                //lineNum = str[i];
            }
        }
        s = new StringBuilder();
        data.setLineNum(lineNum);
    }*/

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
        List<String> bts = getBackTrace(false);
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
        System.out.println("redirect " + function + " " + fileName);

        //获取学生入口函数名
        if (funcName.equals("") && status.contains("Debug") && fileName.equals(stuFileName)) {
            funcName = function;
        }

        //random
        if (function.equals("random") && fileName.equals("Tools.cpp")) {
            System.out.println("call srand " + randomSeed + " " + status);
            writer.write("call (void)srand(" + randomSeed + ")\n");
            writer.flush();
            gdbReader.read(data);
            writer.write("continue\n");
            writer.flush();
            gdbReader.flush(data);
            if (!data.isEnd()) redirect();
            return;
        }

        //av_free
        if (function.equals("av_free") && fileName.equals("Tools.cpp")) {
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

            if (cmd.equals("start\n") || cmd.equals("continue\n")) {
                writer.write("continue\n");
                writer.flush();
                gdbReader.flush(data);
            }
            if (!data.isEnd()) redirect();
            return;
        }

        //scanf | getchar
        if (function.contains("scanf") || function.contains("getchar")
                || function.contains("av_scan") || function.contains("av_getchar")) {
            if (!status.contains("Repeat") || (status.contains("Repeat") && order == errorOrder - 1)) {
                writer.write("finish\n");
                writer.flush();
                gdbReader.judgeInput(data);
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
                writer.write("return\n");
                writer.flush();
                gdbReader.read(data);
                writer.write("continue\n");
                writer.flush();
                gdbReader.flush(data);
                if (!data.isEnd()) redirect();
            }
            return;
        }

        //停在非学生文件
        if (!fileName.equals(stuFileName) && !data.isEnd()) {
            String mainFileName = "Dx.cpp";

            //停在主文件 && !function.contains("visit")
            if (fileName.equals(mainFileName)) {
                assert !funcName.equals("");
                if (status.equals("Debug")) {
                    writer.write("tb " + funcName + "\n");
                    writer.flush();
                    gdbReader.read(data);
                }

                writer.write("continue\n");
                writer.flush();
                gdbReader.flush(data);
                if (data.isEnd()) return;
            }
            //停在非主文件
            else {
                writer.write("finish\n");
                writer.flush();
                gdbReader.flush(data);

                if (!function.contains("check_exec_printf")) {
                    if (!data.getLineNum().isEmpty() && cmd.equals("step\n")) {
                        String lastLineNum = data.getLineNum();
                        setLineNum();
                        String newLineNum = data.getLineNum();
                        //System.out.println("======= line num =======");
                        //System.out.println(lastLineNum + " " + newLineNum + " " + newLineNum.equals(lastLineNum));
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
                    if (status.contains("Repeat") && order == errorOrder) {//已运行完最后一个错误数据组
                        quit();
                        return;
                    }
                    if (status.equals("Debug") || status.equals("Run")) {
                        if (status.equals("Debug") && !cmd.equals("continue\n")) {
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
                                        changeBp("add");

                                        if (cmd.equals("step\n") || cmd.equals("next\n")) {
                                            writer.write("tb " + funcName + "\n");
                                            writer.flush();
                                            gdbReader.read(data);
                                        }
                                    }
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
     * 判断运行结果
     *
     * @throws IOException
     */
    private void judgeResult() throws IOException {
        order += 1;
        boolean flag = data.getOutput().replace(outputText, "").contains("=RIGHT=");
        //保存输出结果
        if (!status.contains("Repeat")) outputText.append(data.getOutput().replace(outputText, ""));
        else if (order < errorOrder) data.clearUnusefulOutput();
        else outputText.append(data.getOutput().replace(outputText, "").trim()).append("\n");
        System.out.println("judge result " + flag + " " + order);
        if (!flag) {
            error_num += 1;
            if (!status.contains("Repeat") || (status.contains("Repeat") && order == errorOrder)) {
                if (!errorOrderList.contains(order)) {
                    errorOrderMap.put(String.valueOf(order), getErrorResult());
                } else if (errorOrderMap.get(String.valueOf(order)).charAt(1) == '0')
                    errorOrderMap.replace(String.valueOf(order), "2" + getErrorResult().substring(1));
            }

        } else {
            right_num += 1;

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
                if (errorOrderMap.get(String.valueOf(i)).charAt(0) == '0') error++;
                else right++;

                if (i == order) break;
            }

            data.setRight_num(right);
            data.setError_num(error);
        }

        //获取下一个错误数据组次
        if (order == errorOrder) {
            getNextErrorOrder();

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
        if (!data.isNeedInput() && data.getException().equals("") && !data.isEnd() && p.isAlive() &&
                (status.equals("Debug") || (status.equals("RepeatDebug") && order == errorOrder - 1))) {

            AnalLocal analLocal = new AnalLocal(p, data);
            analLocal.setFreedAddresses(freedAddresses);
            System.out.println("freed addr");
            System.out.println(freedAddresses);
            analLocal.getLocal(visualTypes, visualRelationships);

            List<String> bts = getBackTrace(true);
            if (bts.get(bts.size() - 1).contains("execute")) bts = bts.subList(0, bts.size() - 1);
            data.setBackTrace(bts);
            setWPValue();
        }
        setLineNum();
        dealOutput();
        data.setP(p);
        if (data.isEnd()) data.setOrder(order);
        else data.setOrder(order + 1);

        if (!data.getException().equals("")) {
            outputText.append(data.getOutput()).append("<br>--------ERROR--------");
            errorOrderMap.put(String.valueOf(order + 1), getErrorResult() + "<br>" + data.getException());
        }
        /* 只剩下最后一组错误数据时，将其状态更新为未被禁用 */
        int count = 0;
        String orderRecord = "";
        for (String o : errorOrderMap.keySet()) {
            if (errorOrderMap.get(o).charAt(0) != '1') {
                count++;
                orderRecord = o;
            }
        }

        if (count == 1) {
            StringBuilder errorResult = new StringBuilder(errorOrderMap.get(orderRecord));
            errorResult.setCharAt(1, '0');
            errorOrderMap.replace(orderRecord, errorResult.toString());
        }
        data.setErrorOrder(new HashMap<>(errorOrderMap));

        if (status.contains("Repeat") && order == errorOrder - 1 && !data.getOutput().trim().equals("")
                && !outputText.toString().contains(data.getOutput().trim())) {
            outputText.append(data.getOutput());
        }

        if (!status.contains("Repeat") && !outputText.toString().contains(data.getOutput().trim())) {
            outputText.append(data.getOutput());
        }

        if (data.isEnd()) quit();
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

}
