package com.anyview.constants;


/**
 *
 */
public class VisualTypeEnum {

    public  enum  languageEnum {
        /** 语言 */
        C("C",1),
        CTwo("C++",2),
        Python("Python",3),
        Java("Java",4),
        JavaScript("JavaScript",5),
        CThree("C#",6);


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
