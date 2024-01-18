package com.anyview.exercise.service.impl;

import com.anyview.dao.ExerciseVersionDao;
import com.anyview.dto.ResultDto;
import com.anyview.entity.ExerciseVersion;
import com.anyview.exercise.service.ExerciseVersionService;
import com.anyview.utils.XmlUtil;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.DocumentException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author: lintao
 * @date: 2024/1/18 14:20
 * @description:
 */
@Slf4j
@Service
@Transactional // 添加事务支持，加快更新速度
public class ExerciseVersionServiceImpl implements ExerciseVersionService {

    @Resource
    private ExerciseVersionDao exerciseVersionDao;


    @Override
    public ResultDto getExerciseVersionList(Integer vid, Integer pid, Integer cid, Integer sid) {
        Map<String , Object > map = new HashMap<>();
        map.put("vid",vid);
        map.put("pid",pid);
        map.put("cid",cid);
        map.put("sid",sid);
        List<ExerciseVersion> list = exerciseVersionDao.findByParams(map);
        for (int i = 0; i < list.size(); i++) {
            ExerciseVersion exerciseVersion = list.get(i);
            String content = exerciseVersion.getContent();
            if (content==null) try {
                exerciseVersion.setContent(null);
            }catch (Exception e){
                exerciseVersion.setContent(XmlUtil.getText(content));
            }
            else exerciseVersion.setContent(XmlUtil.getText(content));
        }

        return ResultDto.buildSuccessData(list);
    }
}
