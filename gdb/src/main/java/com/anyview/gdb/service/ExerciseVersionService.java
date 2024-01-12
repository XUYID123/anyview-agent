package com.anyview.gdb.service;

import com.anyview.dto.ResultDto;
import com.anyview.entity.Exercise;
import com.anyview.entity.ExerciseVersion;
import com.anyview.gdb.utils.debugger.core.dto.dataProcessing.Data;

import javax.xml.transform.TransformerConfigurationException;
import java.util.List;
import java.util.Map;

/**
 * @author jingshanccc
 * @description:
 * @create: 2019-04-19 17:51
 */
public interface ExerciseVersionService {

    int insertExerciseVersion(ExerciseVersion exerciseVersion);

}
