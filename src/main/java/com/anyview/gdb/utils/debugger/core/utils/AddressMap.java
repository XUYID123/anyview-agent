package com.anyview.gdb.utils.debugger.core.utils;

import lombok.extern.slf4j.Slf4j;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Variate;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;

/**
 * @author ShallCanyon
 * @Date 2021/11/26
 * @Description 用于替代AnalLocal中的idList变量的类
 *              原本idList中存在保存的key不干净的问题，导致同样的地址因为key的不同而被保存
 *              示例：idList同时保存: (HLink) 0x616fd0 和 0x616fd0
 */

class PointerSets {
    Variate variate;
    LinkedList<String> ptrNameList;
}

@Slf4j
public class AddressMap<Variate>{
    private Map<String, PointerSets> addressMap;

    public AddressMap() {
        addressMap = new HashMap<>();
    }



    public Variate get(String key) {
        return addressMap.get(getCleanAddress(key)).variate;
    }

    public void put(String key, com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Variate value) {
        key = getCleanAddress(key);
        //代表null的0x0地址原则上不应保存其信息
        if(!"0x0".equals(key)) {
            String ptrName = cutVariateName(value.getName());
            addressMap.put(key, value);
        }
    }

    private String getCleanAddress(String str) {
        int index = str.indexOf("0x");
        if(index != -1)
            str = str.substring(index);
        return str;
    }

    public int size() {
        return addressMap.size();
    }

    public boolean containsKey(String key) {
        return addressMap.containsKey(getCleanAddress(key));
    }

    public void clear() {
        addressMap.clear();
    }

    public boolean replace(String key, Variate oldValue, Variate newValue) {
        return addressMap.replace(getCleanAddress(key), oldValue, newValue);
    }

    public boolean isEmpty() {
        return addressMap.isEmpty();
    }

    /**
     *
     * @param name
     * @return
     */
    String cutVariateName(String name) {
        String baseName = "";
        String ptrName = "";
        name = name.replace("(", "");
        name = name.replace(")", "");

        int index = name.indexOf("->");
        if(index != -1) {
            baseName = name.substring(0, index);
        } else {
            baseName = name;
        }

        index = name.lastIndexOf("->");
        if(index != -1) {
            ptrName = name.substring(index + 2);
        }
        if("".equals(baseName)) {
            return null;
        } else if("".equals(ptrName)) {
            return baseName;
        }
        return baseName + ":" + ptrName;
    }
}
