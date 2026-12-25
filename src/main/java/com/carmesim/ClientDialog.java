package com.carmesim;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Tela de conversa. Só existe no cliente. */
public final class ClientDialog extends Screen {
    private final Net.Dialog data;

    private ClientDialog(Net.Dialog data) {
        super(Component.literal(data.name()));
        this.data = data;
    }

    public static void open(Net.Dialog data) {
        Minecraft.getInstance().setScreen(new ClientDialog(data));
    }

    @Override
    protected void init() {
        String[] labels = {"Conversar", "Elogiar", "Presentear", "Boatos",
                data.following() ? "Fique aqui" : "Me acompanhe", "Provocar"};
        for (int i = 0; i < labels.length; i++) {
            int choice = i;
            addRenderableWidget(Button.builder(Component.literal(labels[i]),
                    button -> Net.CHANNEL.sendToServer(new Net.Choice(data.entity(), choice)))
                    .bounds(width / 2 - 122 + (i % 2) * 124, height / 2 + (i / 2) * 22, 120, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Tchau"), button -> onClose())
                .bounds(width / 2 - 60, height / 2 + 70, 120, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        int bond = data.bond();
        String status = bond < 0 ? "Hostil" : bond < 25 ? "Desconhecido" : bond < 50 ? "Conhecido"
                : bond < 75 ? "Amigo" : "Melhor amigo";
        g.drawCenteredString(font, data.name() + " - " + status + " (" + bond + ")", width / 2, height / 2 - 55,
                0xFFD700);
        int y = height / 2 - 38;
        for (var text : font.split(Component.literal(data.line()), 240)) {
            g.drawCenteredString(font, text, width / 2, y, 0xFFFFFF);
            y += 10;
        }
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
