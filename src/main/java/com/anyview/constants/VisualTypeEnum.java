package com.anyview.constants;


/**
 *
 */
public class VisualTypeEnum {

    public  enum  languageEnum {

        C("C",1),
        Python("Python",2);

       private  String language;
       private  Integer vaule;

       private  languageEnum(String language,Integer vaule){
           this.language=language;
           this.vaule=vaule;
        }

        public String getLanguage() {
            return language;
        }

        public Integer getVaule() {
            return vaule;
        }
    }

}
