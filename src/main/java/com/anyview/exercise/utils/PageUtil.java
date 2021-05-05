package com.anyview.exercise.utils;

import com.anyview.dto.AnyviewPageInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * 分页工具类
 * 解决作业模块需要先拿到数据再进行分页的问题
 * @author xql
 * @date 2020/12/20
 */
public abstract class PageUtil {

    /**
     * 将list分页
     * @param list 需要分页的对象
     * @param pageNumber 页码
     * @param pageSize 每页大小
     * @param <T> 列表的类型
     * @return AnyviewPageInfo
     */
    public static <T> AnyviewPageInfo<T> toPage(List<T> list, Integer pageNumber, Integer pageSize) {
        if (list == null) {
            list = new ArrayList<>();
        }
        int total = list.size();
        // 是否分页
        if (total > 0 && pageNumber != null && pageNumber > 0 && pageSize != null && pageSize > 0) {
            List<T> page;
            // 首行在列表的索引
            Integer startIndex = getStartIndex(total, pageNumber, pageSize);
            // 末行在列表的索引
            Integer endIndex = getEndIndex(total, startIndex, pageSize);
            if (endIndex == null) {
                return null;
            }
            if (startIndex == 0 && endIndex == total - 1) {
                // 不用截取
                page = list;
            } else {
                // 截取
                page = list.subList(startIndex, endIndex + 1);
            }
            AnyviewPageInfo<T> pageInfo = new AnyviewPageInfo<>(page);
            pageInfo.setTotal(total);
            return pageInfo;
        } else {
            AnyviewPageInfo<T> pageInfo = new AnyviewPageInfo<>(list);
            pageInfo.setTotal(total);
            return pageInfo;
        }
    }

    /**
     * 分页第一行在集合里的索引
     * @param total 列表总数
     * @param pageNumber 页码
     * @param pageSize 每页大小
     * @return null：分页超出总数  数字：索引
     */
    private static Integer getStartIndex(Integer total, Integer pageNumber, Integer pageSize) {
        int startIndex = (pageNumber - 1) * pageSize;
        return startIndex >= total ? null : startIndex;
    }

    /**
     * 分页最后一行在集合里的索引
     * @param total 列表总数
     * @param startIndex 列表的开始索引
     * @param pageSize 分页大小
     * @return null：开始行索引为null  数字：索引
     */
    private static Integer getEndIndex(Integer total, Integer startIndex, Integer pageSize) {
        if (startIndex == null) {
            return null;
        }
        int endIndex = startIndex + pageSize - 1;
        return endIndex >= total ? total-1 : endIndex;
    }
}
