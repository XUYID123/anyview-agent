package com.anyview.scheme.controller;

import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.scheme.model.dto.KnowledgePointRelationDto;
import com.anyview.scheme.model.map.KnowledgePointMapDto;
import com.anyview.scheme.service.*;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import javax.validation.constraints.NotNull;
import java.util.*;

/**
 * 知识点管理
 * @author fzw
 * @date 2021-9-24 22:04
 */
@RestController
@RequestMapping("/knowledgePoint")
public class KnowledgePointController {

    @Autowired
    private SystemCourseService systemCourseService;
    @Autowired
    private KnowledgePointService knowledgePointService;
    @Autowired
    private ChapterService chapterService;


    /**
     * 分页查询知识点集合
     */
    @GetMapping("/list")
    public ResultDto<PageInfo<SystemCourse>> list(AnyviewPageable pageable,String sortPropertyName, String sortRule){
        Map<String,Object> map = new HashMap<>(2);
        map.put("sortPropertyName", sortPropertyName);
        map.put("sortRule", sortRule);
        pageable.setParams(map);
        return ResultDto.buildSuccessData(systemCourseService.findByPage(pageable));
    }


    /**
     * 分页查询知识点
     * @param pageable 前端传递如下
     * pageNumber
     * pageSize
     * 以下属性可选
     * @param id: 知识点集合id
     * @param name: 知识点名称
     * @param number: 知识点编号模糊查询
     * @param sectionId: 知识点所属的节id
     * @param chapterId: 知识点所属的节id
     * @param chapterName: 章名称的模糊查询
     * @param sectionName: 节名称的模糊查询
     * @param sortPropertyName: 用于排序的列名
     * @param sortRule: 排序规则
     *
     */
    @RequestMapping("/search")
    public ResultDto<PageInfo<KnowledgePoint>> search(
            @NotNull(message = "请选择分页数据") AnyviewPageable pageable,
            String name,
            String number,
            String sectionId,
            String chapterId,
            String chapterName,
            String sectionName,
            String sortPropertyName,
            String sortRule,
            Long  id) {
        HashMap<String,Object> map = new HashMap<>(9);

        map.put("name",name);
        map.put("systemCourseId",id);
        map.put("number", number);
        map.put("sectionId", sectionId);
        map.put("chapterName", chapterName);
        map.put("chapterId", chapterId);
        map.put("sectionName", sectionName);
        map.put("sortPropertyName", sortPropertyName);
        map.put("sortRule", sortRule);
        pageable.setParams(map);
        return ResultDto.buildSuccessData(knowledgePointService.findByPage(pageable));
    }


    /**
     * 添加或修改知识点集合
     * @param  file 用户传递的知识点集合相关xlsx文件
     * @param systemCourse 该知识点集合，需要传递参数如下
     */
    @PostMapping("/operate")
    public ResultDto updateOrInsert(MultipartFile file,SystemCourse systemCourse){
        return systemCourseService.updateOrInsert(systemCourse,file);
    }


    /**
     * 删除知识点集合（并删除知识点集合内所有知识点）
     */
    @DeleteMapping("/operate")
    public ResultDto delete(Long[] systemCourseIds){
        if (systemCourseIds == null) {
            throw new RuntimeException("请选择删除记录");
        } else {
            return ResultDto.buildSuccessMessage(systemCourseService.delete(systemCourseIds));
        }
    }


    /**
     * 获取知识点集合下所有知识点
     * todo:这里应该传递systemCourse回去较为妥当
     */
    @GetMapping("/list/{systemCourseId}")
    public ResultDto getKnowledgePointMap(@PathVariable("systemCourseId") long systemCourseId) {
        HashMap<String, Object> map = new HashMap<>(1);
        //获取集合下的所有章节
        List<Chapter> chapterList = chapterService.findBySystemCourseId(systemCourseId);
        map.put("chapterList", chapterList);
        return ResultDto.buildSuccessData(map);
    }


