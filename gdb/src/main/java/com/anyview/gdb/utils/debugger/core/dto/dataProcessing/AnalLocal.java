package com.anyview.gdb.utils.debugger.core.dto.dataProcessing;

import com.alibaba.fastjson.JSON;
import com.anyview.gdb.utils.debugger.GDB.utils.GdbReader;
import com.anyview.gdb.utils.debugger.core.dto.VisualData;
import com.anyview.gdb.utils.debugger.core.utils.AddressMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.jdbc.Null;

import java.io.*;
import java.rmi.MarshalledObject;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author ?
 * @description
 * @create ?
 * @Modified By ShallCanyon
 * @Modified time 2021-11-4 16:21
 */
@Slf4j
public class AnalLocal {

    private Data data;

    private BufferedReader reader;

    private BufferedWriter writer;

    /**
     * 用于变量或参数解析过程中保存变量及其地址对应关系的映射表
     */
    private AddressMap addressMap = new AddressMap();

    private Map<String, Variate> addressMapNew = new HashMap<>();

    private Map<String, String> allocAddressMap = new HashMap<>();

    private int structNum = 0;

    private GdbReader gdbReader;
    /**
     * 可视化数据表中的所有数据域长度变量名，作为缓存进行快速查询
     */
    private Map<String, Set<Map<String, String>>> sizeNameMap = new HashMap<>();
    /**
     * 用于保存被释放的内存地址
     */
    private List<String> freedAddresses = new ArrayList<>();
    /**
     * 部分数据结构的长度上限
     */
    private final static Integer sizeUpperLimit = 100;
    /**
     * 部分数据结构的长度下限
     */
    private final static Integer sizeLowerLimit = 0;
    /**
     * 多sizeName的固定分隔符
     */
    private final static String multiSizeNameSplitter = "/";


    /**
     * 构造方法，初始化成员变量
     *
     * @param p    gdb进程
     * @param data 存储变量的对象
     */
    public AnalLocal(Process p, Data data) {
        this.reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
        this.writer = new BufferedWriter(new OutputStreamWriter(p.getOutputStream()));
        this.data = data;
        this.gdbReader = new GdbReader(reader, writer);
    }

    public void setAllocAddressMap(Map<String, String> allocAddressMap) {
        this.allocAddressMap = allocAddressMap;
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
                    if (stack.isEmpty()) {
                        stack.push(c);
                    } else {
                        if (stack.peek() == '"') {
                            stack.pop();
                        } else if (!stack.contains('\'')) {
                            stack.push(c);
                        }
                    }
                }

                if (c == '\'') {
                    if (stack.isEmpty()) {
                        stack.push(c);
                    } else {
                        if (stack.peek() == '\'') {
                            stack.pop();
                        } else if (!stack.contains('"')) {
                            stack.push(c);
                        }
                    }
                }

                if ((c == '{' || c == '[' || c == '(') && !stack.contains('\'') && !stack.contains('"')) {
                    stack.push(c);
                }

