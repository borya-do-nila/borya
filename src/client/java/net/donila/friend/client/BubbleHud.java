package net.donila.friend.client;

import java.util.List;
import net.donila.friend.client.mixin.GuiTexts;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Speaks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class BubbleHud {
    private static BubbleHud.Где где = BubbleHud.Где.НАД_ИНВЕНТАРЁМ;
    private static final double ДАЛЕКО = 24.0;
    private static final double МИМО = 40.0;
    private static final int НАД_НИЗОМ = 62;
    private static final int ШИРИНА = 220;
    private static final int БЕЛЫЙ = -1;
    private static final int ФОН = Integer.MIN_VALUE;
    private static double поднята;
    private static long поднятаВ;

    private BubbleHud() {
    }

    public static BubbleHud.Где где() {
        return где;
    }

    public static void где(BubbleHud.Где выбор) {
        где = выбор;
    }

    public static boolean надГоловой() {
        return где != BubbleHud.Где.НАД_ИНВЕНТАРЁМ;
    }

    public static void draw(GuiGraphics холст) {
        Minecraft игра = Minecraft.getInstance();
        if (игра.player != null && игра.level != null && !игра.options.hideGui) {
            Entity говорящий = найти(игра.player);
            if (говорящий != null) {
                String текст = ((Speaks)говорящий).bubble().текст();
                Font шрифт = игра.font;
                List<FormattedCharSequence> строки = шрифт.split(Component.literal(текст), 220);
                if (!строки.isEmpty()) {
                    int середина = холст.guiWidth() / 2;
                    int низ = холст.guiHeight() - 62 - (int)Math.round(подъём(игра, холст.guiHeight(), 9));

                    for (int i = строки.size() - 1; i >= 0; i--) {
                        FormattedCharSequence строка = строки.get(i);
                        int ширина = шрифт.width(строка);
                        int x = середина - ширина / 2;
                        int y = низ - (строки.size() - 1 - i) * (9 + 2);
                        холст.fill(x - 3, y - 2, x + ширина + 3, y + 9, Integer.MIN_VALUE);
                        холст.drawString(шрифт, строка, x, y, -1, true);
                    }
                }
            }
        }
    }

    private static double подъём(Minecraft игра, int высота, int строка) {
        double нужно = 0.0;
        int верх = высота - 62 - 2;
        int низПлашки = высота - 62 + строка;
        GuiTexts гуи = (GuiTexts)игра.gui;
        if (гуи.mcfriend$таймерИмени() > 0 && !гуи.mcfriend$предметИмени().isEmpty()) {
            int имя = высота - 59 + (игра.gameMode != null && !игра.gameMode.canHurtPlayer() ? 14 : 0);
            if (низПлашки > имя - 3 && верх < имя + строка + 2) {
                нужно = Math.max(нужно, низПлашки - (имя - 3));
            }
        }

        if (гуи.mcfriend$таймерСтроки() > 0) {
            int строкаДействия = высота - 68 - 4;
            if (низПлашки - нужно > строкаДействия - 4 && верх - нужно < строкаДействия + строка + 2) {
                нужно = низПлашки - (строкаДействия - 4);
            }
        }

        long сейчас = Util.getMillis();
        double шаг = Math.min(1.0, (сейчас - поднятаВ) / 1000.0);
        поднятаВ = сейчас;
        поднята = поднята + (нужно - поднята) * (1.0 - Math.exp(-шаг / 0.08));
        if (Math.abs(нужно - поднята) < 0.3) {
            поднята = нужно;
        }

        return поднята;
    }

    private static Entity найти(Player игрок) {
        Entity лучший = null;
        double ближе = 576.0;

        for (Entity рядом : игрок.level().getEntities(игрок, игрок.getBoundingBox().inflate(24.0))) {
            if (рядом instanceof Speaks говорит && рядом instanceof LivingEntity) {
                Bubble облако = говорит.bubble();
                String текст = облако.текст();
                if (текст != null && !текст.isEmpty() && (где != BubbleHud.Где.НАД_ГОЛОВОЙ || !смотрит(игрок, рядом))) {
                    double даль = игрок.distanceToSqr(рядом);
                    if (даль < ближе) {
                        ближе = даль;
                        лучший = рядом;
                    }
                }
            }
        }

        return лучший;
    }

    private static boolean смотрит(Player игрок, Entity кто) {
        Vec3 куда = игрок.getViewVector(1.0F).normalize();
        Vec3 туда = кто.getEyePosition().subtract(игрок.getEyePosition());
        double длина = туда.length();
        if (длина < 1.0E-4) {
            return true;
        }

        double косинус = куда.dot(туда.scale(1.0 / длина));
        double угол = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, косинус))));
        return угол > 40.0 ? false : игрок.hasLineOfSight(кто);
    }

    @Environment(EnvType.CLIENT)
    public enum Где {
        НАД_ГОЛОВОЙ,
        НАД_ИНВЕНТАРЁМ,
        И_ТАМ_И_ТАМ;
    }
}
