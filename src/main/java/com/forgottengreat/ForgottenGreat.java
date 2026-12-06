package com.forgottengreat;

import com.forgottengreat.entity.ForgottenOneEntity;
import com.forgottengreat.entity.GreySheepEntity;
import com.forgottengreat.entity.SpiritSheepEntity;
import com.forgottengreat.net.Net;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** The Forgotten Great One - main mod class. */
@Mod(ForgottenGreat.MODID)
public class ForgottenGreat {
    public static final String MODID = "forgottengreat";

    public ForgottenGreat() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModSounds.SOUNDS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModItems.ITEMS.register(bus);
        ModItems.TABS.register(bus);
        bus.addListener(ForgottenGreat::onAttributes);
        bus.addListener(ForgottenGreat::onCommon);
    }

    private static void onCommon(FMLCommonSetupEvent e) {
        e.enqueueWork(Net::register);
    }

    private static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(ModEntities.GREY_SHEEP.get(), GreySheepEntity.createAttributes().build());
        e.put(ModEntities.FORGOTTEN_ONE.get(), ForgottenOneEntity.createAttributes().build());
        e.put(ModEntities.SPIRIT_SHEEP.get(), SpiritSheepEntity.createAttributes().build());
    }
}
