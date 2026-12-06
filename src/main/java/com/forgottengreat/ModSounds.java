package com.forgottengreat;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ForgottenGreat.MODID);

    public static final RegistryObject<SoundEvent> ROAR = reg("roar");
    public static final RegistryObject<SoundEvent> STOMP = reg("stomp");
    public static final RegistryObject<SoundEvent> WAVE = reg("wave");
    public static final RegistryObject<SoundEvent> ZAP = reg("zap");
    public static final RegistryObject<SoundEvent> SLASH = reg("slash");
    public static final RegistryObject<SoundEvent> CHARGE = reg("charge");
    public static final RegistryObject<SoundEvent> TRANSFORM = reg("transform");
    public static final RegistryObject<SoundEvent> SPIRIT = reg("spirit");
    public static final RegistryObject<SoundEvent> CHIME = reg("chime");
    public static final RegistryObject<SoundEvent> BLEAT = reg("bleat");
    public static final RegistryObject<SoundEvent> THEME1 = reg("theme1");
    public static final RegistryObject<SoundEvent> THEME2 = reg("theme2");
    public static final RegistryObject<SoundEvent> THEME3 = reg("theme3");
    public static final RegistryObject<SoundEvent> ENDING = reg("ending");

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ForgottenGreat.MODID, name)));
    }
}
