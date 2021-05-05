package com.anyview.gdb.dto.dataProcessing;

import java.util.*;


/**
 * gdb中运行和调试的结果
 */
public class Data {

    private Process p = null;

    private String lineNum = "";//行号

    private List<Variable> variables = new ArrayList<>();//局部变量

    private StringBuilder output = new StringBuilder();//标准输出

    private String exception = "";//调试异常信息

    private int right_num = 0;//运行正确次数

    private int error_num = 0;//运行错误次数

    private List<String> backTrace = new ArrayList<>();//调用栈信息

    private Map<String, Object> watchPoint = new HashMap<>();//观察点信息

    private Map<String, String> errorOrder = new HashMap<>();

    private long randomSeed = 0;

    private int order;

    private boolean end = false;

    private boolean needInput = false;

    private String status = "";


    public void setP(Process p) {
        this.p = p;
    }

    public Process getP() {
        return p;
    }

    public void setLineNum(String lineNum) {
        this.lineNum = lineNum;
    }

    public String getLineNum() {
        return lineNum;
    }

    public void setVariables(List<Variable> variables) {
        this.variables = variables;
    }

    public List<Variable> getVariables() {
        return variables;
    }

    public void setOutput(String output) {
        this.output.append(output);
    }

    public void replaceOutput(String output) {
        this.output = new StringBuilder(output);
    }

    public String getOutput() {
        return output.toString();
    }

    public void setException(String error) {
        this.exception = error;
    }


    public String getException() {
        return exception;
    }

    public void setRight_num(int right_num) {
        this.right_num = right_num;
    }

    public int getRight_num() {
        return right_num;
    }

    public void setError_num(int error_num) {
        this.error_num = error_num;
    }

    public int getError_num() {
        return error_num;
    }

    public void setBackTrace(List<String> backTrace) {
        this.backTrace = backTrace;
    }

    public List<String> getBackTrace() {
        return backTrace;
    }

    public void setWatchPoint(Map<String, Object> watchPoint) {
        this.watchPoint = watchPoint;
    }

    public Map<String, Object> getWatchPoint() {
        return watchPoint;
    }

    public void setErrorOrder(Map<String, String> errorOrder) {
        this.errorOrder = errorOrder;
    }

    public Map<String, String> getErrorOrder() {
        return errorOrder;
    }

    public void setRandomSeed(long randomSeed) {
        this.randomSeed = randomSeed;
    }

    public long getRandomSeed() {
        return randomSeed;
    }

    public void setOrder(int order) {
        this.order = order;
    }

    public int getOrder() {
        return order;
    }

    public void setEnd(boolean end) {
        this.end = end;
    }

    public boolean isEnd() {
        return end;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }

    public static Data combineData(Data data1, Data data2) {
        if (data1 == null) return data2;

        Data data = new Data();

        data.setP(data2.getP());
        data.setException(data2.getException());

        data.setRight_num(data1.getRight_num() + data2.getRight_num());
        data.setError_num(data1.getError_num() + data2.getError_num());

        data.setErrorOrder(data2.getErrorOrder());
        data.setRandomSeed(data2.getRandomSeed());

        data.setOutput(data1.getOutput() + "\n" + data2.getOutput());

        return data;
    }

    public void clearUnusefulOutput() {
        String outputText = this.output.toString();
        List<Integer> indexes = new ArrayList<>();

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
            this.output = new StringBuilder();
        } else if (size > 1) {
            this.output = new StringBuilder(this.output.substring(0, indexes.get(size - 2) + 14) + "\n");
        }

    }

    public void setNeedInput(boolean needInput) {
        this.needInput = needInput;
    }

    public boolean isNeedInput() {
        return needInput;
    }

    public void clear() {
        this.output = new StringBuilder();
        this.exception = "";
        this.needInput = false;
        this.lineNum = "";
    }

    public boolean isEmpty() {
        return this.output.toString().equals("") && this.getException().equals("")
                && this.backTrace.isEmpty() && !this.isEnd();
    }
}
