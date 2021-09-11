package com.anyview.gdb.service;

import com.anyview.entity.VisualRelationship;
import com.anyview.entity.VisualType;
import com.anyview.gdb.dto.*;
import com.anyview.gdb.dto.dataProcessing.Data;

import java.util.List;
import java.util.Map;

public interface CodeServiceHttp {
    
    public void setRandom(long randomSeed, Map<String, String> errorOrder);

    
    public String compile(CompileFormat compileFormat, String econtent, Long userId);

    
    public String compile(CompileFormat compileFormat,Long userId);

    
    public void interruptCompile();


    
    public Data runGroup(RunFormat runFormat, Long userId);


    
    public void interruptRun(Long userId);


    /*
     * @Description:  开启调试
     * @param debugFormat
     * @return: Data
     */
    
    public Data startDebug(DebugFormat debugFormat, List<VisualType> visualTypes, List<VisualRelationship> visualRelationships, List<String> watchPoints, Long userId);


    
    public Data nextStep(String cmd,Long userId);

    
    public Data quitDebug(Long userId);


    
    public Data exeInput(String inputStr,Long userId);


    
    public void interruptInput(Long userId);


    
    public SocketMsg changeBp(ChangeBpOrWpFormat changeBpOrWpFormat, Long userId);


    
    public SocketMsg<Map<String, Object>> setWatchPoint(ChangeBpOrWpFormat changeBpOrWpFormat,Long userId);


    
    public SocketMsg getFollowVariate(String name);


    
    public Map<String, String> handleErrorOrder(String order, String action, Map<String, String> errorOrder,Long userId);


    
    public void setRandom(Data data);

    Boolean releaseGdb(Long id);
}
