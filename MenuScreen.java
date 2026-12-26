package ru.alphabet;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private static int rounds = 100, seconds = 7;
    private static boolean hint = true;
    private boolean settings;

    public MenuScreen() { super(Component.literal("Алфавит на блоках")); }

    @Override
    protected void init() {
        if (!settings) {
            button(0, "Начать игру", () -> send(rounds));
            button(1, "Настройки", () -> { settings = true; rebuildWidgets(); });
            button(2, "Остановить игру", () -> send(0));
        } else {
            button(0, "Раундов: " + rounds, () -> { rounds = rounds >= 100 ? 10 : rounds + 10; rebuildWidgets(); });
            button(1, "Секунд на бег: " + seconds, () -> { seconds = seconds >= 15 ? 3 : seconds + 1; rebuildWidgets(); });
            button(2, "Название блока в чате: " + (hint ? "да" : "нет"), () -> { hint = !hint; rebuildWidgets(); });
            button(3, "Назад", () -> { settings = false; rebuildWidgets(); });
        }
    }

    private void button(int row, String text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(width / 2 - 100, height / 2 - 40 + row * 24, 200, 20).build());
    }

    private void send(int count) {
        ClientPlayNetworking.send(new StartPayload(count, seconds, hint));
        onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, height / 2 - 60, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
