package com.anyview.gdb.service;

import com.anyview.gdb.dto.*;
import com.anyview.gdb.dto.dataProcessing.Data;
import com.anyview.entity.VisualRelationship;
import com.anyview.entity.VisualType;

import java.util.List;
import java.util.Map;
/**
 * @author jingshanccc
 * @description:
 * @create: 2019-03-19 15:06
 */
public interface CodeService {

    String compile(CompileFormat compileFormat, String econtent,String username);

    String compile(CompileFormat compileFormat,String username);

    void interruptCompile();

    Data runGroup(RunFormat runFormat);

    void interruptRun();

    Data startDebug(DebugFormat debugFormat, List<VisualType> visualTypes, List<VisualRelationship> visualRelationships, List<String> watchPoints);

    Data nextStep(String cmd);

    Data quitDebug();

    SocketMsg changeBp(ChangeBpOrWpFormat changeBpOrWpFormat);

    SocketMsg<Map<String, Object>> setWatchPoint(ChangeBpOrWpFormat changeBpOrWpFormat);

    SocketMsg getFollowVariate(String name);

    void setRandom(long randomSeed, Map<String, String> errorOrder);

    void setRandom(Data data);

    Map<String, String> handleErrorOrder(String order, String action, Map<String, String> errorOrder);

    Data exeInput(String inputStr);

    void interruptInput();




}
