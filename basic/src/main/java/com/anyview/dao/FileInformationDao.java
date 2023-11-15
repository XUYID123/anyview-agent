package com.anyview.dao;

import com.anyview.entity.FileInformation;
import org.apache.ibatis.annotations.Param;

/**
 * @author fzw
 * 文件信息存储的dao
 * @date 2022-02-27 9:14
 */
public interface FileInformationDao extends BaseDao<Long, FileInformation>{

    /**
     * 根据文件存储的名称来获取文件信息
     * @param realityName 文件存储在服务器上的名称
     * @return 文件信息
     */
    FileInformation findByRealityName(String realityName);

    /**
     * 根据文件存储的名称，获取文件名称
     * @param realityName ：
     * @return 文件名称
     */
    String findNameByRealityName(String realityName);

    /**
     * 根据存储在服务器中的名称删除文件信息
     * @param realityName 文件存储在服务器上的名称
     */
    void deleteByRealityName(String realityName);

    /**
     * 根据文件存储的名称来模糊获取文件信息
     * @param realityName 文件存储在服务器上的名称
     * @return 文件信息
     */
    FileInformation findByRealityNameLike(@Param("realityName") String realityName);

}
