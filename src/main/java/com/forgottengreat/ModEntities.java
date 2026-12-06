package com.forgottengreat;

import com.forgottengreat.entity.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ForgottenGreat.MODID);

    public static final RegistryObject<EntityType<GreySheepEntity>> GREY_SHEEP = ENTITIES.register("grey_sheep",
            () -> EntityType.Builder.<GreySheepEntity>of(GreySheepEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.3F).clientTrackingRange(10).build("grey_sheep"));

    public static final RegistryObject<EntityType<ForgottenOneEntity>> FORGOTTEN_ONE = ENTITIES.register("forgotten_one",
            () -> EntityType.Builder.<ForgottenOneEntity>of(ForgottenOneEntity::new, MobCategory.MONSTER)
                    .sized(1.7F, 3.0F).fireImmune().clientTrackingRange(32).updateInterval(1).build("forgotten_one"));

    public static final RegistryObject<EntityType<SpiritSheepEntity>> SPIRIT_SHEEP = ENTITIES.register("spirit_sheep",
            () -> EntityType.Builder.<SpiritSheepEntity>of(SpiritSheepEntity::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.3F).fireImmune().clientTrackingRange(12).build("spirit_sheep"));

    public static final RegistryObject<EntityType<FxEntity>> FX = ENTITIES.register("fx",
            () -> EntityType.Builder.<FxEntity>of(FxEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).noSave().fireImmune().clientTrackingRange(24).updateInterval(1).build("fx"));

    public static final RegistryObject<EntityType<ChosenArrowEntity>> CHOSEN_ARROW = ENTITIES.register("chosen_arrow",
            () -> EntityType.Builder.<ChosenArrowEntity>of(ChosenArrowEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).build("chosen_arrow"));
}
