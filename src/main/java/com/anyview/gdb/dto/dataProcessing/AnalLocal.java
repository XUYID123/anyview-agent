package com.anyview.gdb.dto.dataProcessing;

import com.alibaba.fastjson.JSON;
import com.anyview.entity.VisualRelationship;
import com.anyview.entity.VisualType;
import com.anyview.gdb.utils.GdbReader;

import java.io.*;
import java.util.*;

public class AnalLocal {

    private Data data;

    private BufferedReader reader;

    private BufferedWriter writer;

    private List<String> idList = new ArrayList<>();

    private GdbReader gdbReader;

    private Map<String, Map<String, String>> sizeNameMap = new HashMap<>();

    private List<String> freedAddresses = new ArrayList<>();


    /**
     * 构造方法，初始化成员变量
     *
     * @param p
     * @param data 存储变量的对象
     */
    public AnalLocal(Process p, Data data) {
        this.reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
        this.writer = new BufferedWriter(new OutputStreamWriter(p.getOutputStream()));
        this.data = data;
        this.gdbReader = new GdbReader(reader, writer);
    }

    public void setFreedAddresses(List<String> freedAddresses) {
        this.freedAddresses = freedAddresses;
    }

    /**
     * 按括号匹配规则，将所有局部变量分割
     *
     * @param str
     * @return
     */
    private static List<String> split(String str) {
        str = str.trim() + "\n";
        List<String> result = new ArrayList<>();
        Stack<Character> stack = new Stack<>();
        int index;
        char c;

        while ((index = str.indexOf("=")) != -1) {
            String target = "";
            while (++index < str.length()) {
                c = str.charAt(index);

                if (c == '\n' && stack.isEmpty()) {
                    target = str.substring(0, index + 1).replace("\n", "");
                    str = str.substring(index + 1);
                    break;
                }

                if (c == '"') {
                    if (stack.isEmpty()) stack.push(c);
                    else {
                        if (stack.peek() == '"') stack.pop();
                        else if (!stack.contains('\'')) stack.push(c);
                    }
                }

                if (c == '\'') {
                    if (stack.isEmpty()) stack.push(c);
                    else {
                        if (stack.peek() == '\'') stack.pop();
                        else if (!stack.contains('"')) stack.push(c);
                    }
                }

                if ((c == '{' || c == '[' || c == '(') && !stack.contains('\'') && !stack.contains('"'))
                    stack.push(c);

                if ((c == '}' || c == ']' || c == ')') && !stack.contains('\'') && !stack.contains('"'))
                    stack.pop();
            }

            result.add(target);
        }
        return result;
    }


    /**
     * 获取局部变量和参数
     */
    public void getLocal(List<VisualType> visualTypes, List<VisualRelationship> visualRelationships) throws IOException {
        storeSizeName(visualRelationships);
        //获取局部变量
        writer.write("info args\n");
        writer.flush();
        List<String> variates = split(gdbReader.read(data));
        List<Variate> varList = new ArrayList(analysis(variates));//局部变量分析

        //获取参数
        writer.write("info locals\n");
        writer.flush();
        variates = split(gdbReader.read(data));
        varList.addAll(analysis(variates));//参数分析

        List<Variable> variables = new ArrayList<>();
        for (Variate variate : varList) {
            Variable variable = new Variable();
            writer.write("ptype " + variate.getName() + "\n");
            writer.flush();
            String type = gdbReader.read(data).replace("type = ", "").trim();
            if ((visualTypes != null && visualRelationships != null) && (type.contains("[") ||
                    type.contains("struct") || type.contains("union"))) {
                type = variate.getType();
                variable.setVisualization(getVisualization(type, visualTypes, visualRelationships));
            } else variable.setVisualization(null);
            variable.setVariate(variate);
            variables.add(variable);
        }

        data.setVariables(variables);//设置data
    }


