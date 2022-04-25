package com.anyview.gdb.utils.debugger.core.utils;

import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Variate;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;

/**
 * @author ShallCanyon
 * @Date 2021/11/26
 * @update 2022/4/24
 * @Description 用于替代AnalLocal中的idList变量的类
 *              原本idList中存在保存的key不干净的问题，导致同样的地址因为key的不同而被保存
 *              示例：idList同时保存: (HLink) 0x616fd0 和 0x616fd0
 */

/**
 * 保存变量与指向该变量的指针名链表
 */
class PointerSets {
    Variate variate;
    LinkedList<String> ptrNameList;
}

@Slf4j
public class AddressMap{
    private Map<String, PointerSets> addressMap;

    public AddressMap() {
        addressMap = new HashMap<>();
    }

    /**
     * 查询addressMap中是否有变量当前指针的存储
     * @param variate 查询的变量
     * @return 若有该变量同时有该变量的指针，返回true；其他返回false
     */
    public boolean isExist(Variate variate) {
        if(variate != null && !"0x0".equals(variate.getValue()) && addressMap.get(variate.getValue()) != null) {
            // 是否有指针名
            LinkedList<String> ptrList = addressMap.get(variate.getValue()).ptrNameList;
            String ptrName = cutVariateName(variate.getName());
            if(ptrName != null) {
                for (String ptr : ptrList) {
                    if (ptrName.equals(ptr)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public Variate getVariate(String address) {
        return addressMap.get(getCleanAddress(address)).variate;
    }

    /**
     * 将指针地址与指针指向的变量及指针名写入addressMap中
     * 其中variate参数可为null，用做dealPointer前的预填入操作，防止循环结构无限循环
     * @param address 指针地址
     * @param variate 指针指向的变量，可输入null
     * @param name 指针名，以var.getName()输入
     */
    public void put(String address, Variate variate, String name) {
        address = getCleanAddress(address);
        //代表null的0x0地址原则上不应保存其信息
        if (!"0x0".equals(address)) {
            String ptrName = cutVariateName(name);
            if (ptrName != null) {
                // 查询是否有该地址且该地址对应变量不为null
                if (addressMap.containsKey(address) && addressMap.get(address) != null) {
                    // 这里的赋值必须先执行，否则第二次带变量的put操作时，会因为已有指针而无法执行赋值，导致解析完成的变量得不到保存
                    addressMap.get(address).variate = variate;
                    // 遍历该指针链表，如有重复直接返回
                    LinkedList<String> ptrList = addressMap.get(address).ptrNameList;
                    for (String ptr : ptrList) {
                        if (ptr.equals(ptrName)) {
                            return;
                        }
                    }
                    // 未有重复则插入该ptrName
                    ptrList.addLast(ptrName);
                } else {
                    // 没有该地址或该地址对应变量为null，新建PointerSets并加入addressMap
                    PointerSets ptrSet = new PointerSets();
                    ptrSet.variate = variate;
                    ptrSet.ptrNameList = new LinkedList<>();
                    ptrSet.ptrNameList.add(ptrName);
                    addressMap.put(address, ptrSet);
                }
            } else {
                log.warn("(AddressMap)地址{}获取其指针名{}为空", address, name);
            }

        }
    }

    private String getCleanAddress(String address) {
        int index = address.indexOf("0x");
        if(index != -1) {
            // 有些地址后会带<>的内容，用空格分隔去除
            int pos = address.indexOf(" ");
            if(pos != -1 && pos > index) {
                address = address.substring(index, pos);
            } else {
                address = address.substring(index);
            }
        }
        return address;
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
    /*
    public boolean replace(String address, Variate oldValue, Variate newValue) {
        return addressMap.replace(getCleanAddress(address), oldValue, newValue);
    }
    */
    public boolean isEmpty() {
        return addressMap.isEmpty();
    }

    /**
     * 切割指针的变量名，例如从((List->next)->next)->next 改为 List:next
     * @param name 变量名，从variate.getName()获取
     * @return 切割完成的字符串
     */
    private String cutVariateName(String name) {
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
