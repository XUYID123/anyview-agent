package com.anyview.scheme.controller;

import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.entity.VisualRelationship;
import com.anyview.entity.VisualType;
import com.anyview.scheme.service.VisualRelationshipService;
import com.anyview.scheme.service.VisualTypeService;
import com.anyview.scheme.utils.VisualUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author ljr
 * @description:  可视化管理
 * @create:
 */
@RestController
@RequestMapping("/visual")
public class VisualController {

    @Autowired
    VisualRelationshipService visualRelationshipService;

    @Autowired
    VisualTypeService visualTypeService;
    /**
     * 分页查询
     *
     * @param
     * @return
     */
    @GetMapping("/list")
  public ResultDto list(Integer pageNumber,
                        Integer pageSize,
                        String sortRule,
                        String sortProperty,
                        String type  //模糊查询
    ){
      Map<String,Object> map=new HashMap<>();
      map.put("sortRule",sortRule);
      map.put("sortProperty",sortProperty);
      map.put("type",type);
     return ResultDto.buildSuccessData(visualRelationshipService.findByPage(pageNumber,pageSize,map));
  }
    /**
     * 初始化可视化方法选项
     *
     * @param
     * @return
     */
    @GetMapping("/init")
    public ResultDto<List<VisualType>> init(){
        return ResultDto.buildSuccessData(visualTypeService.init());
    }
    /**
     * 添加前先校验是否重复
     *
     * @param type
     * @return
     */
    @GetMapping("/check")
    public  ResultDto checkVisualByType(String type){
        HashMap<String,Object> map = new HashMap<>();
        map.put("type",type);
        List<VisualRelationship> list = visualRelationshipService.findList(map);
        return list.size() > 0 ? ResultDto.buildSuccessData(true) : ResultDto.buildSuccessData(false);
    }
    /**
     * 添加变量类型
     *
     * @param visualRelationship
     * @return
     */
    @PostMapping("/operate")
    public ResultDto save(VisualRelationship visualRelationship,
                          MultipartFile file
    ){
        if(file != null && file.getOriginalFilename().endsWith(".xlsx")){
             HashMap<String,String> map =  visualRelationshipService.saveList(file);
             if(map.get(VisualUtil.COMPLETED) != null)
                 return ResultDto.buildSuccessMessage(map.get(VisualUtil.COMPLETED));
             else
                 return ResultDto.buildSimpleErrorMessage(map.get(VisualUtil.FAILURE));
        }
        //string-->json,涉及三个字段，data，pointer，method,sizeName
        visualRelationshipService.changeToJSNOArray(visualRelationship);
         return visualRelationshipService.insert(visualRelationship) > 0 ?  ResultDto.buildSuccessMessage("添加成功") : ResultDto.buildImportantErrorMessage("添加失败");
    }
    /**
     * 选中获取编辑数据
     *
     * @param id
     * @return
     */
    @GetMapping("/list/{id}")
    public ResultDto getVisualTypeById(@PathVariable("id") int id){
        HashMap<String,Object> map = new HashMap<>();
        map.put("id",id);
        VisualRelationship byId = visualRelationshipService.find(map);
        return ResultDto.buildSuccessData(byId);
    }
    /**
     *     编辑并保存
     */
    @PutMapping("/operate")
    public ResultDto update(VisualRelationship visualRelationship){
        //转化JSONArray格式
        visualRelationshipService.changeToJSNOArray(visualRelationship);

        return visualRelationshipService.update(visualRelationship) > 0 ? ResultDto.buildSuccessMessage("编辑成功") : ResultDto.buildSimpleErrorMessage("编辑失败");
    }
    /**
     * 删除(可以不用校验是否被引用)
     *
     * @param ids
     * @return
     */
    @DeleteMapping("/operate")
    public ResultDto deleteById(Long[] ids) {
        if (ids != null) {
            for (int i = 0; i < ids.length; i++) {
                visualRelationshipService.delete(ids[i]);
            }
            return ResultDto.buildSuccessMessage("删除成功");
        } else {
            return ResultDto.buildSimpleErrorMessage("请选择删除项");
        }

    }



}