package com.apocalypse.storm;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ApocalypseStorm.MODID)
public class ApocalypseStorm {
    public static final String MODID = "apocalypsestorm";

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);

    public static final RegistryObject<EntityType<LightningEntity>> LIGHTNING = reg("lightning", LightningEntity::new);
    public static final RegistryObject<EntityType<TornadoEntity>> TORNADO = reg("tornado", TornadoEntity::new);
    public static final RegistryObject<EntityType<FallingEntity>> RAIN_DROP = reg("rain_drop", FallingEntity::new);
    public static final RegistryObject<EntityType<FallingEntity>> METEOR = reg("meteor", FallingEntity::new);
    public static final RegistryObject<EntityType<ImpactEntity>> IMPACT = reg("impact", ImpactEntity::new);

    public static final RegistryObject<EntityType<EventEntity>> EVENT = reg("rare_event", EventEntity::new);

    private static <T extends Entity> RegistryObject<EntityType<T>> reg(String name, EntityType.EntityFactory<T> factory) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MISC)
                .sized(1.0F, 1.0F).clientTrackingRange(32).updateInterval(1).fireImmune().build(name));
    }

    public ApocalypseStorm() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        Network.register();
    }
}