    private Visualization getVisualization(String type, List<VisualType> visualTypes, List<VisualRelationship> visualRelationships) {
        type = type.replace("&", "").trim();
        Visualization visualization = new Visualization();
        for (VisualRelationship visualRelationship : visualRelationships) {
            if (type.equals(visualRelationship.getType())) {
                visualization.setType(type);
                List<String> data = null;
                if (visualRelationship.getData() != null)
                    data = JSON.toJavaObject(JSON.parseArray(visualRelationship.getData()), List.class);
                visualization.setData(data);

                List<String> pointers = null;
                if (visualRelationship.getPointer() != null)
                    pointers = JSON.toJavaObject(JSON.parseArray(visualRelationship.getPointer()), List.class);
                visualization.setPointers(pointers);

                List<VisualMethod> methods = null;
                if (visualRelationship.getMethod() != null)
                    methods = getVisualMethod(visualRelationship.getMethod(), visualTypes);
                visualization.setMethods(methods);

                Map<String, String> dataLength = null;
                if (visualRelationship.getSizeName() != null)
                    dataLength = JSON.toJavaObject(JSON.parseObject(visualRelationship.getSizeName()), Map.class);
                visualization.setDataLength(dataLength);

                break;
            }
        }
        return visualization;
    }


    private List<VisualMethod> getVisualMethod(String methodStr, List<VisualType> visualTypes) {
        List<String> methods = JSON.toJavaObject(JSON.parseArray(methodStr), List.class);
        List<VisualMethod> visualMethods = new ArrayList<>();
        for (String method : methods) {
            VisualMethod visualMethod = new VisualMethod();
            for (VisualType visualType : visualTypes) {
                if (method.equals(visualType.getId())) {
                    visualMethod.setID(method);
                    visualMethod.setName(visualType.getName());
                    visualMethod.setLayout(visualType.getLayout());
                    visualMethods.add(visualMethod);
                    break;
                }
            }
        }
        return visualMethods;
    }


    private void storeSizeName(List<VisualRelationship> visualRelationships) {
        for (VisualRelationship visualRelationship : visualRelationships) {
            if (visualRelationship.getSizeName() != null) {
                sizeNameMap.put(visualRelationship.getType(),
                        JSON.toJavaObject(JSON.parseObject(visualRelationship.getSizeName()), Map.class));
            }
        }
    }


    /**
     * 获取下面层数的变量信息
     *
     * @param name
     * @return
     * @throws IOException
     */
    public Variate getVariate(String name) throws IOException {
        idList = new ArrayList<>();
        Variate variate = new Variate();
        variate.setName(name);

        writer.write("whatis " + name + "\n");
        writer.flush();
        variate.setType(gdbReader.read(data).replace("type = ", "").trim());

        writer.write("p " + name + "\n");
        writer.flush();
        String value = gdbReader.read(data);
        variate.setValue(value.substring(value.indexOf("=") + 2).trim());

        variate = classify(variate);

        return variate;
    }


    /**
     * @param variates 所有变量初始信息
     * @return 包含所有分析过的变量的list
     * @throws IOException
     */
    private List<Variate> analysis(List<String> variates) throws IOException {
        List<Variate> varList = new ArrayList<>();

        if (!variates.isEmpty()) {//变量不为空
            for (String variate : variates) {
                idList = new ArrayList<>();

                Variate var = new Variate();
                int index = variate.indexOf("=");//根据等号分离变量名称与值

                if (index != -1) {
                    String name = variate.substring(0, index).trim();//变量名称
                    var.setName(name.trim());

                    String value = variate.substring(index + 1).trim();//变量的值
                    var.setValue(value.trim());

                    writer.write("whatis " + name + "\n");//变量类型
                    writer.flush();
                    var.setType(gdbReader.read(data).replace("type = ", "").trim());

                    varList.add(classify(var));//分类处理
                }
            }
        }
        return varList;
    }


