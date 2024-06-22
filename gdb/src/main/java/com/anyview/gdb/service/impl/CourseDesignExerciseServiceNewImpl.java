package com.anyview.gdb.service.impl;

import com.anyview.dao.CourseDesignExerciseNewDao;
import com.anyview.entity.CourseDesignExercise;
import com.anyview.gdb.service.CourseDesignExerciseServiceNew;
import com.anyview.gdb.utils.debugger.core.dto.codeData.CodingFileInfo;
import com.anyview.gdb.utils.debugger.core.dto.courseDesign.CourseDesignCompileInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * @author: lintao
 * @date: 2024/5/12 11:49
 * @description:
 */
@Service
@Slf4j
public class CourseDesignExerciseServiceNewImpl implements CourseDesignExerciseServiceNew {

    @Resource
    private CourseDesignExerciseNewDao courseDesignExerciseNewDao;

    @Override
    public boolean saveCode(CourseDesignCompileInfo compileInfo) {
        List<CodingFileInfo> codeInfos = compileInfo.getCodeInfos();
        List<CourseDesignExercise> list = new ArrayList<>();
        for (CodingFileInfo codeInfo : codeInfos) {
            CourseDesignExercise courseDesignNew = new CourseDesignExercise();
            courseDesignNew.setId(codeInfo.getId().longValue());
            courseDesignNew.setCode(codeInfo.getCodeContent());
            courseDesignNew.setFileName(codeInfo.getPath());
            list.add(courseDesignNew);
        }
         courseDesignExerciseNewDao.saveCode(list);
        return true;
    }
}
