package com.anyview.scheme.service.impl;
import com.anyview.constants.DetectionEnum;
import com.anyview.constants.VisualTypeEnum;
import com.anyview.dao.VisualizationDao;
import com.anyview.dto.ResultDto;

import com.anyview.entity.Visualization;
import com.anyview.scheme.config.ExcelListener;
import com.anyview.scheme.service.ExcelService;

import com.anyview.scheme.service.VisualizationService;
import com.anyview.service.impl.BaseServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
@Transactional
@Service
public class VisualizationServiceImpl  extends BaseServiceImpl<Integer, Visualization> implements VisualizationService {
    @Autowired
    private VisualizationDao visualizationDao;
    @Autowired
    private  ExcelService excelService;


    @Override
    public Map<Integer,Object> getAllLanguage() {
        List<Integer> list = new ArrayList<>();
        List<Integer>  listTwo=new ArrayList<>();
        HashMap<String, Object> map = null;
        HashMap<Integer, Object> mapTwo = null;
        listTwo.add( VisualTypeEnum.languageEnum.C.getVaule());
        listTwo.add( VisualTypeEnum.languageEnum.Java.getVaule());
        listTwo.add( VisualTypeEnum.languageEnum.Python.getVaule());
        listTwo.add( VisualTypeEnum.languageEnum.CTwo.getVaule());
        listTwo.add( VisualTypeEnum.languageEnum.CThree.getVaule());
        listTwo.add( VisualTypeEnum.languageEnum.JavaScript.getVaule());
        mapTwo=new HashMap<>();
        for (Integer languageId : listTwo) {
            map = new HashMap<>();
            map.put("languageId",languageId);
            if(visualizationDao.findByParams(map).size()>0){
                switch (languageId){
                    case 1:mapTwo.put(languageId,VisualTypeEnum.languageEnum.C.getLanguage());break;
                    case 2:mapTwo.put(languageId,VisualTypeEnum.languageEnum.CTwo.getLanguage());break;
                    case 3:mapTwo.put(languageId,VisualTypeEnum.languageEnum.Python.getLanguage());break;
                    case 4:mapTwo.put(languageId,VisualTypeEnum.languageEnum.Java.getLanguage());break;
                    case 5:mapTwo.put(languageId,VisualTypeEnum.languageEnum.JavaScript.getLanguage());break;
                    case 6:mapTwo.put(languageId,VisualTypeEnum.languageEnum.CThree.getLanguage());break;
                }
            }
        }
        return mapTwo;

    }

