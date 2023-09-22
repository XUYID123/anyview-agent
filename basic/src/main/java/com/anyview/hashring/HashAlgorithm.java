package com.anyview.hashring;

/**
 * 哈希算法
 * @author Makonike
 * @date 2022-10-05 16:38
 **/
public interface HashAlgorithm {
    /**
     * 根据哈希算法返回哈希值
     * @param key key
     * @return 哈希值
     */
    long hash(String key);
}
