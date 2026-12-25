package com.carmesim;

import com.carmesim.entity.GhoulEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Kagunes em 3D presas ao tronco: cadeias de segmentos que ondulam e atacam. */
public class KaguneLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    /** Um segmento; dyaw/dpitch é a curva em relação ao anterior. */
    private record Seg(float w, float h, float len, float dyaw, float dpitch) {}

    /** Um membro da kagune: ponto de saída nas costas, direção e segmentos. */
    private record Limb(float x, float y, float z, float yaw, float pitch, float wave, List<Seg> segs) {}

    private static final Map<Organ, List<Limb>> SHAPES = new HashMap<>();
    private static final Map<Seg, ModelPart> CUBES = new HashMap<>();

    static {
        // Lâmina: braço curto no ombro direito terminando numa folha larga
        SHAPES.put(Organ.LAMINA, List.of(new Limb(-3, 2, 2, -0.9F, 0.5F, 0.03F, List.of(
                new Seg(3, 3, 6, 0, 0), new Seg(2.5F, 3, 6, 0.3F, 0.1F), new Seg(1.5F, 9, 8, 0.3F, -0.3F),
                new Seg(1, 7, 7, 0.1F, -0.2F), new Seg(1, 4, 6, 0, -0.2F), new Seg(0.5F, 2, 4, 0, -0.1F)))));

        // Chicote: quatro tentáculos saindo da lombar
        List<Limb> whips = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            for (int row = 0; row < 2; row++) {
                List<Seg> segs = new ArrayList<>();
                for (int i = 0; i < 8; i++) {
                    float t = 3F - i * 0.28F;
                    segs.add(new Seg(t, t, 4.2F, -side * 0.1F, row == 0 ? 0.16F : 0.08F));
                }
                whips.add(new Limb(side * 2, 9, 2, side * (0.55F + row * 0.55F), row == 0 ? 0.25F : -0.3F, 0.12F, segs));
            }
        }
        SHAPES.put(Organ.CHICOTE, whips);

        // Espinhos: duas asas de estilhaços nas omoplatas
        List<Limb> wings = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 6; i++) {
                float shrink = 1F - i * 0.09F;
                wings.add(new Limb(side * 2.5F, 3, 2, side * (0.45F + i * 0.17F), 1.0F - i * 0.27F, 0.05F, List.of(
                        new Seg(2, 2.5F, 7 * shrink, 0, 0), new Seg(1.2F, 1.8F, 6 * shrink, side * 0.12F, -0.1F),
                        new Seg(0.6F, 1, 5 * shrink, side * 0.12F, -0.1F))));
            }
        }
        SHAPES.put(Organ.ESPINHOS, wings);

        // Carapaça: placas nos ombros e uma couraça descendo pelas costas
        List<Limb> shell = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            shell.add(new Limb(side * 4, 1, 0, side * 1.45F, 0.15F, 0.01F, List.of(
                    new Seg(6, 3, 4, 0, 0), new Seg(5, 2, 3, 0, -0.5F), new Seg(2, 1.5F, 3, 0, -0.4F))));
        }
        shell.add(new Limb(0, 0, 3, 0, -1.5708F, 0, List.of(
                new Seg(9, 2.5F, 4, 0, 0), new Seg(8, 2.2F, 4, 0, -0.1F), new Seg(6, 2, 3, 0, -0.1F))));
        SHAPES.put(Organ.CARAPACA, shell);

        // Cauda: uma só, grossa e longa
        List<Seg> tail = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            float t = 4.8F - i * 0.42F;
            tail.add(new Seg(t, t, 4.2F, 0, i < 4 ? -0.06F : 0.3F));
        }
        SHAPES.put(Organ.CAUDA, List.of(new Limb(0, 10, 2, 0, -0.1F, 0.1F, tail)));
    }

    public KaguneLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    private static ModelPart cube(Seg seg) {
        return CUBES.computeIfAbsent(seg, s -> {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("c", CubeListBuilder.create().texOffs(0, 0)
                    .addBox(-s.w() / 2, -s.h() / 2, 0, s.w(), s.h(), s.len()), PartPose.ZERO);
            return LayerDefinition.create(mesh, 64, 64).bakeRoot();
        });
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing,
                       float limbSwingAmount, float partial, float age, float headYaw, float headPitch) {
        int index = entity instanceof GhoulEntity ghoul ? ghoul.kagune()
                : ClientState.KAGUNE.getOrDefault(entity.getId(), -1);
        if (index < 0 || index >= Organ.values().length || entity.isInvisible()) return;
        Organ organ = Organ.values()[index];
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(new ResourceLocation(
                Carmesim.ID, "textures/kagune/" + organ.name().toLowerCase(Locale.ROOT) + ".png")));
        float strike = Mth.sin(entity.getAttackAnim(partial) * Mth.PI);

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        int n = 0;
        for (Limb limb : SHAPES.get(organ)) {
            pose.pushPose();
            pose.translate(limb.x() / 16F, limb.y() / 16F, limb.z() / 16F);
            // no ataque, os membros giram para a frente
            float side = limb.yaw() < 0 ? -1 : 1;
            float sweep = organ == Organ.CARAPACA ? 0 : strike * side * (2.7F - Math.abs(limb.yaw()));
            pose.mulPose(Axis.YP.rotation(limb.yaw() + sweep));
            pose.mulPose(Axis.XP.rotation(limb.pitch()));
            int i = 0;
            for (Seg seg : limb.segs()) {
                float phase = age * 0.12F + i * 0.7F + n * 1.7F;
                pose.mulPose(Axis.YP.rotation(seg.dyaw() * (1 - strike) + Mth.sin(phase) * limb.wave()));
                pose.mulPose(Axis.XP.rotation(seg.dpitch() * (1 - strike) + Mth.cos(phase * 0.8F) * limb.wave()));
                cube(seg).render(pose, buffer, 0xF000F0, OverlayTexture.NO_OVERLAY);
                pose.translate(0, 0, (seg.len() - 0.4F) / 16F);
                i++;
            }
            pose.popPose();
            n++;
        }
        pose.popPose();
    }
}
