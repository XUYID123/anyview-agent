package com.anyview.scheme.controller;


import com.anyview.dto.AnyviewPageable;
import com.anyview.dto.ResultDto;
import com.anyview.entity.*;
import com.anyview.scheme.service.*;
import com.anyview.scheme.utils.KpExcelUtil;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @author ljr
 * @description:  知识点管理
 * @create:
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

    @Autowired
    private SectionService sectionService;

    @Autowired
    private QuestionAndKnowledgePointService questionAndKnowledgePointService;

    /**
     * 分页查询
     *
     * @param pageable
     * @return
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
     * 知识点模糊查询&&点击知识点集合名字获取所有知识点
     *
     * @param name
     * @return
     */
    @RequestMapping("/search")
    public ResultDto<PageInfo<KnowledgePoint>> search(String name,Long id,Integer pageNumber,Integer pageSize) {
        HashMap<String,Object> map = new HashMap<>(2);
        map.put("name",name);
        map.put("id",id);
        AnyviewPageable pageable = new AnyviewPageable();
        pageable.setPageNumber(pageNumber);
        pageable.setPageSize(pageSize);
        pageable.setParams(map);
        return ResultDto.buildSuccessData(knowledgePointService.findListLikeName(pageable));
    }
    /**
     * 添加或修改知识点集合
     *
     * @param  file
     * @param systemCourse
     * @return
     */
    @PostMapping("/operate")
    public ResultDto addOrEdit(MultipartFile file,SystemCourse systemCourse){
       HashMap<String,String> map=null;
        try {
           map= systemCourseService.addOrEdit(systemCourse, file);
        }catch(Exception e){
            e.printStackTrace();
        }
        if(map.get(KpExcelUtil.COMPLETED)!=null){  //成功更新知识点集名称并返回提示删除的知识点
            return ResultDto.buildSuccessData(map.get(KpExcelUtil.COMPLETED));
        }
        if(map.get(KpExcelUtil.FAILURE)!=null){
            return ResultDto.buildImportantErrorMessage(map.get(KpExcelUtil.FAILURE));
        }
        return null;
    }
    /**
     * 删除知识点集合（删除知识点集合内所有知识点）
     * 注意：校验知识点集合下的知识点有没有被引用。
     * @param  ids
     * @return  string
     */
    @DeleteMapping("/operate")
    public ResultDto delete(Long[] ids){
        if (ids == null) {
            return ResultDto.buildSimpleErrorMessage("请选择删除记录");
        } else {
            for (Long id : ids) {
                if(systemCourseService.check(id) > 0) {  //校验知识点集下的知识点是否被课程引用
                    return ResultDto.buildSimpleErrorMessage("该集合下知识点已经被课程关联使用，请删除完再操作");
                }
                systemCourseService.delete(id);
            }
            return ResultDto.buildSuccessMessage("删除成功");
        }
    }
    /**
     * 获取知识点集合下所有知识点
     *
     * @param   systemCourseId
     * @return  map<String,List<?>>
     */
    @GetMapping("/list/{systemCourseId}")
    public ResultDto getKnowledgePointMap(@PathVariable("systemCourseId") long systemCourseId) {
        HashMap<String, Object> map = new HashMap<>();
        List<Chapter> chapterList = chapterService.findBySystemCourseId(systemCourseId);
        for(Chapter chapter : chapterList){
            chapter.setSectionList(sectionService.findByChapterId(chapter.getId()));
        }
        map.put("chapterList",chapterList);
        return ResultDto.buildSuccessData(map);
    }

    /**
     * 删除某些小知识点
     *
     * @param   ids
     * @return  string
     */
    @DeleteMapping("/deleteKnowledgePoint")
    public ResultDto deleteKnowledgePoint(Long[] ids){

        if (ids == null) {
            return ResultDto.buildSimpleErrorMessage("请选择删除记录");
        }
        // 第一次遍历检查
        HashMap<String, Object> map = new HashMap<>();
        for (Long id : ids) {
            map.put("kid", id);
            List<QuestionAndKnowledgePoint> list = questionAndKnowledgePointService.findList(map);
            if (list != null && list.size() > 0) {   //判断是否存在题目引用了该知识点
                KnowledgePoint knowledgePoint = knowledgePointService.find(id);  //查找该知识点具体信息
                String msg = "请先删除使用了编号为" + knowledgePoint.getNumber() + "的知识点: " + knowledgePoint.getName() + " 的所有题目";
                return ResultDto.buildSimpleErrorMessage(msg);
            }
            map.clear();
        }
        List<KnowledgePoint> kpList = new ArrayList<>();
        // 第二次直接删除
        for (Long id : ids) {
            //找到对应的节id
            kpList.add(knowledgePointService.find("id", id));
            knowledgePointService.delete(id);
        }
        //校验对应节id下的是否存在知识点，不存在则删除该节
        List<Long> sectionIds = kpList.stream().map(KnowledgePoint::getSectionId).distinct().collect(Collectors.toList());
        for (Long id : sectionIds) {
            if (sectionService.findKpById(id).size() == 0) {
                sectionService.delete(id);
            }
        }
        //校验对应章名下是否存在节，不存在则删除该章
        List<String> chapterNames = kpList.stream().map(KnowledgePoint::getChapterName).distinct().collect(Collectors.toList());
        for (String name : chapterNames) {
            if (chapterService.findByName(name).size() == 0) {
                chapterService.deleteByName(name);
            }
        }
        return ResultDto.buildSuccessMessage("删除成功");
    }

    /**
     * 获取知识点树
     * @return
     */
    @GetMapping("/tree/list")
    public ResultDto<List<Map<String,Object>>> getKnowledgeTree() {
        return ResultDto.buildSuccessData(knowledgePointService.getKnowledgePointTree());
    }

    /**
     * 根据id列表获取知识点
     * @param ids
     * @return
     */
    @GetMapping("/listByIds")
    public ResultDto<List<KnowledgePoint>> listKnowledgePoints(@RequestParam("ids") Long[] ids) {
        List<KnowledgePoint> knowledgePoints = new LinkedList<>();
        for (Long id : ids) {
            knowledgePoints.add(knowledgePointService.find(id));
        }
        return ResultDto.buildSuccessData(knowledgePoints);
    }
}
