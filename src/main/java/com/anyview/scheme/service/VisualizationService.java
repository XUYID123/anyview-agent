package com.anyview.scheme.service;
import com.anyview.dto.ResultDto;

import com.anyview.entity.Visualization;
import com.anyview.service.BaseService;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface VisualizationService extends BaseService<Integer, Visualization> {


    /**
     * 获取数据库中有的语言类型
     * @return
     */
    List<Integer> getAllLanguage();


    /**
     * 批量导入
     * @param file
     * @return
     */
    ResultDto bulkImport(MultipartFile file) throws IOException;


    /**
     * 改变数据的格式使得gdb能够正常使用
     * @return
     */
    Visualization changeFormat(Visualization visualization);


    /**
     * 添加数据到gdb_table中
     * @param visualization
     * @return
     */
    Long insertToGDB(Visualization visualization);


    /**
     * 修改gdb_table的数据
     * @param visualization
     * @return
     */
    Long updateToGDB(Visualization visualization);


    /**
     * 删除gdb_table的数据
     * @param id
     * @return
     */
    Long deleteToGDB(Integer id);



}