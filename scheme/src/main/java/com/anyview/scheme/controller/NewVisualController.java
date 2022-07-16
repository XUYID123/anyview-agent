package com.anyview.scheme.controller;
import com.anyview.constants.CommonOperation;
import com.anyview.constants.VisualTypeEnum;
import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.entity.Visualization;
import com.anyview.scheme.service.VisualizationService;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 可视化管理
 * @author dyr
 */

@RestController
@RequestMapping("/visual")
public class  NewVisualController {

    @Autowired
    private VisualizationService visualService;


    /**
     * 获取数据库中所有的的语言类型
     * @return
     */
    @GetMapping(CommonOperation.LIST)
    public  ResultDto  languageList(){
        return ResultDto.buildSuccessData(visualService.getAllLanguage());
    }


    /**
     * 数据分页和模糊查询
     * @param pageNumber 当前页码
     * @param pageSize  每页展示的数据数量
     * @param languageId 所属语言id
     * @param sortRule 分页规则：ASC或者DESC
     * @param type  变量类型(可进行模糊查询)
     * @return
     */
    @GetMapping("/list/{languageId}")
    public ResultDto list( Integer pageNumber,
                           Integer pageSize,
                           @PathVariable Integer languageId,
                           String sortRule,
                           String type){
        if(pageNumber==null||pageSize==null||languageId==null){
            return ResultDto.buildErrorMessage("列表参数错误",false);
        }
        if(sortRule!=null&&!"ASC".equals(sortRule)&&!"DESC".equals(sortRule)){
            return ResultDto.buildErrorMessage("分页方式参数错误",false);
        }
        Map<String, Object> map = new HashMap<>();
        map.put("method",sortRule);
        map.put("type",type);
        map.put("languageId",languageId);
        AnyviewPageable anyviewPageable = new AnyviewPageable(pageNumber, pageSize, map);
        PageInfo<Visualization> visualPageInfo = visualService.findByPage(anyviewPageable);
        List<Visualization> list = visualPageInfo.getList();
        for (Visualization visualization : list) {
           visualService.changeJsonFormat(visualization);
        }
        return  ResultDto.buildSuccessData(visualPageInfo);
    }

    /**
     * 导入文件
     * @param file
     * @return
     * @throws IOException
     */
    @PostMapping(CommonOperation.IMPORT)
    public  ResultDto bulkImport(MultipartFile file) throws IOException {
        if(file.isEmpty()){
            return ResultDto.buildErrorMessage("无文件传入!",false);
        }
        return  visualService.bulkImport(file);
    }


