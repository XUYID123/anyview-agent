package com.anyview.gdb.utils.debugger.core.dto.dataProcessing;

import java.util.*;


/**
 * gdb中运行和调试的结果
 */
public class Data {

    private Process p = null;

    private String lineNum = "";//行号

    /**
     * 文件路径
     */
    private String path = "";

    private List<Variable> variables = new ArrayList<>();//局部变量

    private StringBuilder output = new StringBuilder();//标准输出，只获取代码的输出，不获取gdb的输出

    private String exception = "";//调试异常信息

    private int right_num = 0;//运行正确次数

    private int error_num = 0;//运行错误次数

    private List<String> backTrace = new ArrayList<>();//调用栈信息

    private Map<String, Object> watchPoint = new HashMap<>();//观察点信息

    private Map<String, String> errorOrder = new HashMap<>();

    private long randomSeed = 0;

    /**
     * oj测试数据组别
     */
    private int order;

    /**
     * 运行是否结束标志位
     */
    private boolean end = false;

    /**
     * 是否需要输入
     */
    private boolean needInput = false;

    private String status = "";

    public void setPdb(boolean pdb) {
        isPdb = pdb;
    }

    private boolean isPdb;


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

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public void setVariables(List<Variable> variables) {
        this.variables = variables;
    }

    public List<Variable> getVariables() {
        return variables;
    }

    public void setOutput(String output) {
        if(isPdb){
            this.output=new StringBuilder(output);
        }
        else {
            this.output.append(output);
        }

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

    /**
     * 返回调试异常信息
     * @return 调试异常信息
     */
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

    /**
     * 标识题目是否终止
     * @param end
     */
    public void setEnd(boolean end) {
        this.end = end;
    }

    /**
     * 题目是否（被标识）终止
     * @return 题目终止标识符(boolean)
     */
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

    //本质就是找到倒数第二个right或者error的下标，那么把它后面的全部不要就可以了。
    public void clearUnusefulOutput() {

        //复制一份清除前的数据
        String outputText = this.output.toString();
        List<Integer> indexes = new ArrayList<>();

        while (outputText.contains("=RIGHT=") || outputText.contains("-ERROR-")) {
            int i = outputText.indexOf("=RIGHT=");
            int j = outputText.indexOf("-ERROR-");
            //说明本组数据的结果是正确的
            if (i != -1) {
                //把出现right的下标添加进indexs中
                indexes.add(i);
                //说明这个right我已经处理过了,再次循环就不会找到这个right了
                outputText = outputText.replaceFirst("=RIGHT=", "=THGIR=");
            }
            //说明本组数据的结果是错误的
            if (j != -1) {
                //把出现error的下标添加进indexs中
                indexes.add(j);
                //说明这个error我已经处理过了
                outputText = outputText.replaceFirst("-ERROR-", "-RORRE-");
            }
        }

        Collections.sort(indexes);
        int size = indexes.size();
        //如果size==1说明这是第一组无关数据，可以全部清空它的输出
        if (size == 1) {
            this.output = new StringBuilder();
        } else if (size > 1) {
            //indexes.get(size - 2)是为了得到倒数第二个error或者right的下标，倒数第二个error或者right后面的信息都是没用的，我只要前面的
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

    /**
     * 额外的信息
     */
    private static class AdditionInfo{
        // 信息级别
        String level;
        // 信息数据
        String info;

        protected AdditionInfo(String level, String info) {
            this.level = level;
            this.info = info;
        }

    }

    private static final String INFO = "info";

    private static final String WARMING = "warming";

    private static final String ERROR = "error";

    /**
     * 生成额外的info信息
     * @param info 信息数据
     * @return AdditionInfo
     */
    public static AdditionInfo createAdditionInfo(String info){
        return new AdditionInfo(INFO, info);
    }

    /**
     * 生成额外的Warmingo信息
     * @param info 信息数据
     * @return AdditionWarming
     */
    public static AdditionInfo createAdditionWarming(String info){
        return new AdditionInfo(WARMING, info);
    }

    /**
     * 生成额外的Error信息
     * @param info 信息数据
     * @return AdditionError
     */
    public static AdditionInfo createAdditionError(String info){
        return new AdditionInfo(ERROR, info);
    }


    @Override
    public String toString() {
        return "Data{" +
                "p=" + p +
                ", lineNum='" + lineNum + '\'' +
                ", path='" + path + '\'' +
                ", variables=" + variables +
                ", output=" + output +
                ", exception='" + exception + '\'' +
                ", right_num=" + right_num +
                ", error_num=" + error_num +
                ", backTrace=" + backTrace +
                ", watchPoint=" + watchPoint +
                ", errorOrder=" + errorOrder +
                ", randomSeed=" + randomSeed +
                ", order=" + order +
                ", end=" + end +
                ", needInput=" + needInput +
                ", status='" + status + '\'' +
                ", isPdb=" + isPdb +
                '}';
    }
}
