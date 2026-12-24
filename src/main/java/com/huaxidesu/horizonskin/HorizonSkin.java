package com.huaxidesu.horizonskin;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** HorizonSkin：客户端现代皮肤应用与 SimpleSkinBackport 兼容层。 */
@Mod(modid = Tags.MODID, name = Tags.MODNAME, version = Tags.VERSION, acceptedMinecraftVersions = "[1.7.10]")
public class HorizonSkin {

    public static final Logger LOG = LogManager.getLogger("HorizonSkin");

    @SidedProxy(clientSide = "com.huaxidesu.horizonskin.ClientProxy",
        serverSide = "com.huaxidesu.horizonskin.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }
}
