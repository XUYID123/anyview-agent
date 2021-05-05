package com.anyview.gdb.dto.dataProcessing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Visualization {
    private String type;

    private List<String> data = new ArrayList<>();

    private List<String> pointers = new ArrayList<>();

    private List<VisualMethod> methods = new ArrayList<>();

    private Map<String, String> dataLength = new HashMap<>();

    public void setType(String type) {
        this.type = type;
    }

    public String getType() {
        return type;
    }

    public void setData(List<String> data) {
        this.data = data;
    }

    public void setPointers(List<String> pointers) {
        this.pointers = pointers;
    }

    public void setMethods(List<VisualMethod> methods) {
        this.methods = methods;
    }

    public List<String> getData() {
        return data;
    }

    public List<String> getPointers() {
        return pointers;
    }

    public List<VisualMethod> getMethods() {
        return methods;
    }

    public void setDataLength(Map<String, String> dataLength) {
        this.dataLength = dataLength;
    }

    public Map<String, String> getDataLength() {
        return dataLength;
    }
}
