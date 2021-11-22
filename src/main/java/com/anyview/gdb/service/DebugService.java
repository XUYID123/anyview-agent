package com.anyview.gdb.service;

import com.anyview.entity.Exercise;
import com.anyview.debugger.core.dto.ChangeBpOrWpFormat;
import com.anyview.debugger.core.dto.dataProcessing.Data;
//import com.anyview.gdb.dto.dataProcessing.Data;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Map;


public interface DebugService {

    void getRandom(Exercise exercise);

    void setRandom(Data data, Exercise exercise);

    void saveRecord(Data data, Exercise exercise);

    Date getDate();

    Map<String, Object> wrapData(boolean debug, Map<String, Object> dtoMap, Data data);

    Boolean isEndedExam(Exercise exercise);

    void saveRunResult(Data data, boolean isTeacher, Exercise exercise, Map errorOrder, boolean endedExam);

    void saveBp(ChangeBpOrWpFormat changeBpOrWpFormat);
}
