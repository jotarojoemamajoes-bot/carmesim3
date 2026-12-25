package com.carmesim;

import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

/** Animações de habilidade pelo playerAnimator. Só existe no cliente. */
public final class ClientAnims {
    private static final ResourceLocation LAYER = new ResourceLocation(Carmesim.ID, "habilidade");

    public static void setup() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 42,
                player -> new ModifierLayer<IAnimation>());
    }

    @SuppressWarnings("unchecked")
    public static void play(int entityId, int slot) {
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(entityId) instanceof AbstractClientPlayer player)) return;
        var animation = PlayerAnimationRegistry.getAnimation(
                new ResourceLocation(Carmesim.ID, slot == 1 ? "golpe" : "especial"));
        var layer = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER);
        if (animation != null && layer instanceof ModifierLayer<?> modifier) {
            ((ModifierLayer<IAnimation>) modifier).setAnimation(new KeyframeAnimationPlayer(animation));
        }
    }
}
