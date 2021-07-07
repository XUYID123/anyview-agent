package com.anyview.user.service;

/**
 * @author junfu
 * @description
 * @date 2021/5/29 17:16
 */
public interface AutoClassHandler {
    Long getClassId(String classType);
    void initClass(String classType);
    void iterateClass(String classType);
}