    /**
     * 添加可视化内容
     * @param language 所属的语言
     * @param type 变量类型
     * @param typeName 可视化变量名
     * @param data 数据域
     * @param pointer 指针域
     * @param sizeName  数据域长度变量名
     * @param comment  备注
     * @return
     */
    @PostMapping(CommonOperation.OPERATE)
    public  ResultDto insert(String language,
                             String type,
                             String typeName,
                             String data,
                             String pointer,
                             String sizeName,
                             String comment){
        if(type==null||typeName==null||data==null||pointer==null){
            return ResultDto.buildErrorMessage("参数错误",false);
        }
        if(!VisualTypeEnum.languageEnum.C.getLanguage().equals(language) &&
                !VisualTypeEnum.languageEnum.Python.getLanguage().equals(language)&&
                !VisualTypeEnum.languageEnum.Java.getLanguage().equals(language)&&
                !VisualTypeEnum.languageEnum.CTwo.getLanguage().equals(language)&&
                !VisualTypeEnum.languageEnum.CThree.getLanguage().equals(language)&&
                !VisualTypeEnum.languageEnum.JavaScript.getLanguage().equals(language)){
            return ResultDto.buildErrorMessage("暂时不支持此语言类型!",false);
        }
        HashMap<String, Object> map = new HashMap<>();
        map.put("type",type);
        switch (language){
            case "C":map.put("languageId",VisualTypeEnum.languageEnum.C.getVaule());break;
            case "Java":map.put("languageId",VisualTypeEnum.languageEnum.Java.getVaule());break;
            case "Python":map.put("languageId",VisualTypeEnum.languageEnum.Python.getVaule());break;
            case "JavaScript":map.put("languageId",VisualTypeEnum.languageEnum.JavaScript.getVaule());break;
            case "C++" :map.put("languageId",VisualTypeEnum.languageEnum.CTwo.getVaule());break;
            case "C#":map.put("languageId",VisualTypeEnum.languageEnum.CThree.getVaule());break;
            default: return ResultDto.buildErrorMessage("暂时不支持此语言类型!",false);
        }
        if(visualService.find(map)!=null){
            return  ResultDto.buildImportantErrorMessage("此变量类型已存在！");
        }
        Visualization visual = null;
        if (VisualTypeEnum.languageEnum.C.getLanguage().equals(language)) {
            visual = new Visualization(VisualTypeEnum.languageEnum.C.getVaule(), type, data, pointer, sizeName, typeName, comment);
            Visualization visualization = visualService.changeFormat(visual);
            visualService.insert(visualization);
        }
         else if (VisualTypeEnum.languageEnum.Python.getLanguage().equals(language)) {
            visual = new Visualization(VisualTypeEnum.languageEnum.Python.getVaule(), type, data, pointer, sizeName, typeName, comment);
             Visualization visualization=visualService.changeFormat(visual);
            visualService.insert(visualization);
        }
         else if(VisualTypeEnum.languageEnum.Java.getLanguage().equals(language)){
            visual = new Visualization(VisualTypeEnum.languageEnum.Java.getVaule(), type, data, pointer, sizeName, typeName, comment);
            Visualization visualization=visualService.changeFormat(visual);
            visualService.insert(visualization);
        }
         else  if(VisualTypeEnum.languageEnum.CTwo.getLanguage().equals(language)){
            visual = new Visualization(VisualTypeEnum.languageEnum.CTwo.getVaule(), type, data, pointer, sizeName, typeName, comment);
            Visualization visualization=visualService.changeFormat(visual);
            visualService.insert(visualization);
        }
         else if(VisualTypeEnum.languageEnum.CThree.getLanguage().equals(language)){
            visual = new Visualization(VisualTypeEnum.languageEnum.CThree.getVaule(), type, data, pointer, sizeName, typeName, comment);
            Visualization visualization=visualService.changeFormat(visual);
            visualService.insert(visualization);
        }
         else if(VisualTypeEnum.languageEnum.JavaScript.getLanguage().equals(language)){
            visual = new Visualization(VisualTypeEnum.languageEnum.JavaScript.getVaule(), type, data, pointer, sizeName, typeName, comment);
            Visualization visualization=visualService.changeFormat(visual);
            visualService.insert(visualization);
        }

        return  ResultDto.buildSuccessMessage("添加成功!");
    }

    /**
     * 修改可视化内容
     * @param id 主键
     * @param type 变量类型
     * @param typeName 可视化变量名
     * @param data 数据域
     * @param pointer 指针域
     * @param sizeName 数据域长度变量名
     * @param comment 备注
     * @return
     */

    @PutMapping(CommonOperation.OPERATE)
    public  ResultDto update (Integer id,
                              String type,
                              String typeName,
                              String data,
                              String pointer,
                              String sizeName,
                              String comment){
        if(type==null||typeName==null||data==null||pointer==null){
            return ResultDto.buildErrorMessage("参数错误",false);
        }
        Visualization visual = new Visualization();
        visual.setId(id);
        visual.setType(type);
        visual.setTypeName(typeName);
        visual.setData(data);
        visual.setPointer(pointer);
        visual.setSizeName(sizeName);
        visual.setComment(comment);
        Visualization visualization = visualService.changeFormat(visual);
        visualService.update(visualization);
        return  ResultDto.buildSuccessMessage("修改成功!");
    }


    /**
     * 删除选中的可视化内容
     * @param ids 要删除的可视化内容的主键集合
     * @return
     */
    @DeleteMapping(CommonOperation.OPERATE)
    public  ResultDto detele(@RequestParam("ids") List<Integer> ids){
        for (Integer id : ids) {
            visualService.delete(id);
        }
        return  ResultDto.buildSuccessMessage("删除成功!");
    }

}