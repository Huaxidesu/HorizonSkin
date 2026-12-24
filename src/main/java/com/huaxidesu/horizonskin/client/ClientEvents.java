package com.huaxidesu.horizonskin.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 客户端网络生命周期清理；不参与服务端事件。 */
@SideOnly(Side.CLIENT)
public final class ClientEvents {

    @SubscribeEvent
    public void onDisconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        SkinApplier.onDisconnect();
    }

    /** 客户端线程完成断线后的纹理与显示列表释放；网络线程不得直接删除 OpenGL 资源。 */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) SkinTextureRegistry.flushRelease();
    }
}
