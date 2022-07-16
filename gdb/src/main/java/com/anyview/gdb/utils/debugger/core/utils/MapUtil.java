package com.anyview.gdb.utils.debugger.core.utils;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

/**
 * @Author: permission
 * @Description:
 * @Date: Create in 22:22 2019/9/10
 * @Modified By:
 */
public class MapUtil {


    public static Map<String, Object> obj2Map(Object obj, String... list) {
        /**
         *  @Author: permission
         *  @Description: 入参：需要转化为map的实体类，和类中需要传回给前端的属性；返回值：一个<属性，属性值>map
         *  @Date: 2019/9/10 22:25
         *  @Param [obj, list]
         *  @Return: java.util.Map<java.lang.String,java.lang.String>
        */
        Map<String, Object> map = new HashMap<>();
        // 获取对象对应类中的所有属性域（比如public，protect，privated等等）
        Field[] fields = obj.getClass().getDeclaredFields();
        for (Field field : fields) {
            String varName = field.getName();
            try {
                // 获取原来的访问控制权限
                boolean accessFlag = field.isAccessible();
                // 修改访问控制权限
                field.setAccessible(true);
                // 获取在对象f中属性fields[i]对应的对象中的变量
                Object o = field.get(obj);
                if (o != null) {
                    /* 作用：全部属性放入map中   */
                    if (list.length == 0) {
                        map.put(varName, o);
                    } else {
                        /* 作用：将需要的属性放入map中   */
                        for (String attr : list) {
                            if (attr.toLowerCase().equals(varName.toLowerCase()))
                                map.put(varName, o);
                        }
                    }
                }
                field.setAccessible(accessFlag);// 恢复访问控制权限,如果不改变访问权限，会有什么影响吗？
            } catch (IllegalArgumentException | IllegalAccessException ex) {
                ex.printStackTrace();
            }
        }
        return map;
    }
}
