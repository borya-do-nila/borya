package net.donila.friend.talk;

import java.util.Map;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Wood;
import net.minecraft.resources.ResourceLocation;

public final class Remark {
    public static final double ИСПУГ_БЛИЖЕ = 8.0;
    private static final Set<ResourceLocation> СРОЧНО = Set.of(
        Lines.БОЙ_КРИПЕР,
        Lines.БОЙ_СЗАДИ,
        Lines.БОЙ_СТРЕЛЯЕТ,
        Lines.БОЙ_В_ДОМЕ,
        Lines.БОЙ_БРОСАЮ,
        Lines.БОЙ_ИЗВИНИ,
        Lines.БОЙ_КРИПЕР_ЦЕЛ,
        Lines.БОЙ_КРИПЕР_ЗАДЕЛО
    );
    private static final Set<ResourceLocation> ДРАКА = Set.of(
        Lines.БОЙ_ДЕРУСЬ,
        Lines.БОЙ_ПОМОГАЮ,
        Lines.БОЙ_СЛОМАЛОСЬ,
        Lines.БОЙ_СТРЕЛ_НЕТ,
        Lines.БОЙ_МИМО,
        Lines.БОЙ_В_ЩИТ,
        Lines.БОЙ_КРИПЕР_ОТСКОК,
        Lines.БОЙ_КРИПЕР_ЩИТ
    );
    private static final Set<ResourceLocation> В_БОЮ = Set.of(
        Lines.БОЙ_ЗАМЕТИЛ,
        Lines.БОЙ_К_ТЕБЕ,
        Lines.БОЙ_ЗА_СПИНОЙ,
        Lines.БОЙ_ДОМОЙ,
        Lines.БОЙ_СПАССЯ,
        Lines.БОЙ_СЗАДИ,
        Lines.БОЙ_ДЕРЖИСЬ,
        Lines.БОЙ_РАНЕН,
        Lines.БОЙ_НА_СТОЛБЕ,
        Lines.БОЙ_В_ДОМЕ,
        Lines.БОЙ_НОРА,
        Lines.БОЙ_КРИПЕР,
        Lines.БОЙ_СТРЕЛЯЕТ
    );

    private Remark() {
    }

    public static boolean сказать(BoryaEntity who, ResourceLocation вид, Object чья) {
        return сказать(who, вид, чья, Set.of());
    }

    public static boolean сказать(BoryaEntity who, ResourceLocation вид, Object чья, Set<String> есть) {
        return сказать(who, вид, чья, есть, Set.of());
    }

    public static boolean сказать(BoryaEntity who, ResourceLocation вид, Object чья, Set<String> есть, Set<String> нужно) {
        return сказать(who, вид, чья, есть, нужно, Map.of());
    }

    public static boolean сказать(BoryaEntity who, ResourceLocation вид, Object чья, Set<String> есть, Set<String> нужно, Map<String, String> слова) {
        return сказать(who, вид, чья, есть, нужно, слова, null, null);
    }

    public static boolean сказать(
        BoryaEntity who, ResourceLocation вид, Object чья, Set<String> есть, Set<String> нужно, Map<String, String> слова, String взгляд, String голос
    ) {
        long сейчас = who.level().getGameTime();
        if (!Lines.знаем(вид) || !who.said().можно(вид, сейчас) || who.злитсяМолчит(чья) || who.молчитБезТебя()) {
            return false;
        }

        if (чья instanceof Wood && who.дрова() != null && who.дрова().себе && вид.getPath().startsWith("wood_")) {
            return false;
        }

        boolean бой = В_БОЮ.contains(вид);
        boolean драка = ДРАКА.contains(вид);
        if (!бой || СРОЧНО.contains(вид) || !who.said().паузаБоя(сейчас) && !who.bubble().говорит()) {
            if (!драка || !who.said().паузаДраки(сейчас) && !who.bubble().говорит()) {
                Lines.Фраза фраза = Lines.про(вид, who, who.met(), who.getRandom(), есть, нужно);
                if (фраза.пусто()) {
                    return false;
                }

                фраза = фраза.подставить(слова);
                if (взгляд != null || голос != null) {
                    фраза = фраза.тон(взгляд, голос);
                }

                if (бой && !Lines.БОЙ_СЗАДИ.equals(вид) && !who.враги().рядом(who, 8.0)) {
                    фраза = фраза.безИспуга();
                }

                who.said().сказал(вид, сейчас);
                who.met().встретил(вид);
                if (бой || драка || СРОЧНО.contains(вид) || Lines.БОЙ_ПОБЕДИЛ.equals(вид)) {
                    who.said().сказалВБою(сейчас);
                }

                if (СРОЧНО.contains(вид) || Lines.ГОРИТ.equals(вид)) {
                    who.bubble().замолчать();
                }

                who.bubble().сказатьСЛицом(фраза, чья, вид.getPath());
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}