                if ((c == '}' || c == ']' || c == ')') && !stack.contains('\'') && !stack.contains('"')) {
                    stack.pop();
                }
            }

            result.add(target);
        }
        return result;
    }

    /**
     * 规范化gdb返回的变量与地址数据
     * 部分题目的变量解析会返回如：p = @0x1407ec0: 0x1407ef0 这样的错误地址，需要将冒号前的错误内容删除
     *
     * @param addrList gdb提供的变量与地址数据
     * @return 完成规范化的变量与地址数据
     */
    public List<String> normalizeAddress(List<String> addrList) {
        for (int i = 0; i < addrList.size(); i++) {
            String addr = addrList.get(i);
            if (addr.contains(":")) {
                int index = addr.indexOf("=");
                if (index != -1) {
                    //这里需要将“p = ”以及后面的内容切分出来，防止调用split导致变量信息被删除
                    String prefix = addr.substring(0, index + 2);
                    String suffix = addr.substring(index + 2);
                    //这里的suffix为@0x1407ec0: 0x1407ef0，抛弃冒号前的内容
                    String correctAddress = suffix.split(":")[1].trim();
                    addrList.set(i, prefix + correctAddress);
                    log.warn("Wrong address appears: {}, normalized to current address: {}",
                            addr, prefix + correctAddress);
                }
            }
        }
        return addrList;
    }


    public void getLocalNew(List<VisualData> visualData) throws IOException {

        storeSizeName(visualData);
        writer.write("getLocal\n");
        writer.flush();
        String[] variates = gdbReader.read(data).split("\n");

        List<String> name = getName(variates);

        List<Variate> result = divideType(name);

        //这部分是和可视化相关的
        List<Variable> variables = new ArrayList<>();
        for (Variate variate : result) {
            Variable variable = new Variable();
            writer.write("ptype " + variate.getName() + "\n");
            writer.flush();
            String type = gdbReader.read(data).replace("type = ", "").trim();
            if ((visualData != null) && (type.contains("[") ||
                    type.contains("struct") || type.contains("union"))) {
                type = variate.getType();
                variable.setVisualVariate(getVisualVariate(type, visualData));
            } else {
                variable.setVisualVariate(null);
            }
            variable.setVariate(variate);
            variables.add(variable);
        }

        data.setVariables(variables);
    }

    private List<String> getName(String[] variates) {
        List<String> names = new ArrayList<>();
        //获取变量名称
        for (String variate :
                variates) {
            int index = variate.indexOf("=");
            //根据等号分离变量名称与值
            if (index != -1) {
                //变量名称
                String name = variate.substring(0, index).trim();
                names.add(name);
            }
        }
        return names;
    }

    public Variate divideType(String varName) throws IOException {
        List<String> name = new ArrayList<>();
        name.add(varName);
        return divideType(name).get(0);
    }

    /**
     * 分类处理
     *
     * @param varNames
     * @return
     */
    public List<Variate> divideType(List<String> varNames) throws IOException {
        // 给被free掉的变量的value加个free
        List<Variate> vars = new ArrayList<>();
        //获取变量的类型,并且给变量的value、type等赋值
        for (String name: varNames) {
            Variate var = new Variate<>();

            List<String> members = anaVariateSimpleFiled(var, name);
            if (members == null) {
                continue;
            }
            int memberSize = members.size();
            // ptype的第一行，可以判断变量是否结构体、联合体
            String firstMember = members.get(0);
            // ptype的最后一行，可以判断变量是否指针
            String lastMember = members.get(memberSize - 1);

            // 处理alloc出来的指针，如果指针对应类型的长度大于1，就将指针当做数组来处理
            if (lastMember.contains("*") && !lastMember.contains("void *")) {
                for (String key : allocAddressMap.keySet()) {
                    if (var.getValue().contains(key)) {
                        // 获取指针所指向的变量的类型
                        String type = "";
                        if (firstMember.contains("struct")) {
                            type = firstMember.substring(firstMember.indexOf("struct ") + 7, firstMember.indexOf("{")).trim();
                        } else if (firstMember.contains("*")) {
                            type = firstMember.substring(firstMember.indexOf("=") + 2, firstMember.indexOf("*")).trim();
                        }
                        // 多重指针要在type后面加“*”，例如int类型的二重指针，它指向的应该是一个int类型的一重指针，type应该是int*
                        int multi = countString(lastMember, "*");
                        while (multi > 1) {
                            type += "*";
                            multi--;
                        }
                        if (!type.equals("")) {
                            // 获取一个type类型占用多少内存
                            writer.write("p sizeof(" + type + ")\n");
                            writer.flush();
                            String result = gdbReader.read(data);
                            result = result.substring(result.indexOf("=") + 2).trim();
                            String mSize = allocAddressMap.get(key);

                            Integer n1 = new Integer(mSize);
                            Integer n2 = new Integer(result);
                            Integer length = n1 / n2;
                            if (length > 1) {
                                var.setType(type + " [" + length + "]");
                            }
                        }
                    }
                }
            }

            // 处理结构体、结构体指针、联合体
            // 如果 structNum 大于200，说明可能存在野指针，解析陷入死循环，不再解析结构体
            if ((firstMember.contains("struct") || firstMember.contains("union")) && !var.getType().contains("[") && structNum++ < 100) {
                if (var.getValue().contains("0x0")) {
                    vars.add(var);
                    continue;
                }

                if (addressMapNew.containsKey(var.getValue())) {
                    Variate cvar = (Variate) clone(addressMapNew.get(var.getValue()));
                    writer.write("getType " + var.getType().replaceAll(" ", "") + " " + cvar.getType().replaceAll(" ", "") + "\n");
                    writer.flush();
                    String[] types = gdbReader.read(data).split("\n");
                    if (types[0].contains("*") && types[0].contains(types[1])) {
                        if (cvar.getInnerObj() != null) {
                            var.setInnerObj(cvar.getInnerObj());
                        } else {
                            var.setInnerObj(null);
                        }
                        vars.add(var);
                        continue;
                    }
                }

                if (!firstMember.contains("union")) {
                    addressMapNew.put(var.getValue(), var);
                    //对结构体指针进行处理，主要对它的innerobj赋值
                    var.setInnerObj(anaStruct(members, var));
                    addressMapNew.put(var.getValue(), var);
                } else {
                    var.setInnerObj(anaStruct(members, var));
                }

            }
            // 处理普通类型数组、数组指针、指针数组 、结构体数组
            else if (var.getType().contains("[") || lastMember.contains("[")) {
                var.setInnerObj(anaArray(var, lastMember));
            }
            // 处理普通类型指针
            else if (var.getType().contains("*") || lastMember.contains("*")) {
                var.setInnerObj(anaPointer(var));

            }

            vars.add(var);
        }

        return vars;
    }

    /**
     * 解析变量的type、capacity、value属性
     *
     * @param var  空的variate对象，直接给这个对象设置type、capacity、value
     * @param name 变量名称
     * @return 返回变量的ptype信息，方便后面根据变量的类型解析其innerObj
     * @throws IOException
     */
    private List<String> anaVariateSimpleFiled(Variate var, String name) throws IOException {
        writer.write("anaType " + name + "\n");
        writer.flush();

        String[] split = gdbReader.read(data).split("@\n");

        if (split.length < 3) {
            log.warn("变量{}解析失败，错误信息：{}\n", name, split);
            return null;
        }
        // 变量的whatis信息
        String whatis = split[0];
        // 变量所占用的内存大小
        String size = split[1];
        // 变量的ptype信息
        String ptype = split[2];

        var.setName(name);

        // 设置变量的type属性
        var.setType(whatis
                .replace("type = ", "")
                .replace("&", "")
                .trim());

        //设置变量的capacity属性
        if (size.contains("Cannot")) {
            var.setCapacity(0);
        } else {
            var.setCapacity(Integer.parseInt(size.substring(size.indexOf("=") + 2).trim()));
        }

        // 将变量的ptype信息分割，此处是针对结构体变量，结构体变量的ptype包括其所有属性
        List<String> members = Arrays.asList(ptype.split("\n"));
        int memberSize = members.size();
        // ptype的第一行，可以判断变量是否结构体、联合体
        String firstMember = members.get(0);
        // ptype的最后一行，可以判断变量是否指针
        String lastMember = members.get(memberSize - 1);

        // 设置变量的value属性，指针、结构体、数组变量value属性是其地址，其他变量value是它的值
        String address;
        // 要用ptype信息的最后一行来判断变量是否指针，因为结构体可以有其他类型名称，whatis的变量类型不能准确判断结构体变量是否指针
        // 结构体、联合体、数组，用p &(变量名)获取其地址
        if ((firstMember.contains("struct") ||
                firstMember.contains("union") ||
                firstMember.contains("["))
                && !lastMember.contains("*")) {
            writer.write("p &(" + name + ")\n");
        }
        // 指针，p 获取的是指针所指向的地址；普通变量，p 获取的是变量的值
        else {
            writer.write("p " + name + "\n");
        }

        writer.flush();
        address = gdbReader.read(data);
        // 如果read到'Cannot access..'，说明p的变量为空，给Value赋值0x0
        if (address.contains("Cannot")) {
            var.setValue("0x0");
        } else {
            //如果p得到的是地址，则是以这样的形式：$8 = (BiTree) 0x6231a0，给value赋值0x...之后的内容
            //如果变量是一个指针的引用变量，则p得的结果是这样的$3 = (int *&) @0x7fffffffe368: 0x602010，':'之后才是真正的地址
            int index = address.indexOf(":");
            // 没有':'就去获取'0x'的位置
            index = (index == -1) ? address.indexOf("0x") : index + 2;
            if (index != -1) {
                address = address.substring(index).trim();
            } else {
                // 如果不存在），则应该是普通变量的值，如：$1 = 97 'a'，获取等号之后的值
                index = address.indexOf("=");
                address = address.substring(index + 2).trim();
            }

            if (freedAddresses.contains(address)) {
                address += "(freed)";
            }

            if (address.contains("'\\")) {
                index = address.indexOf("'\\");
                address = address.substring(0, index - 1);
            }

            var.setValue(address);
        }
        return members;
    }

    /**
     * 解析指针
     *
     * @param par 指针变量
     * @return 返回解析完成的指针所指向的变量
     * @throws IOException
     */
    private List<Variate> anaPointer(Variate par) throws IOException {

        // void指针是无类型指针，不能对其进行解析
        if ("void *".equals(par.getType())) {
            return null;
        }

        //处理双指针(目前仅支持DS08ES10这题)
        if (par.getType().contains("**")) {

            String name = par.getName();
            if(name.contains("G")){
                name = name.substring(0, name.indexOf("."));

                String sizeName = name + ".n";

                writer.write("p "+ sizeName+ "\n");
                writer.flush();
                String size = gdbReader.flush(data);
                size = size.substring(size.indexOf("=") + 2).trim();

                if ((size != null) && (size != "0") && !size.contains("symbol") && !size.contains("address")) {

                    writer.write("p " + par.getName() + "\n");
                    writer.flush();

                    String address = gdbReader.flush(data);
                    address = address.substring(address.indexOf(")") + 2).trim();

                    if (!"0x0".equals(address)) {

                        List<String> tempList = new ArrayList<>();

                        for (int i = 0; i < Integer.parseInt(size); i++) {
                            tempList.add(par.getName() + "[" + i + "]");
                        }

                        List<Variate> variates = divideType(tempList);

                        return variates;
                    }
                }
            }
        }

        //目前仅支持DS08ES10这题
        if (par.getName().contains("G") && "int *".equals(par.getType())) {
            List<String> tempList = new ArrayList<>();

            String name = par.getName();
            name = name.substring(0, name.indexOf("."));

            String sizeName = name + ".n";

            writer.write("p "+ sizeName+ "\n");
            writer.flush();
            String size = gdbReader.flush(data);
            size = size.substring(size.indexOf("=") + 2).trim();

            if (size != null && size != "0" && !size.contains("symbol") && !size.contains("address")) {
                for (int i = 0; i < Integer.parseInt(size); i++) {
                    tempList.add(par.getName() + "[" + i + "]");
                }
                List<Variate> variates = divideType(tempList);
                return variates;
            }
        }

        //普通指针
        List<String> pointerName = new ArrayList<>();
        pointerName.add("*" + par.getName());
        List<Variate> variates = divideType(pointerName);

        return variates;
    }

    /**
     * 解析数组
     * 先解析出数组中每一个元素的名称，再调用divideType
     *
     * @param par        数组变量
     * @param lastMember whatis中最后一行
     * @return 返回解析完成的元素集合
     * @throws IOException
     */
    private List<Variate> anaArray(Variate par, String lastMember) throws IOException {

        List<String> arraysName = new ArrayList<>();

        String name = par.getName();
        String type = par.getType();
        //分别是 '['的位置、']'的位置 和数组的长度
        int start, end, length;

        if (type.contains("variable")) {
            length = 1;
        } else {
            start = type.indexOf("[");
            end = type.indexOf("]");
            if (start == -1 || end == -1) {
                start = lastMember.indexOf("[");
                end = lastMember.indexOf("]");
                length = Integer.parseInt(lastMember.substring(start + 1, end));
            } else {
                length = Integer.parseInt(type.substring(start + 1, end));
            }
        }

        for (int i = 0; i < length; i++) {

            String elemName;
            // 数组指针：name = a    type = int (*)[3]，数组内元素的变量名应该为 (*a)[0]
            if (type.contains("(*)")) {
                elemName = "(*" + name + ")[" + i + "]";
            } else {
                elemName = name + "[" + i + "]";
            }

            arraysName.add(elemName);
        }

        List<Variate> variates = divideType(arraysName);
        return variates;
    }

    /**
     * 解析结构体，本质是解析出结构体的成员的变量名
     * 例如一个结构体a，有一个成员data，将解析出a->data，再去调用divideType(a->data)
     *
     * @param elems 结构体的成员列表
     * @param par   结构体变量
     * @return 返回解析完成的成员变量集合
     * @throws IOException
     */
    private List<Variate> anaStruct(List<String> elems, Variate par) throws IOException {
        List<Variate> innerObj = new ArrayList<>();

        // 判断是否为可视化相关，并且数据域长度需要额外解析的类型
        boolean isAnalyzeMemberSize = false;
        Set<Map<String, String>> nameMap = null;
        if (sizeNameMap.containsKey(par.getType())) {
            isAnalyzeMemberSize = true;
            nameMap = sizeNameMap.get(par.getType());
        }

        List<String> names = new ArrayList<>();
        elems = elems.subList(1, elems.size() - 1);
        Stack<Character> stack = new Stack<>();
        //对<ElemType data；,LNode *next；>一行一行分析
        for (String elem : elems) {

            elem = elem.replace(";", "").trim();

            // 如果结构体内包含联合体，则其ptype类似这样，我们只要un就可以
            //type = struct GLNode {
            //    ElemTag tag;
            //    union {
            //        char atom;
            //        struct {...} ptr;
            //    } un;
            //} *
            if (elem.contains("{")) {
                stack.push('{');
            }
            if (elem.contains("}")) {
                if (!stack.isEmpty()) {
                    stack.pop();
                }
                elem = elem.replace("}", "").trim();
            }

            int index = elem.indexOf(" ");
            //把ElemType data中的ElemType去掉，我们只要它的名字data
            if (index != -1) {
                elem = elem.substring(index + 1);
            }

            // 如果stack不为空，则说明结构体内包含联合体
            if (!stack.isEmpty()) {
                continue;
            }

            // 有'['的是数组
            index = elem.indexOf("[");
            if (index != -1) {
                elem = elem.substring(0, index);
            }
            // 有')'的是函数指针
            index = elem.indexOf(")");
            if (index != -1) {
                elem = elem.substring(1, index);
            }

            elem = elem.replace("*", "");

            boolean isNeedToDealMemberSize = false;

            if (isAnalyzeMemberSize == true && nameMap != null) {
                // 获取nameMap中type与sizeName的映射关系
                for (Map<String, String> map : nameMap) {
                    if (map.get(elem) != null && isElemExist(elems, map.get(elem))) {
                        isNeedToDealMemberSize = true;
                        String sizeName = map.get(elem);
                        Variate variate = anaStructMemberSize(par, elem, sizeName);
                        innerObj.add(variate);
                    }
                }
            }

            if (!isNeedToDealMemberSize) {
                //整合一下data和p，变成p.data或者*p->data
                String memStr = (par.getType().contains("*") || par.getName().contains("*")) ? "->" : ".";
                // <ElemType data,LNode *next> 比如这里*next 我们只要next
                String name = (par.getName() + memStr + elem).replace("*", "");

                names.add(name);
            }


        }
        innerObj.addAll(divideType(names));

        return innerObj;
    }

    private boolean isElemExist(List<String> elems, String sizeName) {
        for (String elem : elems) {
            if (elem.contains(sizeName)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 解析需要可视化的结构体变量数据域的长度
     *
     * @param par      结构体变量
     * @param elem     结构体的数据域名称
     * @param sizeName 结构体中代表数据域长度的成员名称
     * @return 返回解析完成的数据域的变量，将添加到par的innerObj中
     * @throws IOException
     */
    private Variate anaStructMemberSize(Variate par, String elem, String sizeName) throws IOException {

        Variate var = new Variate();

        //解析出变量par与其成员之间的连接符，例如par是个指针，则连接符为"->"，即par->elem
        String memStr = (par.getType().contains("*") || par.getName().contains("*")) ? "->" : ".";
        String elemName = "";

        // 处理sizenamemap中对应数据结构的数据域，通过获取如长度(size)等数据，对该数据域进行二次解析
        // 如rcd->size，在获取size后对动态数组rcd进行二次解析，实现动态数组的解析
        if (sizeName != null) {
            // 用于处理数据域长度变量名中存在类似 elem:lastIndex#+1 的情况
            // 上述情况下，bias 即为 +1，添加到下面的size中
            int bias = 0;
            int index = sizeName.indexOf("#");
            if (index != -1) {
                bias = evalBias(sizeName.substring(index + 1));
                sizeName = sizeName.substring(0, index);
            }
            // 当sizeName是类似m*n的情况时，将m与n分别保存到sizeNameList中
            // 若并非此情况，则sizeNameList长度为1，唯一元素为sizeName，方便统一处理
            String[] sizeNameList;
            if (sizeName.contains("*")) {
                sizeNameList = sizeName.split("\\*");
            } else {
                sizeNameList = new String[1];
                sizeNameList[0] = sizeName;
            }
            // 将字符串的size转换成数字，并进行合法性判断与偏移处理
            List<Integer> shape = new ArrayList<>();
            for (String s : sizeNameList) {
                elemName = (par.getName() + memStr + s).replace("*", "");
                //把G.vexs换成G.n 这样就可以打印出这个G有多少个顶点，然后遍历查询
                writer.write("p " + elemName + "\n");
                writer.flush();
                String value = gdbReader.read(data);
                if (value.indexOf("=") != -1) {
                    int size = Integer.parseInt(value.substring(value.indexOf("=") + 2).trim());
                    size += bias;
                    // 添加限制，防止size因为未初始化而产生的随机数导致gdb卡在下面的for循环中
                    if (size < sizeLowerLimit || size > sizeUpperLimit) {
                        size = 0;
                    }
                    shape.add(size);
                }
            }
            if (!shape.isEmpty()) {
                // 解析结构体par的内部成员elem的name、type、value等属性
                elemName = (par.getName() + memStr + elem).replace("*", "");
                anaVariateSimpleFiled(var, elemName);

                List<Variate> arrs = new ArrayList<>(shape.get(0));
                String arrType = null;
                for (int i = 0; i < shape.get(0); i++) {
                    String arrName = elemName + "[" + i + "]";
                    Variate arr = divideType(arrName);

                    // 当arrType还没赋值时获取变量类型，之后不再获取以提高解析速度
                    if (arrType == null) {
                        // 获取arr的类型
                        writer.write("whatis " + arrName + "\n");
                        writer.flush();
                        arrType = gdbReader.read(data)
                                .replace("type = ", "")
                                .replace("&", "").trim();
                    }

                    // 目前的数据结构当中最多是二重指针
                    if (shape.size() >= 2) {
                        String type = arrType + "[" + shape.get(1) + "]";
                        arr.setType(type);
                        arr.setInnerObj(anaArray(arr, null));
                    }
                    arrs.add(arr);
                }
                var.setInnerObj(arrs);
            }
        }

        return var;
    }

    /**
     * 获取局部变量和参数并设置于data的variables字段
     *
     * @param visualData 可视化数据表，用于在变量解析过程中赋值对应的可视化数据
     * @throws IOException
     */
    public void getLocal(List<VisualData> visualData) throws IOException {

        storeSizeName(visualData);
        //获取当前函数有哪些参数
        writer.write("info args\n");
        writer.flush();
        //split就是相当于以换行符，把info args的结果切割，方便后面的局部变量分析(一行一行的来分析)
        List<String> variates = split(gdbReader.read(data));
        variates = normalizeAddress(variates);
        List<Variate> varList = new ArrayList<>(analysis(variates));//变量分析，返回一个包含一个个varite的List

        //获取局部变量
        writer.write("info locals\n");
        writer.flush();
        variates = split(gdbReader.read(data));
        variates = normalizeAddress(variates);
        varList.addAll(analysis(variates));//参数分析

        //这部分是和可视化相关的
        List<Variable> variables = new ArrayList<>();
        for (Variate variate : varList) {
            Variable variable = new Variable();
            writer.write("ptype " + variate.getName() + "\n");
            writer.flush();
            String type = gdbReader.read(data).replace("type = ", "").trim();
            if ((visualData != null) && (type.contains("[") ||
                    type.contains("struct") || type.contains("union"))) {
                type = variate.getType();
                variable.setVisualVariate(getVisualVariate(type, visualData));
            } else {
                variable.setVisualVariate(null);
            }
            variable.setVariate(variate);
            variables.add(variable);
        }

        //variable里面包含了局部变量variate，可视化的相关信息
        data.setVariables(variables);//设置data
    }

    /**
     * 根据提供的type获取其可视化数据结构变量
     *
     * @param type       提供的type
     * @param visualData 可视化数据表
     * @return type对应的可视化数据结构变量
     */
    private VisualVariate getVisualVariate(String type, List<VisualData> visualData) {
        type = type.replace("&", "").trim();
        //Visualization visualization = new Visualization();
        VisualVariate visualVariate = new VisualVariate();
        for (VisualData v : visualData) {
            List<String> typeNameList = JSON.toJavaObject(JSON.parseArray(v.getTypeName()), List.class);
            if (type.equals(v.getType()) || typeNameList.contains(type)) {
                //变量类型
                visualVariate.setType(type);

                //可视化变量名
                List<String> typeName = null;
                if (v.getTypeName() != null) {
                    typeName = JSON.toJavaObject(JSON.parseArray(v.getTypeName()), List.class);
                }
                visualVariate.setTypeName(typeName);

                //可视化数据域
                List<String> data = null;
                if (v.getData() != null) {
                    data = JSON.toJavaObject(JSON.parseArray(v.getData()), List.class);
                }
                visualVariate.setData(data);

                //可视化指针域
                List<String> pointers = null;
                if (v.getPointer() != null) {
                    pointers = JSON.toJavaObject(JSON.parseArray(v.getPointer()), List.class);
                }
                visualVariate.setPointers(pointers);

                break;
            }
        }
        return visualVariate;
    }

    /**
     * 用于分析sizeName字符串并转化其JSON格式为sizeNameMap可以接受的Set格式
     * 主要作用是处理多sizeName情况，返回的set格式数据可以包含多sizeName
     *
     * @param sizeName 要分析sizeName字符串
     * @return Set格式数据结构，内部为sizeName字符串的JSON格式转化为Map格式得到的数据
     */
    private Set<Map<String, String>> analyzeSizeName(String sizeName) {
        Set<Map<String, String>> resultSet = new HashSet<>();
        if (sizeName.contains(multiSizeNameSplitter)) {
            String[] splittedSizeNames = sizeName.replace("\"", "")
                    .replace("{", "")
                    .replace("}", "")
                    .split(multiSizeNameSplitter);
            for (String s : splittedSizeNames) {
                String[] kv = s.split(":");
                if (kv.length != 2) {
                    log.error("处理特殊sizeName发生错误，错误的sizeName为 %s", sizeName);
                    continue;
                }
                String jsonStr = String.format("{\"%s\": \"%s\"}", kv[0], kv[1]);
                resultSet.add(JSON.toJavaObject(JSON.parseObject(jsonStr), Map.class));
            }
        } else {
            resultSet.add(JSON.toJavaObject(JSON.parseObject(sizeName), Map.class));
        }
        return resultSet;
    }

    /**
     * 保存可视化数据表中的所有数据域长度变量名到成员变量sizeNameMap中
     *
     * @param visualData 可视化数据表
     */
    private void storeSizeName(List<VisualData> visualData) {
        for (VisualData v : visualData) {
            if (v.getSizeName() != null) {
                sizeNameMap.put(v.getType(), analyzeSizeName(v.getSizeName()));
            }
        }
    }


    /**
     * 获取下面层数的变量信息
     *
     * @param name 要查询的变量名
     * @return 查询的变量
     * @throws IOException
     */
    public Variate getVariate(String name) throws IOException {
        addressMap = new AddressMap();
        Variate variate = new Variate<>();
        variate.setName(name);

        writer.write("whatis " + name + "\n");  //等同ptype, 打印类型 TYPE 的定义
        writer.flush();
        variate.setType(gdbReader.read(data).replace("type = ", "").trim());

        writer.write("p " + name + "\n");   //print, 打印表达式 EXP 的值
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
    private List<Variate<?>> analysis(List<String> variates) throws IOException {
        List<Variate<?>> varList = new ArrayList<>();
        //变量不为空
        if (!variates.isEmpty()) {
            //一行变量一行变量的分析
            for (String variate : variates) {
                addressMap = new AddressMap();
                Variate<?> var = new Variate<>();
                int index = variate.indexOf("=");
                //根据等号分离变量名称与值
                if (index != -1) {
                    //变量名称
                    String name = variate.substring(0, index).trim();
                    var.setName(name.trim());
                    //变量的值
                    String value = variate.substring(index + 1).trim();
                    var.setValue(value.trim());
                    //变量类型
                    //通过执行whatis获取当前这个变量的类型，注意和后面的ptype命令做区分
                    writer.write("whatis " + name + "\n");
                    writer.flush();
                    var.setType(gdbReader.read(data).replace("type = ", "").trim());
                    if (var.getType().contains("&")) {
                        var.setIsCite(1);//说明此变量是引用变量
                    }
                    //你只是获取了这个变量的名字和类型和值(有可能是具体的值，也有可能是地址)，classify是为了解析这个value为地址，解析出来之后赋值给var的innerObj
                    //如果vallue是具体的值，那classify之后是null，也就是说var的innerObj为空
                    varList.add(classify(var));//对变量分类处理
                }
            }
        }
        return varList;
    }


    /**
     * 对变量分类处理，主要分类结构体(结构体，结构体指针，结构体数组)，数组，指针
     *
     * @param var 进行分类处理的变量
     * @return 分类处理后的变量
     * @throws IOException IOException
     */
    /*
            var  name = *p
                 type = BiTNode
                 value = {data = 76 'L', lchild = 0x623230, rchild = 0x623200, mark = 0}
     */
    private Variate classify(Variate var) throws IOException {
        if (var.getIsCite() == 2) {
            //说明在第二次解析引用变量，此时要加多*。这里是为了补救引用变量解析的bug
            writer.write("ptype *" + var.getName() + "\n");
            //第3次及以上解析引用变量就正常解析便可
            var.setIsCite(var.getIsCite() + 1);
        } else {
            writer.write("ptype " + var.getName() + "\n");
        }
        if (var.getIsCite() == 1) {
            var.setIsCite(var.getIsCite() + 1);
        }
        writer.flush();
        String type = gdbReader.read(data).replace("type = ", "").trim();
        // ptype得到的type类型可能与var.getType中的不同，这种情况存在于动态多维数组指针中，需要将维度信息复制过去
        if (!type.contains("[") && var.getType().contains("[")) {
            String rawType = var.getType();
            type += rawType.substring(rawType.indexOf("["), rawType.lastIndexOf("]") + 1);
        }
        //若是简单的变量，不需要再分析innerobj是什么了
        if (!type.contains("void (")) {
            //结构体或联合体，里面再分具体是结构体？结构体指针？结构体数组？
            if (type.contains("struct") || type.contains("union")) {
                //把type用换行符切割，便于分析它是结构体or结构体指针or结构体数组
                String[] typeLines = type.split("\n");
                int lastIndex = typeLines.length - 1;

                // 结构体指针
                if (typeLines[lastIndex].contains("*")) {
                    // 判断名字中带[0]的原因是因为数组指针其本身等于其指向的第一个单位，拥有相同的地址导致第一个单位的innerObj变成数组指针的innerObj
                    // 两者没有变化则没有问题，但当第一个单位的属性发生变化时，被赋予的innerObj是未发生变化的数据，产生问题
                    // 存在循环结构或超出最大长度
                    if ((addressMap.isExist(var) && typeLines[0].contains("struct")) && !var.getName().endsWith("[0]") || addressMap.size() > 200) {
                        if (addressMap.getVariate(var.getValue()) != null) {
                            Variate cvar = (Variate) clone(addressMap.getVariate(var.getValue()));
                            if (cvar.getInnerObj() != null) {
                                if (cvar.getValue().contains("freed")) var.setValue(cvar.getValue());
                                var.setInnerObj(cvar.getInnerObj());
                            } else {
                                var.setInnerObj(cvar);
                            }
                            return var;
                        } else {
                            var.setInnerObj(null);
                        }
                    } else {
                        //把这个结构体指针的地址存到idList，来做是否循环结构的判断，后续又遇到这个地址的话，说明之前已经分析过了，不用再分析了
                        String id = var.getValue();
                        addressMap.put(id, null, var.getName());
                        //对结构体指针进行处理，主要对它的innerobj赋值
                        var = dealPointer(var);
                        addressMap.put(id, var, var.getName());
                        if (var.getInnerObj() != null) {
                            try {
                                //dealPointer之后的innerobj是一个variate，里面包含了name，type，value。但我们只要它的innerobj，所以执行下面操作。
                                if (var.getInnerObj() instanceof List) {
                                    var.setInnerObj(var.getInnerObj());
                                } else {
                                    var.setInnerObj(((Variate) var.getInnerObj()).getInnerObj());
                                }
                            } catch (ClassCastException e) {
                                StringWriter errors = new StringWriter();
                                e.printStackTrace(new PrintWriter(errors));
                                log.warn("exeInput Exception: {}", errors);
                            }
                        }
                    }
                } else if (typeLines[lastIndex].contains("[")) {//结构体数组
                    var = dealArray(var);
                } else {
                    var = dealStructOrUnion(var);//结构体变量
                }

            }
            //指针或数组
            else if (type.contains("*") || type.contains("[")) {
                //不一定有*就是指针变量的吼
                if (type.contains("*")) {
                    //数组指针(指向数组的指针)
                    if (type.contains("[")) {
                        if (type.contains("(")) { //比如Student(*)这个就是结构体指针，没有(说明是简单的数组
                            String id = var.getValue();
                            addressMap.put(id, null, var.getName());
                            var = dealPointer(var);
                            addressMap.put(id, var, var.getName());
                        } else {
                            var = dealArray(var);//指针数组
                        }
                    } else {//指针
                        if (addressMap.isExist(var)) {//循环结构
                            if (addressMap.getVariate(var.getValue()) != null) {
                                Variate cvar = (Variate) clone(addressMap.getVariate(var.getValue()));
                                if (cvar.getInnerObj() != null) {
                                    if (cvar.getValue().contains("freed")) {
                                        var.setValue(cvar.getValue());
                                    }
                                    var.setInnerObj(cvar.getInnerObj());
                                } else {
                                    var.setInnerObj(cvar);
                                }
                                return var;
                            } else {
                                var.setInnerObj(null);
                            }
                        } else {
                            String id = var.getValue();
                            addressMap.put(id, null, var.getName());
                            var = dealPointer(var);
                            addressMap.put(id, var, var.getName());
                        }
                    }
                } else {
                    var = dealArray(var);//数组
                }
            }
        }

        //变量的内存大小
        writer.write("print sizeof(" + var.getName() + ")\n");
        writer.flush();
        String capacity = gdbReader.read(data).trim();
        int index = capacity.indexOf("=");
        if (index != -1) {
            capacity = capacity.substring(index + 2);
        }
        try {
            var.setCapacity(Integer.parseInt(capacity));
        } catch (NumberFormatException e) {
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.warn("数据{}的capacity数字解析错误：{}", var.getName(), capacity);
            log.warn("Integer parse Exception: {}", errors);
            var.setCapacity(-1);
        }

        //其他变量（即简单变量）不需做特殊处理，直接返回
        return var;
    }

    /**
     * 指针类型处理
     *
     * @param pointer 需要处理的变量
     * @return pointer 处理好的指针对象，其实就是给函数参数pointer的innerobj赋值
     * @throws IOException IOException
     */
    private Variate dealPointer(Variate pointer) throws IOException {

        //空指针直接返回
        if (pointer.getValue().isEmpty() || "0x0".equals(pointer.getValue())) {
            return pointer;
        }
        //和可视化相关
        if (isFreedAddr(pointer.getValue())) {
            pointer.setValue(pointer.getValue() + "(freed)");
        }

        // 处理可视化数据结构中指针类型数据域
        boolean visualable = pointerMemberSizeAnalyze(pointer);
        //获取这个指针的值(指向对象的地址)
        if (!visualable) {
            dealPointerInnerObj(pointer);
        }
        return pointer;
    }


    /**
     * 处理可视化数据结构中指针类型数据域
     *
     * @param pointer
     * @return 该指针是否具有可视化数据域
     * @throws IOException
     */
    private boolean pointerMemberSizeAnalyze(Variate pointer) throws IOException {
        //获取这个指针的父变量的名字，以此获得包含该指针的变量的可视化信息与sizename映射
        String parentVar = pointer.getName();

        int arrowIndex = parentVar.lastIndexOf("->");
        int dotIndex = parentVar.lastIndexOf(".");
        if (dotIndex != -1 || arrowIndex != -1) {
            if (dotIndex > arrowIndex) {
                parentVar = parentVar.substring(0, dotIndex);
            } else {
                parentVar = parentVar.substring(0, arrowIndex);
            }
        }
//        int index = parentVar.indexOf("->");
//        if (index != -1) {
//            parentVar = parentVar.substring(0, index);
//        }
//        index = parentVar.indexOf(".");
//        if (index != -1) {
//            parentVar = parentVar.substring(0, index);
//        }
        //获取这个指针的type，和可视化相关
        writer.write("whatis " + parentVar + "\n");
        writer.flush();
        String parentType = gdbReader
                .read(data)
                .replace("type = ", "")
                .replace("&", "").trim();
        //判断是不是与可视化相关的类型
        boolean visualizable = false;
        if (sizeNameMap.containsKey(parentType)) {
            Set<Map<String, String>> nameMap = sizeNameMap.get(parentType);
            String memberName = pointer.getName();
            int index = memberName.lastIndexOf("->");
            if (index != -1) {
                memberName = memberName.substring(index + 2);
            }
            index = memberName.lastIndexOf(".");
            if (index != -1) {
                memberName = memberName.substring(index + 1);
            }
            memberName = memberName.replaceAll("\\d+", "");

            // 获取nameMap中type与sizeName的映射关系
            String sizeName = null;
            for (Map<String, String> map : nameMap) {
                if (map.get(memberName) != null) {
                    sizeName = map.get(memberName);
                    break;
                }
            }
            // 处理sizenamemap中对应数据结构的数据域，通过获取如长度(size)等数据，对该数据域进行二次解析
            // 如rcd->size，在获取size后对动态数组rcd进行二次解析，实现动态数组的解析
            if (sizeName != null) {
                // 用于处理数据域长度变量名中存在类似 elem:lastIndex#+1 的情况
                // 上述情况下，bias 即为 +1，添加到下面的size中
                int bias = 0;
                index = sizeName.indexOf("#");
                if (index != -1) {
                    bias = evalBias(sizeName.substring(index + 1));
                    sizeName = sizeName.substring(0, index);
                }
                // 当sizeName是类似m*n的情况时，将m与n分别保存到sizeNameList中
                // 若并非此情况，则sizeNameList长度为1，唯一元素为sizeName，方便统一处理
                String[] sizeNameList;
                if (sizeName.contains("*")) {
                    sizeNameList = sizeName.split("\\*");
                } else {
                    sizeNameList = new String[1];
                    sizeNameList[0] = sizeName;
                }
                // 将字符串的size转换成数字，并进行合法性判断与偏移处理
                List<Integer> shape = new ArrayList<>();
                for (String s : sizeNameList) {
                    //把G.vexs换成G.n 这样就可以打印出这个G有多少个顶点，然后遍历查询
                    writer.write("p " + pointer.getName().replace(memberName, s) + "\n");
                    writer.flush();
                    String value = gdbReader.read(data);
                    if (value.indexOf("=") != -1) {
                        int size = Integer.parseInt(value.substring(value.indexOf("=") + 2).trim());
                        size += bias;
                        // 添加限制，防止size因为未初始化而产生的随机数导致gdb卡在下面的for循环中
                        if (size < sizeLowerLimit || size > sizeUpperLimit) {
                            size = 0;
                        }
                        shape.add(size);
                    }
                }
                if (!shape.isEmpty()) {
                    List<Variate<?>> arr = new ArrayList<>(shape.get(0));
                    for (int i = 0; i < shape.get(0); i++) {
                        Variate<?> elem = new Variate<>();
                        // 设定名字
                        String name = pointer.getName() + "[" + i + "]";
                        elem.setName(name);
                        // 设定数值
                        writer.write("p " + name + "\n");
                        writer.flush();
                        String value = gdbReader.read(data);
                        elem.setValue(value.substring(value.indexOf("=") + 2).trim());
                        // 设定类型（在这里添加额外的矩阵数据，用于在dealArray中进行正确分析）
                        writer.write("whatis " + name + "\n");
                        writer.flush();
                        value = gdbReader.read(data).replace("type = ", "").trim();
                        for (int j = 1; j < shape.size(); j++) {
                            value += "[" + shape.get(j) + "]";
                        }
                        elem.setType(value);
                        arr.add(classify(elem));
                    }
                    pointer.setInnerObj(arr);
                    visualizable = true;
                }
            }
        }
        return visualizable;
    }

    /**
     * 分析处理指针的innerObj
     *
     * @param pointer
     * @throws IOException
     */
    private void dealPointerInnerObj(Variate pointer) throws IOException {
        //获取这个指针指向对象的地址
        String value = pointer.getValue();
        int index = -1;
        //除去无效字符，当你指向char的指针，在打印它的值的时候，会连它的内容一起打印出来，所以在特别处理。
        while ((index = value.indexOf("\\", index + 1)) != -1) {
            if (!(value.charAt(index + 1) == '\\')) {
                value = value.substring(0, index) + "\"";
                pointer.setValue(value);
            } else {
                index++;
            }
        }

        //设置这个指针的innerobj
        //指针所指向的对象
        Variate<?> ptObj = new Variate<>();
        //设置指针所指对象的名字
        String name = pointer.getName();
        //看下一下名称里面有没有.或者-> ，没有就变成*Name 说明我们要分析这个指针所指向对象的具体内容了，*是取值符号
        if (name.contains(".") || name.contains("->") || name.contains("[")) {
            ptObj.setName("*(" + name + ")");
        } else {
            ptObj.setName("*" + pointer.getName());
        }

        //这个ptobj的type应该是要赋值*(pointer.getName)的type，这里写错了，但没关系，后面都会清除无用信息
        writer.write("whatis " + ptObj.getName() + "\n");
        writer.flush();
        String type = gdbReader.read(data).replace("type = ", "").
                replace("&", "").trim();
        ptObj.setType(type);
        ptObj.setIsCite(pointer.getIsCite());
        //获取这个指针所指向对象的具体内容(例 print *p)
        writer.write("p " + ptObj.getName() + "\n");//值
        writer.flush();
        value = gdbReader.read(data).trim();

        if (!value.equals("")) {
            int start = value.indexOf("=");
            //把gdb输出的value=以及之前的去掉，只保留值$1 = {data = 0 '\000', next = 0x6051d0} 变成 {data = 0 '\000', next = 0x6051d0}
            value = value.substring(start + 2);
                /*start = value.indexOf(")");
                if(start != -1)
                    value = value.substring(start + 2);*/
            ptObj.setValue(value);
            //因为你现在的ptObj只有name*p ,值就是{data = 0 '\000', next = 0x6051d0}，type，innnerobj还没有，它本质就是一个结构体，结构体内容还没解析出来
            ptObj = classify(ptObj);//指针所指对象再进行分类处理，一直递归，直到那个变量变成简单变量
        }
        //给指针设置innerobj，到此对指针的解析就结束了。得到了这个指针的name，tye，指向对象的地址，指向对象(innerobj)
        pointer.setInnerObj(ptObj);
    }

    /**
     * 数组类型处理
     * 这个函数就是获取数组的维度，数组名
     *
     * @param var 数组变量
     * @return
     * @throws IOException IOException
     */
    private Variate<?> dealArray(Variate<?> var) throws IOException {
        //数组形状，list每个元素对应数组每一维度的长度
        List<Integer> shape = new ArrayList<>();
        String[] name = new String[]{var.getName(), "", ""};

        writer.write("ptype " + var.getName() + "\n");
        writer.flush();
        String type = gdbReader.read(data).replace("type = ", "").trim();
        // ptype得到的type类型可能与var.getType中的不同，这种情况存在于动态多维数组指针中，需要将维度信息复制过去
        if (!type.contains("[") && var.getType().contains("[")) {
            String rawType = var.getType();
            type += rawType.substring(rawType.indexOf("["), rawType.lastIndexOf("]") + 1);
        }
        //获取数组形状 比如a[5][6]这个二维数组，通过下列操作后可以把5和6添加至shape列表中
        int start, end;
        start = type.indexOf("[");
        if (start == -1) {
            return var;
        }
        type = type.replace("[", "");
        type = type.substring(start);

        while ((end = type.indexOf("]")) != -1) {//循环查找字符串，以"]"为标志获取每一维度的长度
            String size = type.substring(0, end);//获取长度
            shape.add(Integer.parseInt(size));
            type = type.replaceFirst("]", "");//每获取一维度的长度后删除其标志
            type = type.replaceFirst(size, "");
        }

        //shape就是含有5，6的列表，name就是这个数组的名字还有两个空格的数组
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

        List<Variate> nextList = new ArrayList<>();//数组变量的内容，比如这个数组对象是a[5][6]中的a[0],那a[0]的内容就是其6个元素

        String type, value;
        String varName = name[0] + name[1] + name[2];//将名称数组拼接成字符串

        //设置数组对象的名字
        array.setName(varName);
        writer.write("whatis " + varName + "\n");
        writer.flush();
        type = gdbReader.read(data).replace("type = ", "").trim();
        //设置数组对象的类型
        array.setType(type);

        //通过名称增加下一维的信息，获取下一维度的元素,比如a变成a[ ];a[0]变成a[0][]
        if (varName.contains("*") && !varName.contains("(")) {
            name = new String[]{"(" + name[0] + name[1] + name[2] + ")" + "[", "", "]"};
        } else {
            name = new String[]{name[0] + name[1] + name[2] + "[", "", "]"};//a[+" "+"]"
        }

        if (!shape.isEmpty()) {//高维度元素
            if (type.contains("*")) {
                // 若var是指针，原先else块中的指令会获得指向这个指针的指针地址，而不是这个指针本身的地址
                writer.write("p " + varName + "\n");
            } else {
                writer.write("p &" + varName + "\n");
            }
            writer.flush();
            value = gdbReader.read(data).trim();
            start = value.lastIndexOf(")");
            ////设置数组对象的value(本身的地址)，如果是最后一维a[0][5]的话，它的value就是它实际的值
            int subLength = start + 2;
            if (value.length() - 1 >= subLength) {
                value = value.substring(subLength);
            }
            array.setValue(value);
            //获取这个数组第一维的长度
            length = shape.remove(0);

            //按照它第一维的长度，一个一个的填满这个数组。比如a[5][6] 通过五次循环，一次循环得到一个a[0][6],a[1][6],.....a[4][6]
            //因为二维数组也是由好几个一维数组组成，所以递归
            //比如a[5][6]的对象里面有它的名字a，type:int[5][6],value：地址，innerobj:是一个nextList,里面有a[0]....a[5]
            for (i = 0; i < length; i++) {
                List<Integer> shapeCopy = new ArrayList<>(shape);//保存数组形状，在处理同一维度的所有元素时应保持数组形状相同
                name[1] = String.valueOf(i);
                nextList.add(getArrayElem(shape, name));//获取下一维元素，一直递归，直到数组对象是最后一维

                shape = new ArrayList<>(shapeCopy);//恢复数组形状
            }
            array.setInnerObj(nextList);
        } else {//数组对象的基本元素（最后一维）比如a[0][1]这样，a[0][1]是在getArrayElem(<6>, a[0])里面的 for (i = 0; i < length; i++) 训练里面的nextList.add(getArrayElem(null, a[0][1]));//获取下一维元素
            writer.write("p " + varName + "\n");
            writer.flush();
            value = gdbReader.read(data).trim();

            start = value.indexOf("=");
            int subLength = start + 2;
            if (value.length() - 1 >= subLength) {
                value = value.substring(subLength);
            }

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
    //其实就是给var的innerobj赋值
    private Variate dealStructOrUnion(Variate var) throws IOException {
        Variate struct = new Variate(); //结构体（联合体）对象
        List members = new ArrayList();//结构体成员对象
        int start;

        //设置结构体对象属性
        struct.setName(var.getName());
        struct.setType(var.getType());

        //打印这个结构体的地址
        //因为var中的value是{data = 0 '\000', next = 0x6051d0}，但实际value应该是指这个结构体的地址，innerobj才是它结构体的具体数据
        writer.write("p &" + struct.getName() + "\n");
        writer.flush();
        String value = gdbReader.read(data).trim();
        start = value.indexOf(") ");
        if (start != -1) {
            value = value.substring(start + 2).trim();
        }
        if (isFreedAddr(value)) {
            value += "(freed)";
        }
        struct.setValue(value);

        //解析结构体|联合体结构

        writer.write("ptype " + struct.getName() + "\n");
        writer.flush();
        List<String> elems = Arrays.asList(gdbReader.read(data).split("\n"));
        if (elems.size() == 0) {
            return struct;
        }
        //看一下这个结构体里面存了哪些种类的数据，例如elems可以为   <ElemType data,LNode *next>，知道有哪些类型才好方便给解析
        elems = elems.subList(1, elems.size() - 2);
        Stack<Character> stack = new Stack<>();
        //对<ElemType data；,LNode *next；>一行一行分析
        for (String elem : elems) {
            elem = elem.replace(";", "").trim();
            if (elem.contains("{")) {
                stack.push('{');
            }
            if (elem.contains("}")) {
                if (!stack.isEmpty()) {
                    stack.pop();
                }
                elem = elem.replace("}", "").trim();
            }
            int index = elem.indexOf(" ");
            //把ElemType data中的ElemType去掉，我们只要它的名字data
            if (index != -1) {
                elem = elem.substring(index + 1);
            }
            if (stack.isEmpty()) {
                index = elem.indexOf("[");
                if (index != -1) {
                    elem = elem.substring(0, index);
                }
                //整合一下data和p，变成p.data或者*p->data
                String memStr = (struct.getType().contains("*") || struct.getName().contains("*")) ? "->" : ".";
                // <ElemType data,LNode *next> 比如这里*next 我们只要next
                String name = (struct.getName() + memStr + elem).replace("*", "");
                Variate member = new Variate();
                member.setName(name);

                writer.write("whatis " + name + "\n");
                writer.flush();
                member.setType(gdbReader.read(data).replace("type = ", "").trim());

                writer.write("p " + name + "\n");
                writer.flush();
                value = gdbReader.read(data).trim();
                index = value.indexOf("=");
                if (index != -1) {
                    value = value.substring(index + 2).trim();
                }
                index = value.indexOf(") ");
                if (index != -1) {
                    value = value.substring(index + 2).trim();
                }
                //给结构体成员对象赋value值，如果是简单类型就直接是值，如果是指针什么的就是指向对象的地址
                member.setValue(value);
                if (!value.isEmpty()) {
                    //如果是简单类型就直接返回，如果是指针什么的，就会递归
                    member = classify(member);
                    members.add(member);
                }
            }
        }
        //设置结构体变量的值
        if (!members.isEmpty()) {
            struct.setInnerObj(members);
        }
        /*if(isSpecialStruct(struct)) {
            struct = dealSpecailStruct(struct);
            //return struct;
        }*/
        return struct;
    }


    private boolean isFreedAddr(String addr) {
        for (String freedAddr : freedAddresses) {
            if (addr.contains(freedAddr)) {
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private <T extends Serializable> T clone(T obj) {
        T cloneObj = null;
        try {
            //写入字节流
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ObjectOutputStream obs = new ObjectOutputStream(out);
            obs.writeObject(obj);
            obs.close();
            //分配内存，写入原始对象，生成新对象
            ByteArrayInputStream ios = new ByteArrayInputStream(out.toByteArray());
            ObjectInputStream ois = new ObjectInputStream(ios);
            //返回生成的新对象
            cloneObj = (T) ois.readObject();
            ois.close();
        } catch (Exception e) {
            //e.printStackTrace();
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.warn("exeInput Exception: {}", errors);
        }
        return cloneObj;
    }

    /**
     * 用于计算处理数据域长度变量名中的#号后的表达式为数字形式
     *
     * @param str 数据域长度变量名中的#号后的表达式
     * @return 表达式的数字形式
     */
    private Integer evalBias(String str) {
        if (str.length() < 1) {
            return 0;
        }
        String strNum;
        try {
            if (str.contains("+")) {
                strNum = str.substring(1);
                return Integer.parseInt(strNum);
            } else if (str.contains("-")) {
                strNum = str.substring(1);
                return -Integer.parseInt(strNum);
            }
        } catch (NumberFormatException e) {
            StringWriter errors = new StringWriter();
            e.printStackTrace(new PrintWriter(errors));
            log.warn("evalBias Exception: {}", errors);
        }

        return 0;
    }

    /**
     * 获取字符串str中ch的数量
     *
     * @param str
     * @param ch
     * @return 返回ch的个数
     */
    private int countString(String str, String ch) {
        String s = str.replace(ch, "");
        return (str.length() - s.length()) / ch.length();
    }

    @Override
    public String toString() {
        return "AnalLocal{" +
                "data=" + data +
                ", reader=" + reader +
                ", writer=" + writer +
                ", addressMap=" + addressMap +
                ", addressMapNew=" + addressMapNew +
                ", allocAddressMap=" + allocAddressMap +
                ", structNum=" + structNum +
                ", gdbReader=" + gdbReader +
                ", sizeNameMap=" + sizeNameMap +
                ", freedAddresses=" + freedAddresses +
                '}';
    }
}
