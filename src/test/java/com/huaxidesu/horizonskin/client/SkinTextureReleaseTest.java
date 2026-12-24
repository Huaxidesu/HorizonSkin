package com.huaxidesu.horizonskin.client;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** 断线事件运行在网络线程：只能登记释放请求，由客户端 tick 消费。 */
public class SkinTextureReleaseTest {

    @Test
    public void disconnectOnlyQueuesAndClientTickConsumesOnce() {
        // 排空其他测试可能遗留的状态，再验证断线回调只设置待释放标记。
        SkinTextureRegistry.takeReleaseRequest();
        SkinApplier.onDisconnect();
        assertTrue("断线后应登记纹理释放请求", SkinTextureRegistry.takeReleaseRequest());
        assertFalse("一次 tick 只能消费一次请求", SkinTextureRegistry.takeReleaseRequest());
        SkinTextureRegistry.requestRelease();
        SkinTextureRegistry.requestRelease();
        assertTrue(SkinTextureRegistry.takeReleaseRequest());
        assertFalse("多次断线请求应合并为一次主线程释放", SkinTextureRegistry.takeReleaseRequest());
    }
}
