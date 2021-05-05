package com.anyview.gdb.dto.dataProcessing;


public class Variable {
    private Variate variate;

    private Visualization visualization;

    public void setVariate(Variate variate) {
        this.variate = variate;
    }

    public Variate getVariate() {
        return variate;
    }

    public void setVisualization(Visualization visualization) {
        this.visualization = visualization;
    }

    public Visualization getVisualization() {
        return visualization;
    }
}