    /**
     * 对变量分类处理
     *
     * @param var 进行分类处理的变量
     * @return 分类处理后的变量
     * @throws IOException
     */
    private Variate classify(Variate var) throws IOException {
        writer.write("ptype " + var.getName() + "\n");
        writer.flush();
        String type = gdbReader.read(data).replace("type = ", "").trim();

        if (type.contains("void (")) return var;

        if (type.contains("struct") || type.contains("union")) {//结构体或联合体
            String[] typeLines = type.split("\n");
            int lastIndex = typeLines.length - 1;

            if (typeLines[lastIndex].contains("*")) {//结构体指针
                if ((idList.contains(var.getValue()) && typeLines[0].contains("struct")) || idList.size() > 200) {//存在循环结构或超出最大长度
                    var.setInnerObj("");
                    return var;
                } else {
                    String id = var.getValue();
                    idList.add(id);

                    var = dealPointer(var);
                    if (var.getInnerObj() != null)
                        try {
                            var.setInnerObj(((Variate) var.getInnerObj()).getInnerObj());
                        } catch (ClassCastException ignored) {
                        }

                }
            } else if (typeLines[lastIndex].contains("[")) {//结构体数组
                var = dealArray(var);
            } else var = dealStructOrUnion(var);//结构体变量

        } else if (type.contains("*") || type.contains("[")) {//指针或数组
            if (type.contains("*")) {
                if (type.contains("[")) {
                    if (type.contains("(")) {
                        dealPointer(var);//数组指针
                    } else var = dealArray(var);//指针数组
                } else {//指针
                    if (idList.contains(var.getValue())) {//循环结构
                        var.setInnerObj("");
                        return var;
                    } else {
                        String id = var.getValue();
                        idList.add(id);
                        var = dealPointer(var);
                    }
                }
            } else var = dealArray(var);//数组
        }
        //其他变量（即简单变量）不需做特殊处理，直接返回
        return var;
    }


    /**
     * 指针类型处理
     *
     * @param pointer 需要处理的变量
     * @return pointer 处理好的指针对象
     * @throws IOException
     */
    private Variate dealPointer(Variate pointer) throws IOException {
        if (pointer.getValue().isEmpty() || pointer.getValue().equals("0x0")) {
            //空指针直接返回
            return pointer;
        }

        if (isFreedAddr(pointer.getValue())) {
            pointer.setValue(pointer.getValue() + "(freed)");
        }
        String rootVar = pointer.getName();
        int index = rootVar.indexOf("->");
        if (index != -1) rootVar = rootVar.substring(0, index);
        index = rootVar.indexOf(".");
        if (index != -1) rootVar = rootVar.substring(0, index);

        writer.write("whatis " + rootVar + "\n");
        writer.flush();
        String type = gdbReader.read(data).replace("type = ", "").
                replace("&", "").trim();
        //System.out.println("type: " + type + " containsKey: " + sizeNameMap.containsKey(type));
        boolean flag = false;
        if (sizeNameMap.containsKey(type)) {//可视化数据结构中指针类型数据域
            Map<String, String> nameMap = sizeNameMap.get(type);
            String dataName = pointer.getName();
            index = dataName.lastIndexOf("->");
            if (index != -1) dataName = dataName.substring(index + 2);
            index = dataName.lastIndexOf(".");
            if (index != -1) dataName = dataName.substring(index + 1);
            if (nameMap.containsKey(dataName)) {
                String sizeName = nameMap.get(dataName);
                writer.write("p " + pointer.getName().replace(dataName, sizeName) + "\n");
                writer.flush();
                String value = gdbReader.read(data);
                int size = Integer.parseInt(value.substring(value.indexOf("=") + 2).trim());
                if (size < 0) size = 0;
                List<Variate> arr = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    Variate elem = new Variate();
                    String name = pointer.getName() + "[" + i + "]";
                    elem.setName(name);

                    writer.write("p " + name + "\n");
                    writer.flush();
                    value = gdbReader.read(data);
                    elem.setValue(value.substring(value.indexOf("=") + 2).trim());

                    writer.write("whatis " + name + "\n");
                    writer.flush();
                    elem.setType(gdbReader.read(data).replace("type = ", "").trim());
                    arr.add(classify(elem));
                }
                pointer.setInnerObj(arr);
                flag = true;
            }
        }

