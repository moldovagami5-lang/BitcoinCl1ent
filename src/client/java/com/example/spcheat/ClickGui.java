package com.example.spcheat;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class ClickGui extends Screen {
    ClickGui() {
        super(Component.literal("SP Cheat"));
    }

    @Override
    protected void init() {
        int y = 30;
        for (Module m : Module.values()) {
            addRenderableWidget(Button.builder(Component.literal(m.text()), b -> {
                SpCheat.toggle(m);
                b.setMessage(Component.literal(m.text()));
            }).bounds(width / 2 - 75, y, 150, 20).build());
            y += 24;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
