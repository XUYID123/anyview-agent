package com.anyview.scheme.controller;

import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.entity.VisualType;
import com.anyview.scheme.service.VisualTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * @author linjiarui
 * @description:  可视化管理中的可视化方法管理
 * @create:
 */
@RestController
@RequestMapping("/visual-type")
public class VisualTypeController {
    @Autowired
    VisualTypeService visualTypeService;
    /**
     * 分页查询
     *
     * @param pageable sortRule name
     * @return
     */
    @GetMapping("/list")
    public ResultDto list(AnyviewPageable pageable,
                          String sortRule,
                          String name
    ){
        Map<String,Object> map=new HashMap<>();
        map.put("sortRule",sortRule);
        map.put("name",name);
        pageable.setParams(map);
        return ResultDto.buildSuccessData(visualTypeService.findByPage(pageable));
    }
    /**
     * 添加或者修改前先校验,id或name是否已经存在（前端校验值是否改变再请求）
     *
     * @param id,name
     * @return
     */
    @GetMapping("/check")
    public ResultDto checkVisualTypeById(String id,
                                         String name
    ) {
       HashMap<String,Object> map = new HashMap<>();
       map.put("id",id);
       map.put("name",name);
       return visualTypeService.findList(map).size() > 0 ? ResultDto.buildSuccessData(true) : ResultDto.buildSuccessData(false);
    }

    /**
     * 添加
     *
     * @param visualType
     * @return
     */
    @PostMapping("/operate")
    public ResultDto save(VisualType visualType) {
       return  visualTypeService.insert(visualType) > 0 ? ResultDto.buildSuccessMessage("添加成功") : ResultDto.buildSimpleErrorMessage("添加失败");
    }
    /**
     * 获取修改内容
     *
     * @param id
     * @return
     */
    @GetMapping("/operate")
    public ResultDto edit(String id) {
        return ResultDto.buildSuccessData(visualTypeService.find("id",id));
    }

    /**
     * 修改
     *
     * @param visualType  originalId
     * @return
     */
    @PutMapping("/operate")
    public ResultDto update(VisualType visualType, String originalId) {
        //修改前先判断是否已经被引用，已被引用的不允许修改（原系统bug）。
        if(visualTypeService.check(originalId) > 0){
            return ResultDto.buildSuccessMessage(originalId + " 被引用，禁止修改");
        }
        return visualTypeService.update(visualType, originalId) > 0 ? ResultDto.buildSuccessMessage("修改成功"):ResultDto.buildSimpleErrorMessage("修改失败");
    }

    /**
     * 根据id删除
     * @param ids
     * @return
     */
    @DeleteMapping("/operate")
    public ResultDto delete(String[] ids) {
        if (ids == null) {
            return ResultDto.buildSimpleErrorMessage("请选择删除的内容");
        }
        StringBuilder message = new StringBuilder();
        for(String id:ids) {
            if (visualTypeService.delete(id) == 0){
                message.append(id+" ");
            }
        }
        if(message.length()>0){
            message.append(" 正在被使用中，无法删除！");
            return ResultDto.buildSimpleErrorMessage(message.toString());
        }
      return ResultDto.buildSuccessMessage("全部删除成功");
    }
}
