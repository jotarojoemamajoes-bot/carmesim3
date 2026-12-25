package com.carmesim;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/** Esconde membros perdidos e desenha as próteses no lugar. */
public class LimbRender<T extends LivingEntity> extends RenderLayer<T, PlayerModel<T>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Carmesim.ID, "textures/entity/protese.png");

    public LimbRender(RenderLayerParent<T, PlayerModel<T>> parent) {
        super(parent);
    }

    private static ModelPart[] parts(PlayerModel<?> model, BodyPart part) {
        return switch (part) {
            case BRACO_D -> new ModelPart[]{model.rightArm, model.rightSleeve};
            case BRACO_E -> new ModelPart[]{model.leftArm, model.leftSleeve};
            case PERNA_D -> new ModelPart[]{model.rightLeg, model.rightPants};
            case PERNA_E -> new ModelPart[]{model.leftLeg, model.leftPants};
            default -> new ModelPart[0];
        };
    }

    public static void hide(PlayerModel<?> model, int entityId) {
        int[] body = ClientState.bodyOf(entityId);
        for (BodyPart part : BodyPart.values()) {
            if (((body[0] | body[1]) & part.bit()) == 0) continue;
            for (ModelPart limb : parts(model, part)) limb.visible = false;
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing,
                       float limbSwingAmount, float partial, float age, float headYaw, float headPitch) {
        int prosthetic = ClientState.bodyOf(entity.getId())[1];
        if (prosthetic == 0 || entity.isInvisible()) return;
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (BodyPart part : BodyPart.values()) {
            ModelPart[] limb = parts(getParentModel(), part);
            if ((prosthetic & part.bit()) == 0 || limb.length == 0) continue;
            limb[0].visible = true;
            limb[0].render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
            limb[0].visible = false;
        }
    }
}
