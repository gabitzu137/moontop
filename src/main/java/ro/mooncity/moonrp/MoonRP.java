package ro.mooncity.moonrp;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(MoonRP.MODID)
public class MoonRP {
    public static final String MODID = "moonrp";

    public MoonRP() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addListener(this::setup);
        MinecraftForge.EVENT_BUS.register(new ServerEvents());
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(Network::init);
    }
}
