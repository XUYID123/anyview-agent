package com.anyview.hashring;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.Iterator;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * @author Makonike
 * @date 2022-10-05 16:28
 **/
public class ConsistentHashRouter<T extends Node> {

    private static final Logger logger = LoggerFactory.getLogger(ConsistentHashRouter.class);

    private final HashAlgorithm hashAlgorithm;

    /** 哈希环本体，是个SortedMap. k:真实节点 v:虚拟节点 **/
    private final SortedMap<Long, VirtualNode<T>> ring = new TreeMap<>();

    public SortedMap<Long, VirtualNode<T>> getRing() {
        return ring;
    }

    public ConsistentHashRouter() {
        this.hashAlgorithm = new MD5Hash();
    }

    public ConsistentHashRouter(Collection<T> physicalNodes, Integer virtualNodeCount) {
        this(physicalNodes, virtualNodeCount, new MD5Hash());
    }

    public ConsistentHashRouter(Collection<T> physicalNodes, Integer virtualNodeCount, HashAlgorithm hashAlgorithm) {
        this.hashAlgorithm = hashAlgorithm;
        for (T physicalNode : physicalNodes) {
            // 为每个真实节点添加虚拟节点
            addNode(physicalNode, virtualNodeCount);
        }
    }

    /**
     * 路由节点：根据业务key找到对应的真实节点
     * 
     * @param businessKey 业务key，可以是userID，redis中的key等等
     * @return 真实节点
     */
    public T routeNode(String businessKey) {
        // 哈希环是空的
        if (ring.isEmpty()) {
            logger.debug("哈希环为空");
            return null;
        }
        Long hashOfBusinessKey = this.hashAlgorithm.hash(businessKey);
        // 截取哈希环中比该业务key哈希值还要大的部分
        SortedMap<Long, VirtualNode<T>> biggerTailMap = ring.tailMap(hashOfBusinessKey);
        // 获取到第一个虚拟节点hash
        Long nodeHash;
        if (biggerTailMap.isEmpty()) {
            // 截取失败，继续回到环首
            nodeHash = ring.firstKey();
        } else {
            nodeHash = biggerTailMap.firstKey();
        }
        VirtualNode<T> virtualNode = ring.get(nodeHash);
        return virtualNode.getPhysicalNode();
    }

    /**
     * 为上线的真实节点添加虚拟节点
     *
     * @param physicalNode     真实节点
     * @param virtualNodeCount 虚拟节点数，默认为10
     */
    public void addNode(T physicalNode, Integer virtualNodeCount) {
        logger.info("【上线】哈希环新增一个真实节点: {}, 虚拟副本节点数量 {}", physicalNode, virtualNodeCount);
        Integer virtualNodeCountExistBefore = getVirtualNodeCountOf(physicalNode);
        // 为该真实节点添加虚拟节点
        for (int i = 0; i < virtualNodeCount; i++) {

            VirtualNode<T> virtualNode = new VirtualNode<>(physicalNode, virtualNodeCountExistBefore + i);
            logger.info("放入新节点：{}", this.hashAlgorithm.hash(virtualNode.getKey()));
            ring.put(this.hashAlgorithm.hash(virtualNode.getKey()), virtualNode);
        }
    }

    /**
     * 计算当前真实节点的虚拟节点数
     *
     * @param physicalNode 真实节点
     * @return 虚拟节点数
     */
    protected Integer getVirtualNodeCountOf(T physicalNode) {
        int cnt = 0;
        for (VirtualNode<T> virtualNode : ring.values()) {
            if (virtualNode.isVirtualOf(physicalNode)) {
                cnt++;
            }
        }
        return cnt;
    }

    /**
     * 下线一个真实节点
     *
     * @param physicalNode 真实节点
     */
    public void removeNode(T physicalNode) {
        logger.info("【下线】移除一个真实节点: {}", physicalNode);
        Iterator<Long> iterator = ring.keySet().iterator();
        while (iterator.hasNext()) {
            Long nodeHashKey = iterator.next();
            VirtualNode<T> virtualNode = ring.get(nodeHashKey);
            // 如果是该真实节点的虚拟节点，则都删除
            if (virtualNode.isVirtualOf(physicalNode)) {
                logger.info("【下线：遍历】删除哈希环对应的虚拟节点: {}", nodeHashKey);
                iterator.remove();
            }
        }
    }

    /**
     * 默认哈希实现
     */
    public static class MD5Hash implements HashAlgorithm {
        MessageDigest instance;

        public MD5Hash() {
            try {
                instance = MessageDigest.getInstance("MD5");
            } catch (NoSuchAlgorithmException e) {
                logger.error("获取 MD5 加密实例失败");
            }
        }

        @Override
        public long hash(String key) {
            instance.reset();
            instance.update(key.getBytes());
            byte[] digest = instance.digest();
            long h = 0;
            for (int i = 0; i < 4; i++) {
                h <<= 8;
                h |= (digest[i]) & 0xFF;
            }
            return h;
        }
    }
}
