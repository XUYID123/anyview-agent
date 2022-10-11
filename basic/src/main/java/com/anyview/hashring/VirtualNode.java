package com.anyview.hashring;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.io.Serializable;

/**
 * 虚拟结点,是真实结点的拷贝，用于解决负载均衡问题
 * @author Makonike
 * @date 2022-10-05 16:29
 **/
public class VirtualNode <T extends Node> implements Node, Serializable {

    private static final long serialVersionUID = -1066173071509622053L;

    /** 真实节点 **/
    private T physicalNode;

    /** 区别于真实节点 **/
    private Integer replicaIndex;

    public VirtualNode() {
    }

    public VirtualNode(T physicalNode, Integer replicaIndex) {
        this.physicalNode = physicalNode;
        this.replicaIndex = replicaIndex;
    }

    @Override
    @JsonIgnore
    public String getKey() {
        return physicalNode.getKey() + "-" + replicaIndex;
    }

    public void setPhysicalNode(T physicalNode) {
        this.physicalNode = physicalNode;
    }

    public Integer getReplicaIndex() {
        return replicaIndex;
    }

    public void setReplicaIndex(Integer replicaIndex) {
        this.replicaIndex = replicaIndex;
    }

    /**
     * 判断是否是该真实节点的虚拟节点
     * @param anyPhysicalNode 某个真实节点
     * @return 是返回true, 否则返回false
     */
    public boolean isVirtualOf(T anyPhysicalNode) {
        return anyPhysicalNode.getKey().equals(this.physicalNode.getKey());
    }

    /**
     * 获取真实节点
     * @return 真实节点
     */
    public T getPhysicalNode() {
        return this.physicalNode;
    }

    @Override
    public String toString() {
        return "VirtualNode{" +
                "physicalNode=" + physicalNode +
                ", replicaIndex=" + replicaIndex +
                '}';
    }
}
