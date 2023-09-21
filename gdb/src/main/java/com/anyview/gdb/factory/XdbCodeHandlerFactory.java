package com.anyview.gdb.factory;

import com.anyview.dto.CurrentUserInfo;
import com.anyview.gdb.utils.debugger.GDB.GdbCodeHandler;
import com.anyview.gdb.utils.debugger.GDB.GdbLabCodeHandler;
import com.anyview.gdb.utils.debugger.PDB.PdbCodeHandler;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.enums.LanguageEnum;

import java.util.Objects;

import static com.anyview.gdb.utils.GdbApplicationHelper.CodeHandlerContainer.*;

/**
 * @author ojj
 */
public class XdbCodeHandlerFactory {

    /**
     * 通过语言id获取不同实现的CoedHandler
     * @param languageId 语言id
     * @param id id
     * @return CodeHandler
     */
    public static CodeHandler createCodeHandler(Integer languageId,Integer workType, String id) {
        String language = new LanguageEnum().getLanguageByValue(languageId);
        if(workType == 1){
            switch (language) {
                case "C":
                case "C++":
                    return new GdbCodeHandler(id, workType, languageId);
                case "Python":
                    return new PdbCodeHandler(id, workType, languageId);
                case "Java":
                    throw new NullPointerException("无"+ new LanguageEnum().getLanguageByValue(languageId) +"语言的编程功能");
                case "JavaScript":
                    throw new NullPointerException("无"+ new LanguageEnum().getLanguageByValue(languageId) +"语言的编程功能");
                case "C#":
                    throw new NullPointerException("无"+ new LanguageEnum().getLanguageByValue(languageId) +"语言的编程功能");
                default:
                    throw new NullPointerException("无"+ new LanguageEnum().getLanguageByValue(languageId) +"语言的编程功能");
            }
        }
        else if(workType == 0){
            switch (language) {
                case "C":
                case "C++":
                    return new GdbLabCodeHandler(id, workType, languageId);
                case "Python":
                    throw new NullPointerException("无"+ new LanguageEnum().getLanguageByValue(languageId) +"语言的编程功能");
                case "Java":
                    throw new NullPointerException("无"+ new LanguageEnum().getLanguageByValue(languageId) +"语言的编程功能");
                case "JavaScript":
                    throw new NullPointerException("无"+ new LanguageEnum().getLanguageByValue(languageId) +"语言的编程功能");
                case "C#":
                    throw new NullPointerException("无"+ new LanguageEnum().getLanguageByValue(languageId) +"语言的编程功能");
                default:
                    throw new NullPointerException("无"+ new LanguageEnum().getLanguageByValue(languageId) +"语言的编程功能");
            }
        } else {
            throw new NullPointerException("无此作业功能");
        }

    }

    /**
     * 若容器内没有资源则生成Handler并放入容器
     * @param languageId languageId
     * @param workType 题目类型
     * @return CodeHandler
     */
    public static CodeHandler getHandlerOfCurUserIfNullWillReCreate(int languageId, int workType){
        String codeHandlerId = createCodeHandlerIdOfCurrentUser();
        CodeHandler codeHandler = getHandlerById(codeHandlerId);
        // 没有Handler或者Handler的类型不一样则重新生成
        if(Objects.isNull(codeHandler) || codeHandler.getLanguageId() != languageId || codeHandler.getWorkType() != workType){
            codeHandler =  createCodeHandler(languageId, workType, codeHandlerId, CurrentUserInfo.get().getName());
            putCodeHandler(codeHandlerId, codeHandler);
        }
        return codeHandler;
    }

    public static CodeHandler createCodeHandler(int languageId, int workType, String  id, String username){
        CodeHandler codeHandler = createCodeHandler(languageId, workType, id);
        codeHandler.setUsername(username);
        return codeHandler;
    }
}
