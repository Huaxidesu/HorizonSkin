package com.huaxidesu.horizonskin;

import net.minecraftforge.common.MinecraftForge;

import com.huaxidesu.horizonskin.client.ClientEvents;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** 仅客户端：加载自己的渲染配置并注册断线清理。 */
@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        HorizonSkinRuntime.init(event.getModConfigurationDirectory());
        ClientEvents events = new ClientEvents();
        FMLCommonHandler.instance().bus().register(events);
        MinecraftForge.EVENT_BUS.register(events);
    }
}
