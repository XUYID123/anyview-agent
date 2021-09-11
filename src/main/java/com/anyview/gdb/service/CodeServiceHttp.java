package com.anyview.gdb.service;

import com.alibaba.fastjson.JSON;
import com.anyview.entity.VisualRelationship;
import com.anyview.entity.VisualType;
import com.anyview.gdb.dto.*;
import com.anyview.gdb.dto.dataProcessing.AnalLocal;
import com.anyview.gdb.dto.dataProcessing.Data;
import com.anyview.gdb.enums.SocketMsgEnum;
import com.anyview.gdb.utils.Gdb;
import com.anyview.gdb.utils.XMLUtil;
import org.dom4j.DocumentException;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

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
