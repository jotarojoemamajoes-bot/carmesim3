package com.carmesim;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import java.util.Locale;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    static final KeyMapping[] KEYS = {
            key("organ", GLFW.GLFW_KEY_R), key("skill1", GLFW.GLFW_KEY_G), key("skill2", GLFW.GLFW_KEY_V),
            key("unique", GLFW.GLFW_KEY_B), key("tree", GLFW.GLFW_KEY_K)
    };

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.carmesim." + name, InputConstants.Type.KEYSYM, code, "key.categories.carmesim");
    }

    /** Lista o que falta e escurece a visão de quem perdeu um olho. */
    private static void bodyStatus(GuiGraphics g, Minecraft mc, int width, int height) {
        int[] body = ClientState.bodyOf(mc.player.getId());
        if ((body[0] & BodyPart.OLHO.bit()) != 0) g.fill(0, 0, width / 4, height, 0x99000000);
        int y = 80;
        for (BodyPart part : BodyPart.values()) {
            boolean lost = (body[0] & part.bit()) != 0;
            if (!lost && (body[1] & part.bit()) == 0) continue;
            g.drawString(mc.font, (lost ? "Sem " : "Prótese: ") + part.label, 8, y, lost ? 0xFF6666 : 0xAAAAAA);
            y += 10;
        }
    }

    /** Barra de habilidades ao lado da barra de itens. */
    private static void skillBar(GuiGraphics g, Minecraft mc, int width, int height) {
        if (mc.player == null) return;
        String set;
        String[] names;
        if (ClientState.race == Race.VORAX) {
            if (ClientState.KAGUNE.getOrDefault(mc.player.getId(), -1) < 0) return;
            set = ClientState.organ.name();
            names = new String[]{ClientState.organ.skill1, ClientState.organ.skill2};
        } else {
            Weapon weapon = Weapon.of(mc.player.getMainHandItem());
            if (ClientState.ccg != PlayerData.MEMBER || weapon == null) return;
            set = weapon.name();
            names = new String[]{weapon.skill1, weapon.skill2};
        }
        for (int i = 0; i < 2; i++) {
            int x = width / 2 + 98 + i * 24, y = height - 21;
            int cooldown = i == 0 ? ClientState.cd1 : ClientState.cd2, total = i == 0 ? 60 : 200;
            g.fill(x - 2, y - 2, x + 18, y + 18, 0xCC1A0508);
            g.blit(new ResourceLocation(Carmesim.ID, "textures/gui/skill/" + set.toLowerCase(Locale.ROOT)
                    + "_" + (i + 1) + ".png"), x, y, 0, 0, 16, 16, 16, 16);
            if (cooldown > 0) {
                g.fill(x, y + 16 - 16 * cooldown / total, x + 16, y + 16, 0xAA000000);
                g.drawCenteredString(mc.font, String.valueOf((cooldown + 19) / 20), x + 8, y + 4, 0xFFFFFF);
            }
            g.drawCenteredString(mc.font, KEYS[i + 1].getTranslatedKeyMessage(), x + 8, y - 12, 0xFFD700);
            g.drawString(mc.font, names[i], width / 2 + 96, height - 56 + i * 10, 0xDDDDDD);
        }
    }

    @Mod.EventBusSubscriber(modid = Carmesim.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            for (KeyMapping k : KEYS) event.register(k);
        }

        @SubscribeEvent
        public static void overlay(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("energia", (gui, g, partial, width, height) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.options.hideGui || ClientState.race == Race.NENHUMA) return;
                String title = ClientState.half == 1 ? "Meio-Ghoul" : ClientState.race.label;
                if (ClientState.race == Race.VORAX) title += " - " + ClientState.organ.label;
                skillBar(g, mc, width, height);
                if (mc.player != null) bodyStatus(g, mc, width, height);
                Rank rank = Rank.byXp(ClientState.xp);
                String progress = rank == Rank.ESPECIAL ? ClientState.xp + " XP"
                        : ClientState.xp + "/" + Rank.byIndex(rank.ordinal() + 1).xp + " XP";
                if (ClientState.ccg == PlayerData.MEMBER) title += " - CCG";
                g.drawString(mc.font, title, 8, 8, 0xFFFFFF);
                g.fill(8, 20, 110, 28, 0xAA000000);
                g.fill(9, 21, 9 + ClientState.energy, 27, 0xFFC0102A);
                g.drawString(mc.font, rank.label + "  " + progress, 8, 32, 0xFFD700);
                g.drawString(mc.font, "¥ " + ClientState.money, 8, 68, 0x88FF88);
                if (ClientState.mission != 0) {
                    g.drawString(mc.font, "Missão: " + Missions.name(ClientState.mission) + " "
                            + ClientState.done + "/" + ClientState.goal, 8, 56, 0xAAFFAA);
                }
            });
        }
    }

    @Mod.EventBusSubscriber(modid = Carmesim.ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void limbs(net.minecraftforge.client.event.RenderPlayerEvent.Pre event) {
            LimbRender.hide(event.getRenderer().getModel(), event.getEntity().getId());
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null) return;
            if (ClientState.cd1 > 0) ClientState.cd1--;
            if (ClientState.cd2 > 0) ClientState.cd2--;
            for (int i = 0; i < KEYS.length; i++) {
                while (KEYS[i].consumeClick()) Net.CHANNEL.sendToServer(new Net.Action(i));
            }
        }
    }
}
