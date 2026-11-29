package net.donila.friend.client;

import net.donila.friend.entity.BoryaBag;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

@Environment(EnvType.CLIENT)
public final class BoryaBagScreen extends AbstractContainerScreen<BoryaBag> {
    private static final ResourceLocation СУНДУК = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final String ПОДПИСЬ = "в руке";
    private static final String БРОНЯ = "броня";
    private static final int ВЛЕВО = 12;
    private static final int ВВЕРХ = 18;
    private static final int ВПРАВО = 28;
    private static final int ВНИЗ = 107;

    public BoryaBagScreen(BoryaBag menu, Inventory твой, Component title) {
        super(menu, твой, title);
        this.imageHeight = 204;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        int рядов = 5;
        g.blit(СУНДУК, x, y, 0, 0, this.imageWidth, рядов * 18 + 17);
        g.blit(СУНДУК, x, y + рядов * 18 + 17, 0, 126, this.imageWidth, 96);
        g.fill(x + 7 + 144, y + 17 + 54, x + 7 + 162, y + 17 + 72, -3750202);
        int sx = x + -30;
        int sy = y + 18;
        int л = sx - 12;
        int в = sy - 18;
        int п = sx + 28;
        int н = sy + 107;
        g.fill(л, в, п, н, -16777216);
        g.fill(л + 1, в + 1, п - 1, н - 1, -3750202);
        g.fill(л + 1, в + 1, п - 2, в + 2, -1);
        g.fill(л + 1, в + 1, л + 2, н - 2, -1);
        g.fill(л + 2, н - 2, п - 1, н - 1, -11184811);
        g.fill(п - 2, в + 2, п - 1, н - 1, -11184811);
        g.blit(СУНДУК, sx - 1, sy - 1, 7, 17, 18, 18);

        for (int i = 0; i < 4; i++) {
            g.blit(СУНДУК, sx - 1, y + 48 + i * 18 - 1, 7, 17, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        int ширина = this.font.width("в руке");
        g.drawString(this.font, "в руке", -22 - ширина / 2, 7, -12566464, false);
        ширина = this.font.width("броня");
        g.drawString(this.font, "броня", -22 - ширина / 2, 38, -12566464, false);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        int sx = guiLeft + -30;
        int sy = guiTop + 18;
        boolean наПлашке = mouseX >= sx - 12 && mouseX < sx + 28 && mouseY >= sy - 18 && mouseY < sy + 107;
        return !наПлашке && super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, mouseButton);
    }
}
