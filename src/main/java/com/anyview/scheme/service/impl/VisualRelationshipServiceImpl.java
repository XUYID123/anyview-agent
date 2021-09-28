package com.anyview.scheme.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.anyview.dao.VisualRelationshipDao;
import com.anyview.dao.VisualTypeDao;
import com.anyview.entity.*;
import com.anyview.scheme.service.VisualRelationshipService;
import com.anyview.scheme.service.VisualTypeService;
import com.anyview.scheme.util.VisualUtil;
import com.anyview.service.impl.BaseServiceImpl;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.ManagedMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.util.*;

@Slf4j
@Service
@Transactional
public class VisualRelationshipServiceImpl extends BaseServiceImpl<Long, VisualRelationship> implements VisualRelationshipService {

    @Autowired
    VisualRelationshipDao visualRelationshipdao;

    @Autowired
    VisualTypeDao visualTypeDao;

    @Autowired
    VisualTypeService visualTypeService;

    @Override
    @PostConstruct
    public void setBaseDao() {
        this.baseDao = visualRelationshipdao;
    }

    @Override
    public PageInfo<VisualRelationship> findByPage(Integer pageNumber,Integer pageSize,Map<String,Object> map){
        PageInfo<VisualRelationship> page = super.findByPage(pageNumber, pageSize, map);
        changeType(page.getList());
        return page;
    }
    @Override
   public HashMap<String,String> saveList(MultipartFile file){
        String msg = null;
        HashMap<String,String> resultMap = new ManagedMap<>();
        resultMap.put(VisualUtil.FAILURE,null);
        resultMap.put(VisualUtil.COMPLETED,null);
        int typeSaveCount = 0,
            typeUpdateCount = 0,

            relationSaveCount = 0,
            relationUpdateCount = 0;
        VisualType vt = null;
        VisualRelationship vr = null;
        try {
            //visualType校验ID
            List<VisualType> visualTypeList = VisualUtil.getVisualTypeList(file);
            msg = examineRepeatNumberInList(visualTypeList, VisualType.class);
            if (!msg.equals(VisualUtil.COMPLETED)) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                resultMap.put(VisualUtil.FAILURE, msg);
                return resultMap;
            }
            // 保存
            for (int i = 0; i < visualTypeList.size(); ++i) {
                vt = visualTypeList.get(i);
                // 检查数据库中是否已经保存了
                VisualType visualType = visualTypeDao.find(vt.getId());
                if (visualType != null) {
                    vt.setId(visualType.getId());
                    visualTypeService.update(vt, visualType.getId());
                    typeUpdateCount++;
                } else {
                    visualTypeDao.insert(vt);
                    typeSaveCount++;
                }

            }
            vt = null;

            //visualRelationship校验type
            List<VisualRelationship> visualRelationships = VisualUtil.getVisualRelationshipList(file);
            msg = examineRepeatNumberInList(visualRelationships, VisualRelationship.class);
            if (!msg.equals(VisualUtil.COMPLETED)) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                resultMap.put(VisualUtil.FAILURE, msg);
                return resultMap;
            }
            // 保存
            for (int i = 0; i < visualRelationships.size(); ++i) {
                vr = visualRelationships.get(i);
                // 检查数据库中是否已经保存了
                List<VisualRelationship> list = visualRelationshipdao.findByType(vr.getType());
                changeToJSNOArray(vr);
                if (list.size() != 0) {
                    vr.setId(list.get(0).getId());
                    visualRelationshipdao.update(vr);
                    relationUpdateCount++;
                } else {
                    visualRelationshipdao.insert(vr);
                    relationSaveCount++;
                }
            }
            vr = null;
        }catch (Exception e){
            log.error("ERROR", e);
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            if(vt != null){
                resultMap.put(VisualUtil.FAILURE,"保存ID为:" + vt.getId()+",名称为:" + vt.getName() + "的可视化方法时出错，请检查该行数据");
                return resultMap;
            }
            if(vr !=null){
                resultMap.put(VisualUtil.FAILURE,"保存变量类型为:" + vr.getType() + "时出错，请检查该行数据");
                return resultMap;
            }
        }
        resultMap.put(VisualUtil.COMPLETED,"新增" + typeSaveCount + "可视化方法类型，更新了" + typeUpdateCount + "可视化方法类型"
                      +" 新增" + relationSaveCount + "变量类型，更新了" + relationUpdateCount + "变量类型" );
        return resultMap;
    }
    /**
     * JSON转字符串
     * @param visualRelationshipList
     * @return
     */
    private List<VisualRelationship> changeType(List<VisualRelationship> visualRelationshipList){
        for (VisualRelationship vrs:visualRelationshipList){
            //对查询到的数据域进行json-->string
            if(vrs.getData() != null){
                JSONArray jsonDatas = (JSONArray)JSONArray.parse(vrs.getData());
                StringBuilder datas = new StringBuilder();
                for(int i = 0; i < jsonDatas.size(); i++){
                    if (i == 0) {
                        datas.append(jsonDatas.getString(i));
                    } else {
                        datas.append("/"+jsonDatas.getString(i));
                    }
                }
                vrs.setData(datas.toString());
            }
            //对查询到的指针域进行json-->string
            if(vrs.getPointer() != null){
                JSONArray jsonPointers = (JSONArray)JSONArray.parse(vrs.getPointer());
                StringBuilder pointers = new StringBuilder();
                for(int p = 0; p < jsonPointers.size(); p++){
                    if (p > 0) {
                        pointers.append("/"+jsonPointers.getString(p));
                    } else {
                        pointers.append(jsonPointers.getString(p));
                    }

                }
                vrs.setPointer(pointers.toString());
            }

            /**可视化方法名*/
            if(vrs.getMethod() != null){
                //方法id-->方法名
                JSONArray methodNum = (JSONArray)JSONArray.parse(vrs.getMethod());
                StringBuilder methodName = new StringBuilder();
                HashMap<String,Object> map=new HashMap<>();
                for(int m = 0; m < methodNum.size(); m++){
                    map.put("id",methodNum.getString(m));
                    VisualType visualType =visualTypeService.find(map);
                    if(m > 0) {
                        methodName.append("；"+visualType.getName());
                    } else {
                        methodName.append(visualType.getName());
                    }
                    map.clear();
                }
                vrs.setMethodName(methodName.toString());
            }

            /** 长度 */
            if(vrs.getSizeName() !=null){
            Map<String,String> map = (Map) JSON.parse(vrs.getSizeName());
            String sizeName = "";
            for(Map.Entry<String,String> vo : map.entrySet()){
                sizeName = vo.getKey() + ":" + vo.getValue();
            }
            vrs.setSizeName(sizeName);
            }
        }
        return visualRelationshipList;
    }
    /**
     * 数组转JSON
     * @param visualRelationship
     */
    @Override
    public void changeToJSNOArray(VisualRelationship visualRelationship){
        if (visualRelationship.getData()!=null){
            String[] datas = visualRelationship.getData().split("/");
            JSONArray jsData = new JSONArray();
            for(int i = 0; i < datas.length; i++) {
                //排除多个/以及头尾/情况,isNotEmpty
                if(StringUtils.isNotBlank(datas[i])){
                    jsData.add(datas[i]);
                }
            }
            visualRelationship.setData(jsData.toJSONString());
        }
        if (visualRelationship.getPointer()!=null){
            String[] points = visualRelationship.getPointer().split("/");
            JSONArray jsPoint = new JSONArray();
            for(int p = 0; p < points.length; p++) {
                if (StringUtils.isNotBlank(points[p])) {
                    jsPoint.add(points[p]);
                }
            }
            visualRelationship.setPointer(jsPoint.toJSONString());
        }
        if (visualRelationship.getMethod()!=null){
            String[] methods = visualRelationship.getMethod().split("[,/]");
            JSONArray jsMethod = new JSONArray();
            for(int m = 0; m < methods.length; m++) {
                if(StringUtils.isNotBlank(methods[m])) {
                    jsMethod.add(methods[m]);
                }
            }
            visualRelationship.setMethod(jsMethod.toJSONString());
        }
        if(visualRelationship.getSizeName()!=null){
            String[] sizeName = visualRelationship.getSizeName().split(":");
            Map<String,String> map = new HashMap<>();
            map.put(sizeName[0],sizeName[1]);
           visualRelationship.setSizeName(JSON.toJSONString(map));
        }
    }

    /**
     *   重复校验
     */
    private String examineRepeatNumberInList(List<?> list,
                                             Class<?> clazz) {
        int len = list.size();
        if (list.size() > 1) {
            int i;
            int j;
            if (clazz == VisualType.class) {
                VisualType e1 = null;
                VisualType e2 = null;

                for (i = 0; i < len; ++i) {
                    e1 = (VisualType) list.get(i);

                    for (j = i + 1; j < len; ++j) {
                        e2 = (VisualType) list.get(j);
                        if (e1.getId().equals(e2.getId())) {
                            return "可视化方法表ID" + e1.getId() + "存在重复,请检查";
                        }
                    }
                }
            } else if (clazz == VisualRelationship.class) {
                VisualRelationship e1 = null;
                VisualRelationship e2 = null;

                for (i = 0; i < len; ++i) {
                    e1 = (VisualRelationship) list.get(i);
                    for (j = i + 1; j < len; ++j) {
                        e2 = (VisualRelationship) list.get(j);
                        if (e1.getType().equals(e2.getType())) {
                            return "变量类型与可视化方法关联表中type：" + e1.getType() + "存在重复,请检查";
                        }
                    }
                }
            }
        }

        return VisualUtil.COMPLETED;
    }


}

