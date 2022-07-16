package com.anyview.gdb.utils.debugger.PDB.utils;

import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Variable;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Variate;

import java.io.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AnaLocal {

    private Data data;

    private BufferedReader reader;

    private BufferedWriter writer;

    private PdbReader pdbReader;

    public AnaLocal(Process p, Data data) {
        this.reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
        this.writer = new BufferedWriter(new OutputStreamWriter(p.getOutputStream()));
        this.data = data;
        this.pdbReader = new PdbReader(reader, writer);
    }

    /**
     * 获取局部变量和参数
     */
    public void getLocal() throws IOException {
        //获取局部变量
        writer.write("dir()\n");
        writer.flush();
        List<String> variates= split(pdbReader.read(data).trim());
        if(variates.get(0).equals("")){
            data.setVariables(null);
            return;
        }
        List<Variate> varList = new ArrayList();//变量分析，返回一个包含一个个varite的List
        varList.addAll(analysis(variates));
        //这部分是和可视化相关的
        List<Variable> variables = new ArrayList<>();
        for (Variate variate : varList) {
            Variable variable = new Variable();
            variable.setVisualVariate(null);
            variable.setVariate(variate);
            variables.add(variable);
        }
        data.setVariables(variables);

    }

    private List<Variate> analysis(List<String> variates) throws IOException {
        List<Variate> varList = new ArrayList<>();
        if (!variates.isEmpty()) {
            for (String variate : variates) {
                Variate var = new Variate();

                String name = variate;//变量名称
                var.setName(name);
                
                
                writer.write("p "+name+"\n");
                writer.flush();
                String value=pdbReader.read(data) .replace("\r","")
                                                  .replace("\n","")
                                                  .replace("(Pdb)","");
                var.setValue(value);
                
                //通过执行whatis获取当前这个变量的类型
                writer.write("whatis " + name + "\n");//变量类型
                writer.flush();
                String type=pdbReader.read(data);
                if(type.contains("Function"))
                    continue;
                String pattern = "'[A-Za-z]+[.]*[A-Za-z]*'";
                Pattern r = Pattern.compile(pattern);
                Matcher m = r.matcher(type);
                m.find();
                var.setType(m.group().replace("'",""));

                //你只是获取了这个变量的名字和类型和值(有可能是具体的值，也有可能是地址)，classify是为了解析这个value为地址，解析出来之后赋值给var的innerObj
                //如果vallue是具体的值，那classify之后是null，也就是说var的innerObj为空
                varList.add(classify(var));//对变量分类处理

            }
        }
        return  varList;
    }

    private Variate classify(Variate var) throws IOException {

        String type=var.getType();
        if(type.contains("int")||type.contains("float")||type.contains("str")){
            return  var;
        }
        else if(type.contains("list")||type.contains("tuple")){
           return dealList(var);
        }
        else if(type.contains("dict")){
            return dealDict(var);
        }
        else if(type.contains("Stu")){
            return  dealClass(var);
        }
        return var;
    }

    private Variate dealClass(Variate var) throws IOException {
        List<Variate> member =new ArrayList<>();
        List<String> args=new ArrayList<>();
        List<String> class_arg_list=new ArrayList<>();
        List<String> class_arg_match=new ArrayList<>();

        writer.write("vars("+var.getType().substring(var.getType().indexOf(".")+1)+")"+"\n");
        writer.flush();
        String[] class_arg_arry=pdbReader.read(data).replace("mappingproxy","")
                .replace("(","")
                .replace(")","")
                .replace("{","")
                .replace("}","")
                .split(",");
        for(int i=0;i<class_arg_arry.length;i++){
            class_arg_list.add(class_arg_arry[i]);
        }

        for(int i=0;i<class_arg_list.size();i++){
            if(class_arg_list.get(i).contains("__module__")||class_arg_list.get(i).contains("__dict__")||class_arg_list.get(i).contains("__weakref__")||class_arg_list.get(i).contains("__doc__")||class_arg_list.get(i).contains("function")){
                class_arg_match.add(class_arg_list.get(i));
            }
        }
        class_arg_list.removeAll(class_arg_match);
        for(int i=0;i<class_arg_list.size();i++){
            args.add(class_arg_list.get(i).substring(0,class_arg_list.get(i).indexOf(":")).replace("'",""));
        }

        writer.write("p "+"vars("+var.getName()+")"+"\n");
        writer.flush();
        String result=pdbReader.read(data).replace("{","")
                                          .replace("}","")
                                          .replace("\r","")
                                          .replace("\n","");
        String pattern1 = "'[A-Z]*[a-z]*[0-9]*\\w*'";
        Pattern r1 = Pattern.compile(pattern1);
        Matcher m1 = r1.matcher(result);
        while (m1.find()){
            args.add(m1.group().replace("'",""));
        }


        for(int i=0;i<args.size();i++){
            Variate arg=new Variate();
            arg.setName(var.getName()+"."+args.get(i));


            writer.write("p "+var.getName()+"."+args.get(i)+"\n");
            writer.flush();
            String value=pdbReader.read(data) .replace("\r","")
                                 .replace("\n","");
            arg.setValue(value);


            writer.write("whatis "+var.getName()+"."+args.get(i)+"\n");
            writer.flush();
            String type=pdbReader.read(data);
            pattern1 = "'[A-Za-z]+[.]*[A-Za-z]*'";
            r1 = Pattern.compile(pattern1);
            m1 = r1.matcher(type);
            m1.find();
            arg.setType(m1.group().replace("'",""));

            arg=classify(arg);
            member.add(arg);
        }
        var.setInnerObj(member);
        var.setValue(var.getValue().substring(var.getValue().indexOf("0x")));
        return var;

    }

    private Variate dealDict(Variate var) throws IOException {
        List<String> keys=new ArrayList<>();
        List<Variate> values=new ArrayList<>();
        //如果元组中有引用变量的时候会出问题，等到写完解析类之后再来处理这种问题
        writer.write("p "+"list("+var.getName()+".keys())"+"\n");
        writer.flush();
        String[] result =pdbReader.read(data).replace("[","")
                                           .replace("]","")
                                           .replace("\r","")
                                           .replace("\n","")
                                           .split(",");
        keys=Arrays.asList(result);
        if(!(result.length==1&&result[0].equals(" "))){
            for (int i = 0; i < keys.size(); i++) {
                Variate key = new Variate();
                Variate value = new Variate();
                key.setName("kye[" + i + "]");
                key.setValue(keys.get(i));
                writer.write("whatis " + "list(" + var.getName() + ".keys())[" + i + "]" + "\n");//变量类型
                writer.flush();
                String type = pdbReader.read(data);
                String pattern1 = "'[A-Za-z]+[.]*[A-Za-z]*'";
                Pattern r1 = Pattern.compile(pattern1);
                Matcher m1 = r1.matcher(type);
                m1.find();
                key.setType(m1.group().replace("'", ""));
                key = classify(key);


                value.setName(var.getName() + "[" + keys.get(i) + "]");
                writer.write("p " + var.getName() + "[" + keys.get(i) + "]" + "\n");
                writer.flush();
                String value1 = pdbReader.read(data).replace("\r", "")
                        .replace("\n", "")
                        .replace("(Pdb)", "");
                value.setValue(value1);
                writer.write("whatis " + var.getName() + "[" + keys.get(i) + "]" + "\n");//变量类型
                writer.flush();
                String value_type = pdbReader.read(data);
                m1 = r1.matcher(value_type);
                m1.find();
                value.setType(m1.group().replace("'", ""));

                key.setInnerObj(classify(value));
                values.add(key);
            }
            }

       var.setInnerObj(values);
        return var;
    }

    private Variate dealList(Variate var) throws IOException {

        List<String> shape = new ArrayList<>();
        writer.write("p np.array("+var.getName()+").shape"+"\n");
        writer.flush();
        String result =pdbReader.read(data);

        String pattern = "[0-9]";
        Pattern r = Pattern.compile(pattern);
        Matcher m = r.matcher(result);
        while(m.find()){
            String number=m.group();
            shape.add(number);
        }
        return getList(shape,var.getName());



    }

    private Variate getList(List<String> shape, String name) throws IOException {
        Variate list=new Variate();
        list.setName(name);

        writer.write("whatis " + name + "\n");//变量类型
        writer.flush();
        String type=pdbReader.read(data);
        String pattern = "'[A-Za-z]+[.]*[A-Za-z]*'";
        Pattern r = Pattern.compile(pattern);
        Matcher m = r.matcher(type);
        m.find();
        list.setType(m.group().replace("'",""));


        List<Variate> nextList = new ArrayList<>();
        if(!shape.isEmpty()){
            writer.write("p "+name+"\n");
            writer.flush();
            String value=pdbReader.read(data) .replace("\r","")
                    .replace("\n","")
                    .replace("(Pdb)","");
            list.setValue(value);
            String length=shape.remove(0);
            for(int i=0;i<Integer.valueOf(length);i++){
                List<String > shapeCopy = new ArrayList<>(shape);
                nextList.add(getList(shape,list.getName()+"["+i+"]"));
                shape = new ArrayList<>(shapeCopy);//恢复数组形状
            }
            list.setInnerObj(nextList);
        }
        else {
            writer.write("p "+name+"\n");
            writer.flush();
            String value=pdbReader.read(data) .replace("\r","")
                    .replace("\n","")
                    .replace("(Pdb)","");
            list.setValue(value);
            list=classify(list);
        }
        return  list;
    }

    public Variate getVariate(String name) throws IOException {
        Variate var = new Variate();
        var.setName(name);

        writer.write("p "+name+"\n");
        writer.flush();
        String value=pdbReader.read(data) .replace("\r","")
                .replace("\n","")
                .replace("(Pdb)","");
        var.setValue(value);

        //通过执行whatis获取当前这个变量的类型
        writer.write("whatis " + name + "\n");//变量类型
        writer.flush();
        String type=pdbReader.read(data);
        String pattern = "'[A-Za-z]+[.]*[A-Za-z]*'";
        Pattern r = Pattern.compile(pattern);
        Matcher m = r.matcher(type);
        m.find();
        var.setType(m.group().replace("'",""));

        //你只是获取了这个变量的名字和类型和值(有可能是具体的值，也有可能是地址)，classify是为了解析这个value为地址，解析出来之后赋值给var的innerObj
        //如果vallue是具体的值，那classify之后是null，也就是说var的innerObj为空
        var=classify(var);
        return var;
    }


    private  List<String> split(String str) {
        List<String> result = new ArrayList<>();
        str=str.replace("[","")
                .replace("]","")
                .replace("'","")
                .replace("\r","")
                .replace("\n","")
                .replace("(Pdb)","");
        String[] splitResult=str.split(",");
        result= Arrays.asList(splitResult);
        return  result;
    }


}