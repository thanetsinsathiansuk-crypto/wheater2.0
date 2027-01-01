package com.apocalypse.storm.client;

import com.apocalypse.storm.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {
    public SettingsScreen() {
        super(Component.literal("Apocalypse Storm"));
    }

    @Override
    protected void init() {
        row(height / 2 - 40, Network.FREQUENCY, "Rare", "Normal", "Often");
        row(height / 2 - 10, Network.POWER, "Weak", "Normal", "Strong");
        int x = width / 2 - 105;
        add(x, height / 2 + 20, 103, "Storm ON", Network.ENABLED, 1);
        add(x + 107, height / 2 + 20, 103, "Storm OFF", Network.ENABLED, 0);
    }

    private void row(int y, int type, String... names) {
        for (int i = 0; i < names.length; i++) add(width / 2 - 105 + i * 72, y, 68, names[i], type, i);
    }

    private void add(int x, int y, int w, String name, int type, int value) {
        addRenderableWidget(Button.builder(Component.literal(name), b -> Network.send(type, value))
                .bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, height / 2 - 65, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
