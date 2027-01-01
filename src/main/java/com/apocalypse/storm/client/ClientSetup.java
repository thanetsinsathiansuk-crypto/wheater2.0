package com.apocalypse.storm.client;

import com.apocalypse.storm.ApocalypseStorm;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApocalypseStorm.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ApocalypseStorm.LIGHTNING.get(), LightningRenderer::new);
        event.registerEntityRenderer(ApocalypseStorm.TORNADO.get(), TornadoRenderer::new);
        event.registerEntityRenderer(ApocalypseStorm.RAIN_DROP.get(), FallingRenderer::new);
        event.registerEntityRenderer(ApocalypseStorm.METEOR.get(), FallingRenderer::new);
        event.registerEntityRenderer(ApocalypseStorm.IMPACT.get(), ImpactRenderer::new);
        event.registerEntityRenderer(ApocalypseStorm.EVENT.get(), EventRenderer::new);
    }

    public static final KeyMapping MENU = new KeyMapping("key.apocalypsestorm.menu", GLFW.GLFW_KEY_O, "key.categories.misc");

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(MENU);
    }

    @SubscribeEvent
    public static void effects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(BuiltinDimensionTypes.OVERWORLD_EFFECTS, new StormSkyEffects());
        event.register(BuiltinDimensionTypes.END_EFFECTS, new StormEndEffects());
    }
}
