package com.apocalypse.storm.client;

import com.apocalypse.storm.ApocalypseStorm;
import com.apocalypse.storm.StormEntity;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public abstract class BaseRenderer<T extends StormEntity> extends EntityRenderer<T> {
    public static final ResourceLocation WHITE = new ResourceLocation(ApocalypseStorm.MODID, "textures/white.png");

    protected BaseRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** Lower mesh detail for far objects. */
    protected double distance(T entity) {
        return Math.sqrt(entityRenderDispatcher.distanceToSqr(entity.getX(), entity.getY(), entity.getZ()));
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return WHITE;
    }
}
