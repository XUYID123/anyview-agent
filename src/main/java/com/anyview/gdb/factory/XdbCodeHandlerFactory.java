package com.anyview.gdb.factory;

import com.anyview.gdb.utils.debugger.GDB.GdbCodeHandler;
import com.anyview.gdb.utils.debugger.GDB.GdbLabCodeHandler;
import com.anyview.gdb.utils.debugger.PDB.PdbCodeHandler;
import com.anyview.gdb.utils.debugger.core.CodeHandler;
import com.anyview.gdb.utils.debugger.core.enums.LanguageEnum;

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
    public static CodeHandler createCodeHandlerByLanguageId(Integer languageId,Integer workType, String  id) {
        String language = new LanguageEnum().getLanguageByValue(languageId);
        if(workType == 1){
            switch (language) {
                case "C":
                case "C++":
                    return new GdbCodeHandler(id);
                case "Python":
                    return new PdbCodeHandler(id);
                case "Java":
                    return null;
                case "JavaScript":
                    return null;
                case "C#":
                    return null;
                default:
                    return null;
            }
        }
        else if(workType == 0){
            switch (language) {
                case "C":
                case "C++":
                    return new GdbLabCodeHandler(id);
                case "Python":
                    return null;
                case "Java":
                    return null;
                case "JavaScript":
                    return null;
                case "C#":
                    return null;
                default:
                    return null;
            }
        } else {
            return null;
        }

    }

    public static CodeHandler createCodeHandler(int languageId, int workType, String  id, String username){
        CodeHandler codeHandler = createCodeHandlerByLanguageId(languageId, workType, id);
        if(codeHandler != null){
            codeHandler.setUsername(username);
            codeHandler.setWorkType(workType);
        } else {
            throw new NullPointerException("无"+ new LanguageEnum().getLanguageByValue(languageId) +"语言的编程功能");
        }
        return codeHandler;
    }
}
