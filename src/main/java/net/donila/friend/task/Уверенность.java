package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

final class Уверенность {
    static final double ЗАПАС = 10.0;
    static final double СЧИТАЕТ = 16.0;
    static final double НА_ТЕБЕ = 5.0;
    static final double НА_ТЕБЕ_НЕ_ИЗ_ТАБЛИЦЫ = 2.0;
    static final double НЕ_ИЗ_ТАБЛИЦЫ = 50.0;
    static final double НИКОГДА = 1000.0;
    private static final float ВЕСЬ_ЗАПАС_ОТ = 0.75F;
    private static final double СЛЕДУЮЩИЙ_ПРИ_РАЗМАХЕ = 0.6666666666666666;
    private static final double КРИПЕР_У_ДОМА = 12.0;
    static final double НЕЙТРАЛЬНЫЙ_ОТ = 5.0;
    static final double УВЕРЕННЫЙ_ОТ = 10.0;

    static double вес(Mob м, boolean незеритВесь) {
        EntityType<?> т = м.getType();
        if (т != EntityType.BEE
            && т != EntityType.WARDEN
            && т != EntityType.WITHER
            && т != EntityType.ENDER_DRAGON
            && т != EntityType.ELDER_GUARDIAN
            && т != EntityType.PHANTOM) {
            if (м instanceof Slime слизень && !(м instanceof MagmaCube)) {
                return слизень.getSize() >= 4 ? 8.0 : 2.0;
            } else {
                if (т == EntityType.SILVERFISH || т == EntityType.ENDERMITE || т == EntityType.GOAT) {
                    return 2.0;
                }

                if (т == EntityType.SPIDER || т == EntityType.WOLF) {
                    return 4.0;
                }

                if (т != EntityType.SKELETON && т != EntityType.STRAY && т != EntityType.BOGGED && т != EntityType.PILLAGER) {
                    if (т == EntityType.DROWNED && м.getMainHandItem().is(Items.TRIDENT)) {
                        return незеритВесь ? 15.0 : 1000.0;
                    }

                    if (т == EntityType.CREEPER) {
                        return Снаряжение.навыкКрипера() ? 12.0 : 1000.0;
                    }

                    if (т != EntityType.ZOMBIE && т != EntityType.HUSK && т != EntityType.ZOMBIE_VILLAGER && т != EntityType.DROWNED) {
                        if (т == EntityType.CAVE_SPIDER) {
                            return 8.0;
                        } else if (т == EntityType.WITCH
                            || т == EntityType.POLAR_BEAR
                            || т == EntityType.GUARDIAN
                            || т == EntityType.ZOMBIFIED_PIGLIN
                            || т == EntityType.VEX) {
                            return 16.0;
                        } else {
                            return т != EntityType.VINDICATOR && т != EntityType.ENDERMAN && т != EntityType.EVOKER ? 50.0 : 30.0;
                        }
                    } else {
                        return м instanceof Zombie зомби && зомби.isBaby() ? 8.0 : 6.0;
                    }
                } else {
                    return Снаряжение.навыкСкелетов() ? 15.0 : 1000.0;
                }
            }
        } else {
            return 1000.0;
        }
    }

    static boolean вплотную(Mob м) {
        EntityType<?> т = м.getType();
        return !Enemies.стрелок(м)
            && т != EntityType.WITCH
            && т != EntityType.CREEPER
            && т != EntityType.GUARDIAN
            && т != EntityType.EVOKER
            && (т != EntityType.DROWNED || !м.getMainHandItem().is(Items.TRIDENT));
    }

    static double запас(BoryaEntity who) {
        return запас(who, false, null);
    }

    static double запас(BoryaEntity who, boolean стрелки, Mob цель) {
        float доля = who.getHealth() / who.getMaxHealth();
        return (10.0 + Снаряжение.бонус(who, стрелки, цель)) * (доля > 0.75F ? 1.0F : доля);
    }

    static boolean стрелкиВСчёте(BoryaEntity who, Mob цель) {
        if (цель != null && Enemies.стрелок(цель)) {
            return true;
        }

        Enemies враги = who.враги();

        for (Mob м : враги.злые()) {
            if (м.isAlive() && м.distanceTo(who) <= 16.0 && враги.знает(м) && Enemies.стрелок(м)) {
                return true;
            }
        }

        return false;
    }

    static double сумма(BoryaEntity who, Mob цель) {
        double сумма = 0.0;
        double самый = цель == null ? 0.0 : сколько(who, цель);
        Enemies враги = who.враги();

        for (Mob м : враги.злые()) {
            if (м.isAlive() && м != цель && !(м.distanceTo(who) > 16.0) && враги.знает(м)) {
                сумма += сколько(who, м);
                самый = Math.max(самый, сколько(who, м));
            }
        }

        сумма = цель == null ? сумма : сумма + сколько(who, цель);
        return Снаряжение.умеетРазмах(who) ? самый + (сумма - самый) * 0.6666666666666666 : сумма;
    }

    private static double сколько(BoryaEntity who, Mob м) {
        double вес = вес(м, Снаряжение.незеритВесь(who));
        return Threat.наКого(м) instanceof Player && вплотную(м) ? вес / (вес == 50.0 ? 2.0 : 5.0) : вес;
    }

    static boolean осилит(BoryaEntity who, Mob цель) {
        return сумма(who, цель) <= запас(who, стрелкиВСчёте(who, цель), цель);
    }

    static Set<String> метки(BoryaEntity who, Mob цель) {
        Set<String> метки = new HashSet<>(Enemies.про(цель));
        Enemies враги = who.враги();
        int ещё = 0;
        boolean разные = false;

        for (Mob м : враги.злые()) {
            if (м.isAlive() && м != цель && м.distanceTo(who) <= 16.0 && враги.знает(м)) {
                ещё++;
                разные |= м.getType() != цель.getType();
            }
        }

        if (ещё > 0) {
            метки.add("много");
        }

        if (разные) {
            метки.add("разные");
        }

        if (цель instanceof Drowned) {
            метки.add(цель.isInWater() ? "в воде" : "на суше");
        }

        if (who.level() instanceof ServerLevel мир && мир.isVillage(who.blockPosition())) {
            метки.add("в деревне");
        }

        HomeMemory.Дом дом = who.дом().дом();
        if (цель instanceof Creeper && дом != null && Math.hypot(цель.getX() - дом.x(), цель.getZ() - дом.z()) <= 12.0) {
            метки.add("у дома");
        }

        метки.add(тон(сильнее(who, цель)));
        if (who.getMainHandItem().isEmpty()) {
            метки.add("кулаки");
        }

        return метки;
    }

    static double сильнее(BoryaEntity who, Mob цель) {
        return запас(who, стрелкиВСчёте(who, цель), цель) - сумма(who, цель);
    }

    static String тон(double сильнее) {
        return сильнее >= 10.0 ? "уверенный" : (сильнее >= 5.0 ? "нейтральный" : "неуверенный");
    }

    static String тонДоДраки(BoryaEntity who, Mob цель) {
        boolean дерётся = (Fight.всегда || OpenSkills.бой()) && !who.getTags().contains("mcfriend.без_драки");
        return дерётся ? тон(сильнее(who, цель)) : "неуверенный";
    }

    private Уверенность() {
    }
}
