package com.anyview.scheme.service;
import com.anyview.dto.ResultDto;

import com.anyview.entity.Visualization;
import com.anyview.service.BaseService;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public interface VisualizationService extends BaseService<Integer, Visualization> {


    /**
     * 获取数据库中有的语言类型
     * @return
     */
    Map<Integer,Object> getAllLanguage();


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
     * 改变数据的格式输出到前端
     * @param visualization
     * @return
     */
    void changeJsonFormat(Visualization visualization);


}