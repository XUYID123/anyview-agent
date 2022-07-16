package com.anyview.gdb.utils.debugger.core.dto.dataProcessing;


public class Variable {
    private Variate variate;

    private VisualVariate visualVariate;

    public void setVariate(Variate variate) {
        this.variate = variate;
    }

    public Variate getVariate() {
        return variate;
    }

    public void setVisualVariate(VisualVariate visualVariate) {
        this.visualVariate = visualVariate;
    }

    public VisualVariate getVisualVariate() {
        return visualVariate;
    }
}