    /**
     * 删除某些小知识点
     */
    @DeleteMapping("/deleteKnowledgePoint")
    public ResultDto deleteKnowledgePoint(@NotNull(message = "请选择删除记录") Long[] ids){
        String msg = knowledgePointService.deletes(ids);
        return ResultDto.buildSuccessMessage(msg);
    }

    /**
     * 获取知识点树
     */
    @GetMapping("/tree/list")
    public ResultDto<List<Map<String,Object>>> getKnowledgeTree() {
        return ResultDto.buildSuccessData(knowledgePointService.getKnowledgePointTree());
    }

    /**
     * 根据id列表获取知识点
     */
    @GetMapping("/listByIds")
    public ResultDto<List<KnowledgePoint>> listKnowledgePoints(@RequestParam("ids") Long[] ids) {
        List<KnowledgePoint> knowledgePoints = new LinkedList<>();
        for (Long id : ids) {
            knowledgePoints.add(knowledgePointService.find(id));
        }
        return ResultDto.buildSuccessData(knowledgePoints);
    }

    /**
     * 获取知识点所有的先修和后修知识点
     */
    @GetMapping("/getRelation/{id}")
    public ResultDto<KnowledgePointRelationDto> getRelationKnowledgePoint(@PathVariable("id")Long knowledgePointId) {
        KnowledgePointRelationDto knowledgePointRelationDto = knowledgePointService.getRelationKnowledgePoint(knowledgePointId);
        return ResultDto.buildSuccessData(knowledgePointRelationDto);
    }

    /**
     * 更新先修
     */
    @PostMapping("/updateBeforeLearn")
    public ResultDto<String> updateBeforeLearn(Long id, Long oldBeforeLearnId, Long newBeforeLearnId) {
        String message = knowledgePointService.updateBeforeLearn(id, oldBeforeLearnId, newBeforeLearnId);
        return ResultDto.buildSuccessData(message);
    }

    /**
     * 更新后修
     */
    @PostMapping("/updateAfterLearn")
    public ResultDto<String> updateAfterLearn(Long id, Long oldAfterLearnId, Long newAfterLearnId) {
        String message = knowledgePointService.updateAfterLearn(id, oldAfterLearnId, newAfterLearnId);
        return ResultDto.buildSuccessData(message);
    }

    /**
     * 删除一个先修关系
     */
    @DeleteMapping("/deleteBeforeLearn")
    public ResultDto<String> deleteBeforeLearn(Long id,
                                               Long beforeLearnId) {
        String message = knowledgePointService.deleteRelation(beforeLearnId, id);
        return ResultDto.buildSuccessData(message);
    }

    /**
     * 删除一个后修关系
     */
    @DeleteMapping("/deleteAfterLearn")
    public ResultDto<String> deleteAfterLearn(Long id,
                                              Long afterLearnId) {
        String message = knowledgePointService.deleteRelation(id, afterLearnId);
        return ResultDto.buildSuccessData(message);
    }

    /**
     * 添加多个知识点先修关系
     */
    @PostMapping("/insertBeforeLearn")
    public ResultDto<String> insertBeforeLearn(Long id,
                                               Long[] beforeLearnIds){
        String message = knowledgePointService.insertBeforeLearn(id, Arrays.asList(beforeLearnIds));
        return ResultDto.buildSuccessData(message);
    }

    /**
     * 添加多个知识点后修关系
     */
    @PostMapping("/insertAfterLearn")
    public ResultDto<String> insertAfterLearn(Long id,
                                              Long[] afterLearnIds) {
        String message = knowledgePointService.insertAfterLearn(id, Arrays.asList(afterLearnIds));
        return ResultDto.buildSuccessData(message);
    }

    /**
     * 根据系统知识点集合id来获取知识点地图
     */
    @GetMapping("/getMap")
    public ResultDto<KnowledgePointMapDto> getKnowledgePointMapBySystemCourseId(Long[] systemCourseIds) {
        KnowledgePointMapDto knowledgePointMapDto = knowledgePointService.getKnowledgePointMapBySystemCourseIds(Arrays.asList(systemCourseIds));
        return ResultDto.buildSuccessData(knowledgePointMapDto);
    }

}
