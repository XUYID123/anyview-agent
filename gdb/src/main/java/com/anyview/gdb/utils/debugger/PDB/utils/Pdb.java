package com.anyview.gdb.utils.debugger.PDB.utils;


import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;

import java.io.*;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Pdb {

    private final String ID;

    public Process p;

    PdbReader pdbReader;


    public void setRandomSeed(long randomSeed) {
        this.randomSeed = randomSeed;
    }

    public void setErrorOrderMap(Map<String, String> errorOrderMap) {
        this.errorOrderMap = errorOrderMap;
    }

    long randomSeed;

    private BufferedWriter writer;

    private BufferedReader reader;

    Boolean isReturn=false;

    private int order=0;

    private int errorOrder=-1;

    private Map<String, String> errorOrderMap=new HashMap<>();;

    private  String[] outPrintList=new String[5];

    private Map<String, Object> watchPoints;

    private ArrayList<String[]> av_outPrintList;

    private String status="";

    private String cmd="";

    Integer HiddenAreaLineNumber=0;

    private String stuFunction="";

    private Data data;

    private List<String> breakPoints;

    private List<Integer> errorOrderList;



    String dir = "/var/python2/";

    public long getRandomSeed() {
        return randomSeed;
    }

    public Pdb(String id) {
        this.ID = id;
    }

    public Map<String, String> getErrorOrderMap() {
        return errorOrderMap;
    }

    public String getDir() {
        return dir;
    }

    public void setDir(String dir) {
        this.dir = dir;
    }

    //运行python
   public Data start(String status) throws IOException {
        try {
            if (status == "RepeatStart")
                Repeatstart(status);
            else {
                this.status = status;
                data = new Data();
                data.setPdb(true);
                order = 0;
                av_outPrintList = new ArrayList<>();
                randomSeed = System.currentTimeMillis();
                System.out.println("用户" + this.ID + "的当前随机值是" + randomSeed);
                ProcessBuilder processBuilder = new ProcessBuilder("python3", "-m", "pdb", dir + "Dx.py");
                processBuilder.directory(new File(dir));
                processBuilder.redirectErrorStream(true);
                p = processBuilder.start();
                data.setP(p);
                //输出流，往PDB里面写命令，字符流
                writer = new BufferedWriter(new OutputStreamWriter(p.getOutputStream()));
                //输入流，读取PDB的输出，字符流
                reader = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
                pdbReader = new PdbReader(reader, writer);
                pdbReader.read(data);

                //执行import Tools
                writer.write("n\n");
                writer.flush();
                pdbReader.read(data);

                //执行import random
                writer.write("n\n");
                writer.flush();
                pdbReader.read(data);

                writer.write("Tools.random.seed(" + randomSeed + ")" + "\n");
                writer.flush();
                pdbReader.read(data);

                writer.write("b Tools.av_catchPrint\n");
                writer.flush();
                pdbReader.read(data);

                writer.write("b Tools.input\n");
                writer.flush();
                pdbReader.read(data);


                writer.write("b Tools.py:104\n");
                writer.flush();
                pdbReader.read(data);

//           writer.write("b Tools.AV_Input.readline\n");
//           writer.flush();
//           pdbReader.read(data);

                writer.write("continue\n");
                writer.flush();
                pdbReader.read(data);

                redirect();

                if(!data.isNeedInput()){
                judgeResult(data, "run");
                data.setRandomSeed(this.randomSeed);
                //因为pdb输出错误信息的时候，会把你之前正常代码的输出也会输出，所以这里额外处理一下
                if (!data.getException().isEmpty()) {
                    data.setException(data.getException().replace(data.getOutput().trim(), ""));
                    data.setLineNum(getLineNumber());
                }
                reader.close();
                writer.close();
                p.destroy();
            }}
            return data;
        }catch (Exception e){
            e.printStackTrace();
            return data;
        }
   }

    public Data Repeatstart(String status) throws IOException {
        //假设此时的data里面的数据是从数据库里面出来的
        //这里新建一个data,从数据库里面提取errorOrderMap
        data=new Data();
        data.setPdb(true);
        try {
            order = 0;
            av_outPrintList = new ArrayList<>();
            this.status = status;
            System.out.println("用户" + this.ID + "的当前重复随机值是" + randomSeed);


            ProcessBuilder processBuilder = new ProcessBuilder("python3", "-m", "pdb", dir + "Dx.py");
//       ProcessBuilder processBuilder = new ProcessBuilder("python",dir + "Dx.py");
            processBuilder.directory(new File(dir));
            processBuilder.redirectErrorStream(true);
            p = processBuilder.start();
            data.setP(p);
            //输出流，往PDB里面写命令，字符流
            writer = new BufferedWriter(new OutputStreamWriter(p.getOutputStream()));
            //输入流，读取PDB的输出，字符流
            reader = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
            pdbReader = new PdbReader(reader, writer);
            pdbReader.read(data);

            //执行import Tools
            writer.write("n\n");
            writer.flush();
            pdbReader.read(data);

            //执行import random
            writer.write("n\n");
            writer.flush();
            pdbReader.read(data);

            writer.write("Tools.random.seed(" + randomSeed + ")" + "\n");
            writer.flush();
            pdbReader.read(data);

            writer.write("b Tools.av_catchPrint\n");
            writer.flush();
            pdbReader.read(data);

//        writer.write("b Tools.AV_Input.readline\n");
//        writer.flush();
//        pdbReader.read(data);

            writer.write("b Tools.input\n");
            writer.flush();
            pdbReader.read(data);

            writer.write("b Tools.py:104\n");
            writer.flush();
            pdbReader.read(data);

            writer.write("continue\n");
            writer.flush();
            pdbReader.read(data);


            redirect();
            if(!data.isNeedInput()){
            judgeResult(data, "RepeatStart");

            if (!data.getException().isEmpty()) {
                data.setException(data.getException().replace(data.getOutput().trim(), ""));
                data.setLineNum(getLineNumber());
            }
            reader.close();
            writer.close();
            p.destroy();
            data.setRandomSeed(this.randomSeed);
            }
            return data;
        }catch (Exception e){
            e.printStackTrace();
            return data;
        }
    }

    private void init_watchPoints(List<String> watchPoints) {
        this.watchPoints = new LinkedHashMap<>();
        for (String wp : watchPoints) {
            if (!wp.trim().equals("") && !this.watchPoints.containsKey(wp))
                this.watchPoints.put(wp, "");
        }
    }

    public Data startDebug(String status, String bp, List<String>watchPoints) throws IOException {

        data=new Data();
        data.setPdb(true);
        init_watchPoints(watchPoints);
        try {
            order = 0;
            av_outPrintList = new ArrayList<>();
            breakPoints = new ArrayList<>();
            this.status = status;
            this.HiddenAreaLineNumber = FileUtil.findHiddenLine(this.getDir() + "Stu.py");
            String[] bps = bp.split(",");
            for (String b : bps) {
                b = b.trim();
                if (!b.equals("")) breakPoints.add(String.valueOf(Integer.valueOf(b) + this.HiddenAreaLineNumber));
            }


            if (!status.contains("Repeat")) {
                randomSeed = System.currentTimeMillis();
                errorOrderMap = new HashMap<>();
                errorOrderList = new ArrayList<>();
                errorOrder = -1;
            }


            ProcessBuilder processBuilder = new ProcessBuilder("python3", "-m", "pdb", dir + "Dx.py");
//       ProcessBuilder processBuilder = new ProcessBuilder("python",dir + "Dx.py");
            processBuilder.directory(new File(dir));
            processBuilder.redirectErrorStream(true);
            p = processBuilder.start();
            data.setP(p);
            //输出流，往PDB里面写命令，字符流
            writer = new BufferedWriter(new OutputStreamWriter(p.getOutputStream()));
            //输入流，读取PDB的输出，字符流
            reader = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
            pdbReader = new PdbReader(reader, writer);
            pdbReader.read(data);
            //先导入Tools
            writer.write("n\n");
            writer.flush();
            pdbReader.read(data);
            //先导入random
            writer.write("n\n");
            writer.flush();
            pdbReader.read(data);


            writer.write("b 4\n");
            writer.flush();
            pdbReader.read(data);

            writer.write("b Tools.av_catchPrint\n");
            writer.flush();
            pdbReader.read(data);

            writer.write("b Tools.exec.check_exec_print\n");
            writer.flush();
            pdbReader.read(data);

            writer.write("Tools.random.seed(" + randomSeed + ")" + "\n");
            writer.flush();
            pdbReader.read(data);

            writer.write("b Tools.input\n");
            writer.flush();
            pdbReader.read(data);

            writer.write("b Tools.py:98\n");
            writer.flush();
            pdbReader.read(data);

            if (!status.contains("Repeat") || (status.contains("Repeat") && order == errorOrder - 1)) changeBp("add");

            //第一次先到了b 4 这个断点
            writer.write("continue\n");
            writer.flush();
            pdbReader.read(data);

            writer.write("continue\n");
            writer.flush();
            pdbReader.read(data);

            redirect();
            if(!data.isNeedInput()) {
                setDebugDetails();
                data.setRandomSeed(this.randomSeed);
                data.setOrder(this.order);
                data.setErrorOrder(this.errorOrderMap);
                data.setLineNum(getLineNumber());
                if (!data.getException().isEmpty())
                    data.setException(data.getException().replace(data.getOutput().trim(), ""));
            }else {
                data.setLineNum(getLineNumber());
            }

            return data;
        }catch (Exception e){
            e.printStackTrace();
            return data;
        }
    }

    public Data Repeat(String status, String bp, Long randomSeed, Map<String, String> errorOrderMap, List<String> watchPoints) throws IOException {
        this.randomSeed = randomSeed;
        this.errorOrderMap = new HashMap<>(errorOrderMap);

        this.errorOrderList = new ArrayList<>();
        for (String key : errorOrderMap.keySet()) {
            errorOrderList.add(Integer.parseInt(key));
        }
        this.errorOrder = -1;
        getNextErrorOrder();

        return  startDebug(status,bp,watchPoints);
    }

    private void getNextErrorOrder() {
        Collections.sort(errorOrderList);
        for (Integer i : errorOrderList) {
            if (i > errorOrder && (errorOrderMap.get(String.valueOf(i)).charAt(1) == '0')) {
                errorOrder = i;
                break;
            }
        }
    }

    public Data nextStep(String cmd) throws IOException {
        //这个cmd应该从前端传输过来，开发模型是假设是next
        try {
            this.cmd = cmd;
            System.out.println("ready to run next");
            System.out.println(cmd.equals("next\n"));
            writer.write(cmd);
            writer.flush();
            pdbReader.read(data);
            System.out.println("run one next");
            redirect();
            if(!data.isNeedInput()) {
                setDebugDetails();
                if (!data.isEnd())
                    data.setOrder(this.order);
                data.setLineNum(getLineNumber());
                if (!data.getException().isEmpty())
                    data.setException(data.getException().replace(data.getOutput().trim(), ""));
            }
            else {
                data.setLineNum(getLineNumber());
            }
            return data;
        }catch (Exception e){
            e.printStackTrace();
            return data;
        }
    }


    private void setDebugDetails() throws IOException {
            if(!data.isEnd()) {
                //存储变量的对象，里面还包括了p的输入输出流，因为getLocal方法是在AnaLocal类中独自解析变量，所以需要输入输出流来与gdb进行信息互传
                AnaLocal analLocal = new AnaLocal(p, data);
                //解析局部遍历
                analLocal.getLocal();
                data.setBackTrace(getBt());
            }
    }



    public String getCurrentOutput(Data data) throws IOException {
        String result="";
        writer.write("p Tools.AV_Output.getBuffer()\n");
        writer.flush();
        String outPut= pdbReader.read(data).trim().replace("/~/","").replace("\\n","\r\n").replace("'","");

//        for (int i=0;i<outPut.length;i++){
//            result+=outPut[i];
//        }
        return  outPut;
    }

    public String getRepeatDebugOutput(Data data) throws IOException {
        String result="";
        List<Integer>OutputIndex=new ArrayList<>();
        for(Integer index:errorOrderList){
            if(index<=this.order){
                OutputIndex.add(index);
            }
        }
        if(this.order!=0) {
            writer.write("p len(Tools.av_OutList)\n");
            writer.flush();
            int Result_num = Integer.parseInt(String.valueOf(pdbReader.read(data).charAt(0)));
            for (int i = 0; i + 1 < Result_num; i++) {
                outPrintList = new String[5];
                for (int j = 0; j < 5; j++) {
                    String cmd = "p Tools.av_OutList[" + (i + 1) + "]" + "[" + j + "]";
                    writer.write(cmd + "\n");
                    writer.flush();
                    //剔除用java获取输出时，额外得到的\r\n
                    outPrintList[j] = pdbReader.read(data).replace("\r\n","").trim();
                }
                if (i + 1 > av_outPrintList.size())
                    av_outPrintList.add(outPrintList);
            }

            for (int i = 0; i < av_outPrintList.size(); i++) {
                if (OutputIndex.contains(i+1))
                    for(String outPut:av_outPrintList.get(i))
                         result = result + outPut;
            }
        }

        result=result.replace("\\n","\r\n")
                .replace("(Pdb)","")
                .replace("'","");
        return  result;
    }

    public String getAv_finalString(Data data) throws IOException {

        writer.write("p Tools.av_finalString\n");
        writer.flush();
        String result=pdbReader.read(data);
        //当它返回'\r\n'时候，说明是空
        if(result.replace("'","").replace("\r\n","").equals(" "))
            result="";
        //这里这样做是为了，剔除使用java获得输入时候，额外得到的一个\r\n
        result=result.replace("\r\n","").trim();
        result=result.replace("\\n","\r\n")
                .replace("(Pdb)","")
                .replace("'","");
        return result;
    }

    public void getAv_OutList(Data data) throws IOException {

        writer.write("p len(av_OutList)\n");
        writer.flush();
        int Result_num= Integer.parseInt(String.valueOf(pdbReader.read(data).charAt(0)));
        for(int i=0;i+1<Result_num;i++){
               outPrintList=new String[5];
            for(int j=0;j<5;j++){
                String cmd = "p av_OutList[" + (i + 1) + "]"+"["+j+"]";
                writer.write(cmd+"\n");
                writer.flush();
                outPrintList[j]=pdbReader.read(data);
            }
            if(i+1>av_outPrintList.size())
            av_outPrintList.add(outPrintList);
        }
    }

    public void judgeResult(Data data, String status) throws IOException {

        int right_num = 0,error_num=0;

        for(int i=0;i<av_outPrintList.size();i++){
           String[] runGroupResult=av_outPrintList.get(i);
           order++;
           if(runGroupResult[4].contains("--------ERROR--------")){
               error_num++;
               //第一位标识是否通过，0未通过，1通过；第二位标识是否被禁用，0未被禁用，1已禁用
               if(status=="run")
               errorOrderMap.put(String.valueOf(order),("00"+runGroupResult[0]+runGroupResult[1]+runGroupResult[2]+runGroupResult[3]+runGroupResult[4]).replace("\\n","\r\n")
                                                                                                                                  .replace("(Pdb)","")
                                                                                                                                  .replace("'",""));
               if(status=="RepeatStart"){
                   if(errorOrderMap.containsKey(String.valueOf(order))) {
                       if (errorOrderMap.get(String.valueOf(order)).charAt(1) == '0'){
                           errorOrderMap.replace(String.valueOf(order),("20"+runGroupResult[0]+runGroupResult[1]+runGroupResult[2]+runGroupResult[3]).replace("\\n","\r\n")
                                   .replace("(Pdb)","")
                                   .replace("'",""));
                       }
                   }
                   if(!errorOrderMap.containsKey(String.valueOf(order))){
                       errorOrderMap.put(String.valueOf(order),("00"+runGroupResult[0]+runGroupResult[1]+runGroupResult[2]+runGroupResult[3]).replace("\\n","\r\n")
                               .replace("(Pdb)","")
                               .replace("'",""));
                   }
               }
           }
           //如果你是重复运行，且本次结果是正确，而之前是错的话。说明你这次做对了，所以删除错误数据
           else if(runGroupResult[4].contains("========RIGHT========")) {
               right_num++;
               if (status == "RepeatStart" && errorOrderMap.containsKey(String.valueOf(order))) {
                   errorOrderMap.remove(String.valueOf(order));
               }
           }
       }
       data.setOrder(order);
       data.setError_num(error_num);
       data.setErrorOrder(errorOrderMap);
       data.setRight_num(right_num);


    }

    public void redirect() throws IOException {
        String currentFunc=getCurrentFunc();

        //说明此时用户一直点击next，刚好退出了Stu.py，到了Dx.py中
        System.out.println("Now the function is :"+currentFunc);
        System.out.println(currentFunc.contains("execute()"));
        if(currentFunc.contains("execute()")){
            System.out.println(1);
            writer.write("continue\n");
            writer.flush();
            pdbReader.read(data);
           if(!data.isEnd()) redirect();
           return;

        }

        if(this.isReturn){
            System.out.println(2);
            writer.write("continue\n");
            writer.flush();
            pdbReader.read(data);
            this.isReturn=false;
            if (!data.isEnd()) redirect();
            return;
        }

         //当前停留在Check函数中
        if(currentFunc.contains("check_exec_print")){
            System.out.println(3);
            order++;
            writer.write("return\n");
            writer.flush();
            String result=pdbReader.read(data);

            //对测试数据正误进行判断
            if(status.equals("debug")){
                if(result.contains("ERROR"))
                    this.errorOrderMap.put(String.valueOf(order),"00"+getErrorResult());
            }

            if (order == errorOrder&&status.equals("RepeatDebug")) {
                if(result.contains("RIGHT")){
                    this.errorOrderMap.remove(String.valueOf(order));
                }
                else {
                    this.errorOrderMap.put(String.valueOf(order),"20"+getErrorResult());
                }
                getNextErrorOrder();

                //如果用户此时是重复调试的话，这组数据结束了所以要把断点清空，在redirect在遇到下一组错误数据时候会再次打上断点。但每次运行完都要清空断点
                if (status.equals("RepeatDebug")) {
                    changeBp("del");
                }
            }



            //如果下组是错误数据则再打上断点
            if(status.equals("RepeatDebug")&&order==errorOrder-1){
                changeBp("add");
            }



            writer.write("continue\n");
            writer.flush();
            pdbReader.read(data);
            if(!data.isEnd()) redirect();
            return;
        }

        if(currentFunc.contains("Tools.av_catchPrint")){
            writer.write("return\n");
            writer.flush();
            pdbReader.read(data);

            //如果是RepeatDebug且下一组数据是需要调试的且用户命令是next
            //如果是Debug且命令是next
            //在学生函数头打一个断点
            if((this.status.equals("RepeatDebug")&&this.cmd.contains("next")&&order==errorOrder-1)||this.status.equals("debug")&&this.cmd.trim().equals("next")){
                //在学生函数前打个一次性断点，方便next回来学生函数头,这里是默认加1了，还要额外写方法处理
                System.out.println("--------------------------------------------------------------------------------------------------------------------------------------");
                System.out.println(this.stuFunction.trim());
                String lineNumber= FileUtil.findStuFunLine(this.getDir()+"Stu.py",this.stuFunction.trim());
                System.out.println(lineNumber);
                writer.write("tbreak Stu.py:"+lineNumber+"\n");
                writer.flush();
                pdbReader.read(data);
            }

            if(status.equals("run")||status.equals("RepeatStart")){
                getAv_OutList(data);
                data.setOutput(getAv_finalString(data));
            }
//            else if(status.equals("RepeatDebug")){
//                data.setOutput(getRepeatDebugOutput(data));
//            }
//            else
//                data.setOutput(getAv_finalString(data));

            data.setOutput(getAv_finalString(data));
            writer.write("continue\n");
            writer.flush();
            pdbReader.read(data);

            if(!data.isEnd()) redirect();
            return;
        }

        if(currentFunc.contains("Stu")){
            System.out.println(5);
            //若停留在学生代码，则此时的输出只包含了本次测试数据之前的输出，因此要加上getCurrentOutput(data)，并只输出错误测试数据的输出
            if(status.equals("RepeatDebug"))
                data.setOutput(getRepeatDebugOutput(data)+getCurrentOutput(data));
            else if(status.equals("debug"))
                data.setOutput(getAv_finalString(data)+ getCurrentOutput(data));
            else
                //说明此时执行运行函数时候在学生代码处发生错误，否则不会在运行状态又停留在学生函数。因此需要得到发生错误前的输出
                data.setOutput(getAv_finalString(data)+ getCurrentOutput(data));
            return;
        }

        if(currentFunc.contains("input(")){


            //执行continue,直到输入提示被输出
            writer.write("continue\n");
            writer.flush();
            pdbReader.read(data);

            data.setOutput(getAv_finalString(data) + getCurrentOutput(data));



            isNeedInput(data);
            System.out.println("Now need to Input"+data.isNeedInput());
            //如果需要输入
            if(data.isNeedInput()) {
                return;
            }
            //假设不需要输入(当你是重复运行/调试的时候不需要输入，此时是否正确就我们就不管了，所以我们随便输入一个值)
            else {
                if(this.cmd.contains("next")){
                    //在下一行打断点，防止已输入完就一直往下走了
                    writer.write("b Stu.py:"+(Integer.valueOf(data.getLineNum()+1))+"\n");
                    writer.flush();
                    pdbReader.read(data);
                }

                writer.write("continue\n");
                writer.flush();
                pdbReader.read(data);

                writer.write("1\n");
                writer.flush();
                pdbReader.read(data);

                if (!data.isEnd())
                    redirect();
                return;
            }



        }




    }

    public void isNeedInput(Data data){

        if(!status.contains("Repeat")||(status.contains("Repeat")&&order==errorOrder-1)||status.contains("RepeatStart"))
            data.setNeedInput(true);
        else
            data.setNeedInput(false);
    }

    public String getCurrentFunc() throws IOException {
        System.out.println("Ready to run bt");
        writer.write("bt\n");
        writer.flush();
        String btcontent=pdbReader.read(data).trim();
        System.out.println(btcontent);
        String[] btList=btcontent.split("\n");
        for(int i=0;i<btList.length;i++)
            System.out.println(btList[i]);
        String result=null;
        System.out.print("the length of bt is:"+btList.length+"\n");
        if(btList[btList.length-3].replace("->","").contains("Stu")){
            btList[btList.length-3]=btList[btList.length-3].replace("->","");
            int index=btList[btList.length-3].indexOf("(");
            this.stuFunction=btList[btList.length-3].substring(0,index);
            if(this.stuFunction.indexOf("=")!=-1){
                index=this.stuFunction.indexOf("=");
                this.stuFunction=this.stuFunction.substring(index+1);
            }
        }
        result=btList[btList.length-3].replace("->","");
        //如果是学生自己定义的函数是没有Stu这个前缀，我们人为加上去,同时防止加多一个Stu
        if (btList[btList.length - 2].contains("stu.py")&&!result.contains("Stu")) {
            result = "Stu." + result;
        }
        if(btList[btList.length - 2].contains("None"))
            this.isReturn=true;
        return result;
    }

    public List<String> getBt() throws IOException {
        writer.write("bt\n");
        writer.flush();
        String[] btList = pdbReader.read(data).trim().split("\n");
        List<String> result=new ArrayList<>();
        for(String bt:btList) {
            if (bt.substring(0, 2).contains("->")) {
                if (!bt.contains("exec") && !bt.contains("execute")) {
                    result.add(bt.replace("->",""));
                }
            }
        }
        //把最后一个元素去掉
        System.out.println("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");
        System.out.println(result.size());
        result.remove(result.size()-1);
        return result;
    }

    public Data getData() {
        return this.data;
    }

    public String getErrorResult() throws IOException {
        String result="";
        writer.write("p AV_Output.getBuffer()\n");
        writer.flush();
        String outPut= pdbReader.read(data).trim().replace("/~/","").replace("\\n","\r\n");

//        for (int i=0;i<outPut.length;i++){
//            result+=outPut[i];
//        }
        return  outPut;
    }

    public void changeBp(String action) throws IOException {
        if(breakPoints==null)
            return;
        String cmd = action.equals("add") ? "b " : "clear ";

        for (String b : breakPoints) {
            writer.write(cmd + "Stu.py" + ":" + b + "\n");
            writer.flush();
            pdbReader.read(data);
        }
    }

    public String getLineNumber() throws IOException {
        writer.write("bt\n");
        writer.flush();
        String[] btList=pdbReader.read(data).trim().split("\n");
        String pattern1 = "[(][0-9]+[)]";
        Pattern r1 = Pattern.compile(pattern1);
        String content1=btList[btList.length-2];
        //本地输出tools.py,在服务器输出Tools.py
        if(content1.contains("tools.py")||content1.contains("Tools.py")){
            content1=btList[btList.length-4];
        }
        Matcher m1 = r1.matcher(content1);
        m1.find();
        String result=m1.group().replace("(","")
                                 .replace(")","");
        return String.valueOf(Integer.valueOf(result)-this.HiddenAreaLineNumber);
    }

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

    private void setWPValue() throws IOException {
        AnaLocal analLocal = new AnaLocal(p, data);
        //System.out.println("set wp: "+watchPoints);
        for (String key : watchPoints.keySet()) {
            writer.write("p " + key + "\n");
            writer.flush();
            String value = pdbReader.read(data);

            if (value.equals("")) watchPoints.put(key, "未找到");
            else {
                watchPoints.put(key, analLocal.getVariate(key));
            }
        }

        data.setWatchPoint(watchPoints);
    }

    public Data end() throws IOException {
        data = new Data();
        //关闭一下输入输出管道
        quit();
        data.setP(p);
        data.setErrorOrder(errorOrderMap);
        data.setRandomSeed(randomSeed);
        data.setStatus("quitDebug");
        return data;
    }

    public void quit() throws IOException {
        if (reader != null)
            reader.close();
        if (writer != null)
            writer.close();
        if (p != null)
            p.destroy();
        Killer.KILLER_THREAD_POOL.submit(new Killer(ID));
        data.setEnd(true);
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
            value=String.valueOf(Integer.valueOf(value)+this.HiddenAreaLineNumber);
            writer.write(cmd + "Stu.py" + ":" + value + "\n");
            writer.flush();
            pdbReader.read(data);
        }
    }


    public Data exeInput(String inputStr) throws IOException {
        System.out.println("Ready run exeInput");
        //如果是调试或者重复调试的时候且用户下一步是next的时候，需要在输入前在学生文件的下一行打断点，防止一输入就往下走了
        System.out.println((this.status.contains("debug")||this.status.contains("RepeatDebug"))&&this.cmd.contains("next"));
        if((this.status.contains("debug")||this.status.contains("RepeatDebug"))&&this.cmd.contains("next")){
            //在下一行打断点，防止已输入完就一直往下走了
            System.out.println("tbreak Stu.py:"+String.valueOf(Integer.valueOf(data.getLineNum())+1+this.HiddenAreaLineNumber)+"\n");
            writer.write("tbreak Stu.py:"+String.valueOf(Integer.valueOf(data.getLineNum())+1+this.HiddenAreaLineNumber)+"\n");
            writer.flush();
            pdbReader.read(data);
        }

        System.out.println("Ready run continue");
        writer.write("continue\n");
        writer.flush();

        System.out.println("Ready input number");
        if (!inputStr.endsWith("\n"))
            inputStr += "\n";
        System.out.println(inputStr.equals("5\n"));
        writer.write(inputStr);
        writer.flush();
        pdbReader.read(data);
        System.out.println("End input number");
        if (!data.isEnd()) {
            //这里不能这么草率认为不用输入，多次输入待处理
            data.setNeedInput(false);
            redirect();
            data.setLineNum(getLineNumber());
            if(status.contains("debug")||status.contains("RepeatDebug")){
                if(!data.isEnd())
                    setDebugDetails();
            }
        }

        //运行结束
        if(data.isEnd()) {
            data.setNeedInput(false);
            judgeResult(data, this.status);
            if (!data.getException().isEmpty()) {
                data.setException(data.getException().replace(data.getOutput().trim(), ""));
                data.setLineNum(getLineNumber());
            }
            reader.close();
            writer.close();
            p.destroy();
            data.setRandomSeed(this.randomSeed);
        }

        return data;
    }

    public BufferedWriter getWriter() {
        return writer;
    }

    public BufferedReader getReader() {
        return reader;
    }
}
