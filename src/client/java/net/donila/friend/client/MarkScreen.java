package net.donila.friend.client;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Отметка;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

@Environment(EnvType.CLIENT)
public final class MarkScreen extends Screen {
    private static final int ШИРИНА = 360;
    private static final int ВЫСОТА = 80;
    private final int номер;
    private MultiLineEditBox поле;
    private String набрано = "";

    private MarkScreen(int номер) {
        super(Component.translatable("mcfriend.mark.title"));
        this.номер = номер;
    }

    public static void открыть(Minecraft игра) {
        int номер = Отметка.следующая();
        McFriend.LOGGER.info("ОТМЕТКА {} | ==== нажал клавишу, {} ====", номер, игра.fpsString);
        IntegratedServer сервер = игра.getSingleplayerServer();
        if (сервер != null) {
            сервер.execute(() -> Отметка.снимок(сервер, номер));
        }

        игра.setScreen(new MarkScreen(номер));
    }

    @Override
    protected void init() {
        if (this.поле != null) {
            this.набрано = this.поле.getValue();
        }

        int ширина = Math.min(360, this.width - 40);
        int слева = (this.width - ширина) / 2;
        int сверху = this.height / 2 - 40;
        this.поле = new MultiLineEditBox(this.font, слева, сверху, ширина, 80, Component.empty(), this.title);
        this.поле.setCharacterLimit(2000);
        this.поле.setValue(this.набрано);
        this.addRenderableWidget(this.поле);
        this.setInitialFocus(this.поле);
        this.addRenderableWidget(
            Button.builder(Component.translatable("mcfriend.mark.save"), кнопка -> this.onClose())
                .bounds(this.width / 2 - 60, сверху + 80 + 8, 120, 20)
                .build()
        );
    }

    @Override
    public boolean keyPressed(int клавиша, int код, int моды) {
        if ((клавиша == 257 || клавиша == 335) && !Screen.hasShiftDown()) {
            this.onClose();
            return true;
        } else {
            return super.keyPressed(клавиша, код, моды);
        }
    }

    @Override
    public void onClose() {
        Отметка.текст(this.номер, this.поле.getValue());
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.displayClientMessage(Component.translatable("mcfriend.mark.saved", this.номер), false);
        }

        super.onClose();
    }

    @Override
    public void render(GuiGraphics холст, int x, int y, float доля) {
        super.render(холст, x, y, доля);
        int сверху = this.поле.getY();
        List<FormattedCharSequence> строки = this.font.split(Component.translatable("mcfriend.mark.hint"), Math.min(360, this.width - 40));
        int где = сверху - 8 - строки.size() * (9 + 1);
        холст.drawCenteredString(this.font, this.title, this.width / 2, где - 9 - 6, 16777215);

        for (FormattedCharSequence строка : строки) {
            холст.drawCenteredString(this.font, строка, this.width / 2, где, 12632256);
            где += 9 + 1;
        }
    }
}