    @Override
    public ResultDto bulkImport(MultipartFile file) throws IOException {
        int sheetsNumber = 0;
        int sign = 0;
        ExcelListener excelListener = null;
        HashMap<String, Object> map = null;
        try (InputStream inputStream = file.getInputStream()) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int len;
            while ((len = inputStream.read(buffer)) > -1) {
                baos.write(buffer, 0, len);
            }
            baos.flush();
            excelListener = new ExcelListener();
                excelService.getSheetNumber(new ByteArrayInputStream(baos.toByteArray()), excelListener);
                if(excelListener.getDatas().size()<=0){
                    return  ResultDto.buildErrorMessage("导入的文件不能为空!",false);
                }else {
                    sheetsNumber = excelListener.getNumber();
                    sign = sheetsNumber;
                    while (sign != 0) {
                        excelListener = new ExcelListener();
                        excelService.excelImport(new ByteArrayInputStream(baos.toByteArray()), excelListener, sign - 1);
                        List<Visualization> datas = excelListener.getDatas();
                        sign--;
                        if (datas.size() == 0) {
                            continue;
                        }
                        int languageId = datas.get(0).getLanguageId();
                        List<Visualization> list = datas.stream().filter(i -> languageId != i.getLanguageId()).collect(Collectors.toList());
                        if (list.size() > 0) {
                            return ResultDto.buildImportantErrorMessage("当前文件同一个sheet中存在不同的语言！无法导入！");
                        }
                    }
                    sign = sheetsNumber;
                    while (sign != 0) {
                        excelListener = new ExcelListener();
                        excelService.excelImport(new ByteArrayInputStream(baos.toByteArray()), excelListener, sign - 1);
                        sign--;
                        List<Visualization> datas = excelListener.getDatas();
                        if (datas.size() == 0) {
                            continue;
                        }
                        int languageId = datas.get(0).getLanguageId();
                        map = new HashMap<>();
                        for (Visualization data : datas) {
                            map.put("languageId", languageId);
                            map.put("type", data.getType());
                            List<Visualization> list = visualizationDao.findByParams(map);
                            if (list.size() > 0) {
                                data.setId(list.get(0).getId());
                                Visualization visualization = changeFormat(data);
                                visualizationDao.update(visualization);
                            } else {
                                Visualization visualization = changeFormat(data);
                                visualizationDao.insert(visualization);
                            }
                        }
                    }
                }
                return ResultDto.buildSuccessMessage("导入成功!");
            }

    }

    @Override
    public Visualization changeFormat(Visualization visualization) {

        visualization.setData(changeFormat(visualization.getData()));
        visualization.setPointer(changeFormat(visualization.getPointer()));
        visualization.setTypeName(changeFormat(visualization.getTypeName()));
        visualization.setSizeName(changeSizeName(visualization.getSizeName()));

        return  visualization;
    }

    @Override
    public void changeJsonFormat(Visualization visualization) {
        visualization.setData(changeJsonFormat(visualization.getData()));
        visualization.setPointer(changeJsonFormat(visualization.getPointer()));
        visualization.setTypeName(changeJsonFormat(visualization.getTypeName()));
        visualization.setSizeName(changeJsonFormatOfSizeName(visualization.getSizeName()));
    }




    /**
     * 将typeName,data,pointer的数据格式转换为json格式的字符串
     * @param sign
     * @return
     */
    private String changeFormat(String sign) {
        int number=0;
        if(sign==null){
            return  null;
        }else {
            for(int o=0;o<sign.length();o++){
                if('/'==(sign.charAt(o))){
                    number++;
                }
            }
            char[] s=new char[sign.length()+2+(number+1)*2];
            s[0]='[';s[1]='"'; int j=2;
            for(int i=0;i<sign.length();i++){
                if('/'==(sign.charAt(i))){
                    i++;
                    s[j]='"';
                    s[j+1]=',';
                    s[j+2]='"';
                    j+=3;
                }
                if(i==sign.length()-1){
                    s[j]=sign.charAt(i);
                    s[j+1]='"';
                    s[j+2]=']';
                } else {
                    s[j]=sign.charAt(i);
                    j++;
                }
            }
            String goal = String.valueOf(s);
            return goal;
        }

    }

    /**
     * 将sizeName转换为json格式的字符串
     * @param sign
     * @return
     */
    private String changeSizeName(String sign){
        int number=0;
        if(sign==null){
            return  null;
        }else{
            for(int o=0;o<sign.length();o++){
                if(':'==(sign.charAt(o))){
                    number++;
                }
            }
            char[] s=new char[sign.length()+2+(number+1)*2];
            s[0]='{';s[1]='"'; int j=2;
            for(int i=0;i<sign.length();i++){
                if(':'==(sign.charAt(i))){
                    i++;
                    s[j]='"';
                    s[j+1]=':';
                    s[j+2]='"';
                    j+=3;
                }
                if(i==sign.length()-1){
                    s[j]=sign.charAt(i);
                    s[j+1]='"';
                    s[j+2]='}';
                } else {
                    s[j]=sign.charAt(i);
                    j++;
                }
            }
            String goal = String.valueOf(s);
            return goal;
        }

    }


    /**
     * 将typeName,data,pointer的数据格式转换为正常格式的字符串
     * @param sign
     * @return
     */
    private  String changeJsonFormat(String sign){
        int tab=0;
        int number=0;
        if(sign==null) {
            return null;
        }else {
            for(int i=0;i<sign.length();i++){
                if('['==sign.charAt(i)){
                    tab+=2;
                }
                if('"'==sign.charAt(i)){
                    tab++;
                }
            }
            char[] s=new char[sign.length()-tab];
            for(int k=0;k<sign.length();k++){
                if('['==sign.charAt(k)||']'==sign.charAt(k)||'"'==sign.charAt(k)){
                    continue;
                }
                if(','==sign.charAt(k)){
                    s[number]='/';
                    number++;
                }
                else {
                    s[number] = sign.charAt(k);
                    number++;
                }
            }
            String goal = String.valueOf(s);
            return  goal;
        }
    }

    /**
     * 将sizeName的数据格式转换为正常格式的字符串
     * @param sign
     * @return
     */
    private  String  changeJsonFormatOfSizeName(String sign){
        int tab=0;
        int number=0;
        if(sign==null){
            return null;
        }else{
            for(int i=0;i<sign.length();i++){
                if('{'==sign.charAt(i)){
                    tab+=2;
                }
                if('"'==sign.charAt(i)){
                    tab++;
                }
            }
            char[] s=new char[sign.length()-tab];
            for(int k=0;k<sign.length();k++){
                if('{'==sign.charAt(k)||'}'==sign.charAt(k)||'"'==sign.charAt(k)){
                    continue;
                }
                s[number]=sign.charAt(k);
                number++;
            }
            String goal = String.valueOf(s);
            return  goal;
        }
    }


    @Override
    @PostConstruct
    public void setBaseDao(){
        this.baseDao=visualizationDao;
    }
}