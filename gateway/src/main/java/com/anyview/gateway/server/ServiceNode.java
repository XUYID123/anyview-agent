package com.anyview.gateway.server;

import com.anyview.hashring.Node;

import java.io.Serializable;
import java.util.Objects;

/**
 * 真实节点
 * 可以通过添加特性字段来区分不同的实例
 * @author Makonike
 * @date 2022-10-05 20:36
 **/
public class ServiceNode implements Node, Serializable {

    private static final long serialVersionUID = 5410221835105700427L;

    /** 仅用 IP 来作为划分实例的依据 **/
    private final String ip;

    public ServiceNode(String ip) {
        this.ip = ip;
    }

    @Override
    public String getKey() {
        return ip;
    }

    @Override
    public String toString() {
        return getKey();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ServiceNode that = (ServiceNode) o;
        return Objects.equals(ip, that.ip);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ip);
    }
}
