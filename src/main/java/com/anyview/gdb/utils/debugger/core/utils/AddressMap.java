package com.anyview.gdb.utils.debugger.core.utils;

import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;

/**
 * @author ShallCanyon
 * @Date 2021/11/26
 * @Description 用于替代AnalLocal中的idList变量的类
 *              原本idList中存在保存的key不干净的问题，导致同样的地址因为key的不同而被保存
 *              示例：idList同时保存: (HLink) 0x616fd0 和 0x616fd0
 * @param <V> 键值对当中“值”的类型，键默认为字符串
 */
@Slf4j
public class AddressMap<V>{
    private Map<String, V> addressMap;

    public AddressMap() {
        addressMap = new HashMap<>();
    }

    public V get(String key) {
        return addressMap.get(getCleanAddress(key));
    }

    public void put(String key, V value) {
        key = getCleanAddress(key);
        if(!key.equals("0x0"))  //代表null的0x0地址原则上不应保存其信息
            addressMap.put(key, value);
        else
            log.warn("(gdb.utils.AddressMap)错误地尝试将地址0x0写入addressMap\n");
    }

    private String getCleanAddress(String str) {
        /*int index = str.indexOf("=");
        if(index != -1)
            str = str.substring(index + 2);
        index = str.indexOf(")");
        if(index != -1)
            str = str.substring(index + 2);*/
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

    public boolean replace(String key, V oldValue, V newValue) {
        return addressMap.replace(getCleanAddress(key), oldValue, newValue);
    }

    public boolean isEmpty() {
        return addressMap.isEmpty();
    }
}