        if (!flag) {
            String value = pointer.getValue();
            index = -1;
            while ((index = value.indexOf("\\", index + 1)) != -1) {
                if (!(value.charAt(index + 1) == '\\')) { //除去无效字符
                    value = value.substring(0, index) + "\"";
                    pointer.setValue(value);
                } else index++;
            }

            Variate ptObj = new Variate();//指针所指向的对象

            //设置指针所指对象属性
            String name = pointer.getName();//名称
            if (name.contains(".") || name.contains("->") || name.contains("[")) {
                ptObj.setName("*(" + name + ")");
            } else {
                ptObj.setName("*" + pointer.getName());
            }

            //writer.write("whatis *" + pointer.getName() + "\n");//类型
            //writer.flush();
            //type = gdbReader.read(data).replace("type = ", "").trim();
            ptObj.setType(type);

            writer.write("p " + ptObj.getName() + "\n");//值
            writer.flush();
            value = gdbReader.read(data).trim();

            if (!value.equals("")) {
                int start = value.indexOf("=");
                value = value.substring(start + 2);
                ptObj.setValue(value);
                ptObj = classify(ptObj);//指针所指对象再进行分类处理
            }
            pointer.setInnerObj(ptObj);
        }
        return pointer;
    }

    /**
     * 数组类型处理
     *
     * @param var 数组变量
     * @return
     * @throws IOException
     */
    private Variate dealArray(Variate var) throws IOException {
        List<Integer> shape = new ArrayList<>();//数组形状，list每个元素对应数组每一维度的长度
        String type = var.getType();
        //if (var.getName().contains("*")) var.setName("(" + var.getName() + ")");
        String[] name = new String[]{var.getName(), "", ""};//数组变量名,例： name = {"arr [", "0", "]"}

        //获取数组形状
        int start, end;
        start = type.indexOf("[");
        if (start == -1) return var;
        type = type.replace("[", "");
        type = type.substring(start);

        while ((end = type.indexOf("]")) != -1) {//循环查找字符串，以"]"为标志获取每一维度的长度
            String size = type.substring(0, end);//获取长度
            shape.add(Integer.parseInt(size));
            type = type.replaceFirst("]", "");//每获取一维度的长度后删除其标志
            type = type.replaceFirst(size, "");
        }

        return getArrayElem(shape, name);
    }

    /**
     * 获取数组的元素
     *
     * @param shape 数组形状
     * @param name  当前维度数组变量名
     * @return
     * @throws IOException
     */
    private Variate getArrayElem(List<Integer> shape, String[] name) throws IOException {
        int i, start, length;
        Variate array = new Variate();//数组对象
        List<Variate> nextList = new ArrayList<>();//数组变量的下一层元素

        String type, value;
        String varName = name[0] + name[1] + name[2];//将名称数组拼接成字符串

        //设置数组对象属性
        array.setName(varName);
        writer.write("whatis " + varName + "\n");
        writer.flush();
        type = gdbReader.read(data).replace("type = ", "").trim();
        array.setType(type);

        //通过名称增加下一维的信息，获取下一维度的元素
        if (varName.contains("*") && !varName.contains("(")) {
            name = new String[]{"(" + name[0] + name[1] + name[2] + ")" + "[", "", "]"};
        } else name = new String[]{name[0] + name[1] + name[2] + "[", "", "]"};
        if (!shape.isEmpty()) {//高维度元素
            writer.write("p &" + varName + "\n");
            writer.flush();
            value = gdbReader.read(data).trim();
            start = value.lastIndexOf(")");
            value = value.substring(start + 2);
            array.setValue(value);
            length = shape.remove(0);

            for (i = 0; i < length; i++) {
                List<Integer> shapeCopy = new ArrayList<>(shape);//保存数组形状，在处理同一维度的所有元素时应保持数组形状相同
                name[1] = String.valueOf(i);
                // System.out.println(name[0]+name[1]+name[2]+" "+shape);
                nextList.add(getArrayElem(shape, name));//获取下一维元素

                shape = new ArrayList<>(shapeCopy);//恢复数组形状
            }

            array.setInnerObj(nextList);
        } else {//数组对象的基本元素（最后一维）
            writer.write("p " + varName + "\n");
            writer.flush();
            value = gdbReader.read(data).trim();

            start = value.indexOf("=");
            value = value.substring(start + 2);
            array.setValue(value);

            array = classify(array);//对数组元素进行再分类
        }
        return array;
    }

    /**
     * 结构体、联合体类型的处理
     *
     * @param var
     * @return
     * @throws IOException
     */
    private Variate dealStructOrUnion(Variate var) throws IOException {
        Variate struct = new Variate(); //结构体（联合体）对象
        List members = new ArrayList();//结构体成员对象
        int start;

        //设置结构体对象属性
        struct.setName(var.getName());
        struct.setType(var.getType());

        writer.write("p &" + struct.getName() + "\n");
        writer.flush();
        String value = gdbReader.read(data).trim();
        start = value.indexOf(") ");
        if (start != -1)
            value = value.substring(start + 2).trim();
        if (isFreedAddr(value)) {
            value += "(freed)";
        }
        struct.setValue(value);

        //解析结构体|联合体结构
        writer.write("ptype " + struct.getName() + "\n");
        writer.flush();
        List<String> elems = Arrays.asList(gdbReader.read(data).split("\n"));
        if (elems.size() == 0) return struct;
        elems = elems.subList(1, elems.size() - 2);
        //System.out.println(elems);
        Stack<Character> stack = new Stack<>();
        for (String elem : elems) {

            elem = elem.replace(";", "").trim();
            if (elem.contains("{")) stack.push('{');
            if (elem.contains("}")) {
                if (!stack.isEmpty()) stack.pop();
                elem = elem.replace("}", "").trim();
            }
            int index = elem.indexOf(" ");
            if (index != -1) elem = elem.substring(index + 1);
            if (stack.isEmpty()) {
                index = elem.indexOf("[");
                if (index != -1) elem = elem.substring(0, index);
                //System.out.println(struct.getType() + " " + struct.getType().contains("*"));
                String memStr = struct.getType().contains("*") ? "->" : ".";
                String name = (struct.getName() + memStr + elem).replace("*", "");
                //System.out.println("********elem********: " + elem + "\nname: " + name);
                Variate member = new Variate();
                member.setName(name);

                writer.write("whatis " + name + "\n");
                writer.flush();
                member.setType(gdbReader.read(data).replace("type = ", "").trim());

                writer.write("p " + name + "\n");
                writer.flush();
                value = gdbReader.read(data).trim();
                //System.out.println("value: " + value);
                index = value.indexOf("=");
                if (index != -1) value = value.substring(index + 2).trim();
                index = value.indexOf(") ");
                if (index != -1) value = value.substring(index + 2).trim();
                member.setValue(value);
                if (!value.isEmpty()) {
                    member = classify(member);
                    members.add(member);
                }
            }
        }

        if (!members.isEmpty()) {//设置结构体变量的值
            struct.setInnerObj(members);
        }

        return struct;
    }

    private boolean isFreedAddr(String addr) {
        for (String freedAddr : freedAddresses) {
            if (addr.contains(freedAddr))
                return true;
        }
        return false;
    }

}
