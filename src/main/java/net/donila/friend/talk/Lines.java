package net.donila.friend.talk;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.face.Trick;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Structures;
import net.donila.friend.task.Enemies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.npc.WanderingTrader;

public final class Lines {
    private static final String МУРЧИТ = "мурчит";
    private static final String МУРЧИТ_СЛОВО = "(мурчит)";
    private static final Pattern ПАУЗА = Pattern.compile("^пауза\\s+(\\d+(?:[.,]\\d+)?)$");
    private static final String ТЕБЕ = "тебе";
    private static final String ХРАБРИТСЯ = "храбрится";
    private static final String ПРЯЧЕТСЯ = "прячется";
    private static final String ПОД_КРОВАТЬ = "под кровать";
    private static final String НА_ВЕЩИ = "смотрит на вещи";
    private static final String ВЕНА = "вена";
    private static final String НА_РЕЛЬСЫ = "на рельсы";
    private static final Set<String> ПОВАДКИ = Set.of(
        "пятится", "не моргает", "тебе", "храбрится", "прячется", "под кровать", "смотрит на вещи", "вена", "на рельсы"
    );
    private static final Set<String> ОБСТАНОВКА = обстановка();
    private static final String МОРГНУТЬ = "моргнуть";
    private static final Set<String> УСЛОВИЯ = Set.of(
        "нет других",
        "впервые",
        "уже видел",
        "один раз",
        "есть шерсть",
        "стриженая",
        "ручной",
        "дикий",
        "сидит",
        "не сидит",
        "с торговцем",
        "без торговца",
        "встречал торговца",
        "не встречал торговца",
        "первой",
        "летает",
        "висит",
        "в снегу",
        "не в снегу",
        "высоко",
        "полнолуние",
        "близко",
        "рядом",
        "видел",
        "у реки",
        "есть кровать",
        "нет кровати",
        "есть укрытие",
        "под крышей",
        "не под крышей",
        "нарочно",
        "случайно"
    );
    private static final ResourceLocation ТОРГОВЕЦ = ResourceLocation.withDefaultNamespace("wandering_trader");
    public static final ResourceLocation СОЛНЦЕ = McFriend.id("sun");
    public static final ResourceLocation ЛУНА = McFriend.id("moon");
    public static final ResourceLocation МЫСЛЬ = McFriend.id("thought");
    public static final ResourceLocation УСТАВИЛСЯ = McFriend.id("stare");
    public static final ResourceLocation РЫБА_В_ДЕЛЕ = McFriend.id("fish_in");
    public static final ResourceLocation ВЗРЫВ = McFriend.id("boom");
    public static final ResourceLocation МОЛНИЯ = McFriend.id("lightning");
    public static final ResourceLocation СПРЯТАЛСЯ = McFriend.id("lightning_hid");
    public static final ResourceLocation КРОВАТЬ = McFriend.id("lightning_bed");
    public static final ResourceLocation ФИТИЛЬ = McFriend.id("fuse");
    public static final ResourceLocation ПОСЛЕ_ФИТИЛЯ = McFriend.id("fuse_after");
    public static final ResourceLocation ПЕРЕД_ВОДОЙ = McFriend.id("water_before");
    public static final ResourceLocation ПЛЮХ = McFriend.id("water_in");
    public static final ResourceLocation ВЫЛЕЗ = McFriend.id("water_out");
    public static final ResourceLocation ДОМ_НАЧАЛ = McFriend.id("home_start");
    public static final ResourceLocation ДОМОЙ_ИДУ = McFriend.id("go_home");
    public static final ResourceLocation ДОМОЙ_ЗЛОЙ = McFriend.id("go_home_angry");
    public static final ResourceLocation ДОМОЙ_БЕЗ_СИЛ = McFriend.id("go_home_tired");
    public static final ResourceLocation ПЕРВАЯ_ФРАЗА = McFriend.id("first_meet");
    public static final ResourceLocation ДОМ_ПОЧТИ = McFriend.id("home_almost");
    public static final ResourceLocation ДОМ_СТАЛ = McFriend.id("home_done");
    public static final ResourceLocation ДОЖДЬ_НАЧАЛСЯ = McFriend.id("rain_start");
    public static final ResourceLocation ДОЖДЬ_БЕЖИТ = McFriend.id("rain_run");
    public static final ResourceLocation ДОЖДЬ_УКРЫЛСЯ = McFriend.id("rain_hid");
    public static final ResourceLocation ДОЖДЬ_ДОМА = McFriend.id("rain_home");
    public static final ResourceLocation ДОЖДЬ_НЕГДЕ = McFriend.id("rain_none");
    public static final ResourceLocation ДОЖДЬ_ЖДЁТ = McFriend.id("rain_wait");
    public static final ResourceLocation ДОЖДЬ_КОНЧИЛСЯ = McFriend.id("rain_end");
    public static final ResourceLocation СНЕГ = McFriend.id("snow");
    public static final ResourceLocation СПОКОЙНОЙ_НОЧИ = McFriend.id("goodnight");
    public static final ResourceLocation ЖИТЕЛЬ_В_КРОВАТИ = McFriend.id("bed_villager");
    public static final ResourceLocation ЖИТЕЛЬ_В_ЧУЖОЙ = McFriend.id("bed_villager_other");
    public static final ResourceLocation ВСТАЛ_ЗА_ТОБОЙ = McFriend.id("bed_follow_up");
    public static final ResourceLocation УСТАЛ = McFriend.id("tired");
    public static final ResourceLocation ЖДУ_НОЧИ = McFriend.id("tired_wait");
    public static final ResourceLocation БЕЗ_СИЛ = McFriend.id("no_strength");
    public static final ResourceLocation НЕ_ПОЙДУ = McFriend.id("refuse_order");
    public static final ResourceLocation ОЧНУЛСЯ = McFriend.id("woke_faint");
    public static final ResourceLocation РАЗБУДИЛ = McFriend.id("woke_by_you");
    public static final ResourceLocation СПЛЮ_ДНЁМ = McFriend.id("sleep_day");
    public static final ResourceLocation НЕТ_КРОВАТИ = McFriend.id("no_bed");
    public static final ResourceLocation НЕТ_ДОМА = McFriend.id("no_home");
    public static final ResourceLocation СПАТЬ_ПОД_ДОЖДЁМ = McFriend.id("sleep_rain");
    public static final ResourceLocation УДАРИЛИ_СОННОГО = McFriend.id("woke_hit");
    public static final ResourceLocation В_ВОДЕ_БЕЗ_СИЛ = McFriend.id("water_weak");
    public static final ResourceLocation КРОВАТЬ_СЛОМАЛИ = McFriend.id("bed_broken");
    public static final ResourceLocation МОКНУ = McFriend.id("bed_wet");
    public static final ResourceLocation МОКНУ_БЕЗ_СИЛ = McFriend.id("bed_wet_tired");
    public static final ResourceLocation КРОВАТЬ_ЗАНЯЛ = McFriend.id("bed_taken");
    public static final ResourceLocation УСТУПИЛ = McFriend.id("bed_yield");
    public static final ResourceLocation ИДУ_ЗА_ТОБОЙ = McFriend.id("follow_me");
    public static final ResourceLocation ЗА_МНОЙ_ХВАТИТ = McFriend.id("follow_release");
    public static final ResourceLocation ДАЛ_СДАЧИ = McFriend.id("hit_back");
    public static final ResourceLocation ЗЛЮСЬ = McFriend.id("angry_refuse");
    public static final ResourceLocation ШАХТА_НЕ_ПОЛЕЗУ = McFriend.id("follow_mine_stop");
    public static final ResourceLocation ШАХТА_ДОМОЙ = McFriend.id("follow_mine_home");
    public static final ResourceLocation ШАХТА_ВЫШЕЛ = McFriend.id("follow_mine_out");
    public static final ResourceLocation НЕ_ДОГНАЛ = McFriend.id("hit_back_missed");
    public static final ResourceLocation ОТСТАЛ = McFriend.id("left_behind");
    public static final ResourceLocation НОВАЯ_КРОВАТЬ = McFriend.id("bed_new");
    public static final String КОЛЕСОМ = "колесом";
    public static final String САМ = "сам";
    public static final ResourceLocation КРОВАТЬ_СМЕНИЛАСЬ_В_ПУТИ = McFriend.id("bed_changed_way");
    public static final ResourceLocation КРОВАТЬ_УЖЕ_НЕ_МОЯ = McFriend.id("bed_changed_here");
    public static final ResourceLocation КРОВАТЬ_НЕ_ПРОЙТИ = McFriend.id("bed_unreachable");
    public static final ResourceLocation ИДУ_СПАТЬ = McFriend.id("bed_go");
    public static final ResourceLocation УТРО = McFriend.id("morning");
    public static final ResourceLocation НЕ_ВЫСПАЛСЯ = McFriend.id("woke_tired");
    public static final ResourceLocation ПРОМОК_ВО_СНЕ = McFriend.id("woke_wet");
    public static final ResourceLocation ДВОЙНАЯ = McFriend.id("bed_double");
    public static final ResourceLocation НЕСУ_КРОВАТЬ = McFriend.id("bed_carry");
    public static final ResourceLocation НЕСУ_А_ТЫ_ЗОВЁШЬ = McFriend.id("bed_carry_follow");
    public static final ResourceLocation ДРОВА_ИДУ = McFriend.id("wood_start");
    public static final ResourceLocation ДРОВА_НЕТ_ТОПОРА = McFriend.id("wood_no_axe");
    public static final ResourceLocation ДРОВА_ВЗЯЛ_ТОПОР = McFriend.id("wood_axe_got");
    public static final ResourceLocation ДРОВА_СПАСИБО_А_ТОПОР = McFriend.id("wood_thanks_more");
    public static final ResourceLocation ДРОВА_РУКАМИ = McFriend.id("wood_by_hand");
    public static final ResourceLocation ДРОВА_ДРУГАЯ_ПОРОДА = McFriend.id("wood_other_kind");
    public static final ResourceLocation ДРОВА_МОЖНО_ТВОЁ = McFriend.id("wood_ask_yours");
    public static final ResourceLocation ДРОВА_МОЖНО = McFriend.id("wood_ask_yes");
    public static final ResourceLocation ДРОВА_НЕЛЬЗЯ = McFriend.id("wood_ask_no");
    public static final ResourceLocation ДРОВА_ДЕРЖИ = McFriend.id("wood_give");
    public static final ResourceLocation ДРОВА_ЯБЛОКО = McFriend.id("wood_apple");
    public static final ResourceLocation ДРОВА_В_СУНДУКЕ = McFriend.id("wood_in_chest");
    public static final ResourceLocation ДРОВА_ИЗ_СУНДУКА = McFriend.id("wood_from_chest");
    public static final ResourceLocation ДРОВА_ПРИ_ВСТРЕЧЕ = McFriend.id("wood_met_give");
    public static final ResourceLocation ДРОВА_ИЩУ_ДАЛЬШЕ = McFriend.id("wood_search_far");
    public static final ResourceLocation ДРОВА_НЕ_НАШЁЛ = McFriend.id("wood_none");
    public static final ResourceLocation ДРОВА_ТОПОР_СЛОМАЛСЯ = McFriend.id("wood_axe_broke");
    public static final ResourceLocation ДРОВА_БЕЗ_СИЛ = McFriend.id("wood_tired_refuse");
    public static final ResourceLocation ДРОВА_УСТАЛ = McFriend.id("wood_tired_stop");
    public static final ResourceLocation ДРОВА_ВЫСПАЛСЯ = McFriend.id("wood_rested_give");
    public static final ResourceLocation ДРОВА_ДОЖДЬ = McFriend.id("wood_rain_refuse");
    public static final ResourceLocation ДРОВА_ДОЖДЬ_ПОШЁЛ = McFriend.id("wood_rain_stop");
    public static final ResourceLocation ДРОВА_ПРЯЧУСЬ = McFriend.id("wood_rain_hide");
    public static final ResourceLocation ДРОВА_УКРЫТИЕ_ДЕРЖИ = McFriend.id("wood_rain_shelter_give");
    public static final ResourceLocation ДРОВА_ДОЖДЬ_ДЕРЖИ = McFriend.id("wood_rain_near_give");
    public static final ResourceLocation ДРОВА_НОЧЬЮ = McFriend.id("wood_night");
    public static final ResourceLocation ДРОВА_ПОМОГУ = McFriend.id("wood_help_offer");
    public static final ResourceLocation ДРОВА_БЕРУСЬ_РЯДОМ = McFriend.id("wood_help_start");
    public static final ResourceLocation ДРОВА_ПОМОГ_ДЕРЖИ = McFriend.id("wood_help_give");
    public static final ResourceLocation ДРОВА_ЗЛЮСЬ = McFriend.id("wood_angry");
    public static final ResourceLocation ДРОВА_НЕ_ПОДНЯЛ = McFriend.id("wood_bag_full");
    public static final ResourceLocation ДРОВА_УЖЕ = McFriend.id("wood_already");
    public static final ResourceLocation ДРОВА_УЖЕ_ПОМОГАЮ = McFriend.id("wood_help_already");
    public static final ResourceLocation ДРОВА_ОТДАМ_СНОВА = McFriend.id("wood_give_again");
    public static final ResourceLocation ДРОВА_БРОСАЮ_СНИЗУ = McFriend.id("wood_toss_from");
    public static final ResourceLocation ДРОВА_БРОСАЮ_ОТСЮДА = McFriend.id("wood_toss_level");
    public static final ResourceLocation ДРОВА_СПУСКАЙСЯ = McFriend.id("wood_come_down");
    public static final ResourceLocation ДРОВА_МЕСТО_ЕСТЬ = McFriend.id("wood_bag_free");
    public static final ResourceLocation ДРОВА_ЕЩЁ_А_В_СУНДУКЕ = McFriend.id("wood_more_chest");
    public static final ResourceLocation ДРОВА_БОЛЬШЕ_НЕТ = McFriend.id("wood_ran_out");
    public static final ResourceLocation ДРОВА_НЕ_УМЕЮ = McFriend.id("wood_axe_too_good");
    public static final ResourceLocation ДРОВА_ПОДОЖДУ = McFriend.id("wood_help_wait");
    public static final ResourceLocation ДРОВА_ДЕРЕВЬЕВ_НЕТ = McFriend.id("wood_help_no_trees");
    public static final ResourceLocation ДРОВА_ДАЛЕКО = McFriend.id("wood_help_far");
    public static final ResourceLocation ДРОВА_ТЫ_УБЕЖАЛ = McFriend.id("wood_help_ran_off");
    public static final ResourceLocation ДРОВА_ТЫ_УШЁЛ = McFriend.id("wood_help_follow_give");
    public static final ResourceLocation ДРОВА_ТЫ_ЗАБРАЛ = McFriend.id("wood_chest_taken");
    public static final ResourceLocation ЗАМУРОВАН_ЗАЧЕМ = McFriend.id("walled_why");
    public static final ResourceLocation ЗАМУРОВАН_ЛОМАЮ = McFriend.id("walled_break");
    public static final ResourceLocation ЗАМУРОВАН_ЗЛЮСЬ = McFriend.id("walled_refuse");
    public static final ResourceLocation ЗАМУРОВАН_ДРОВА_ЗЛЮСЬ = McFriend.id("walled_wood_refuse");
    public static final ResourceLocation ЗАМУРОВАН_УКРЫТИЕ = McFriend.id("walled_shelter");
    public static final ResourceLocation ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ = McFriend.id("walled_warn");
    public static final ResourceLocation ЗАМУРОВАН_УХОЖУ = McFriend.id("walled_leave");
    public static final ResourceLocation ВОДА_СТОЛКНУЛ = McFriend.id("push_water");
    public static final ResourceLocation ВОДА_ЗЛЮСЬ = McFriend.id("push_refuse");
    public static final ResourceLocation ВОДА_ДРОВА_ЗЛЮСЬ = McFriend.id("push_wood_refuse");
    public static final ResourceLocation ЦЕННОЕ = McFriend.id("gift_valuable");
    public static final ResourceLocation ДРОВА_НЕ_УСПЕЛ = McFriend.id("wood_help_follow_empty");
    public static final ResourceLocation ДРОВА_ДОРУБЛЮ = McFriend.id("wood_resume");
    public static final ResourceLocation ДРОВА_ХВАТИТ = McFriend.id("wood_enough");
    public static final Set<ResourceLocation> ДРОВА = Set.of(
        ДРОВА_ИДУ,
        ДРОВА_НЕТ_ТОПОРА,
        ДРОВА_ВЗЯЛ_ТОПОР,
        ДРОВА_СПАСИБО_А_ТОПОР,
        ДРОВА_РУКАМИ,
        ДРОВА_ДРУГАЯ_ПОРОДА,
        ДРОВА_МОЖНО_ТВОЁ,
        ДРОВА_МОЖНО,
        ДРОВА_НЕЛЬЗЯ,
        ДРОВА_ДЕРЖИ,
        ДРОВА_ЯБЛОКО,
        ДРОВА_В_СУНДУКЕ,
        ДРОВА_ИЗ_СУНДУКА,
        ДРОВА_ПРИ_ВСТРЕЧЕ,
        ДРОВА_ИЩУ_ДАЛЬШЕ,
        ДРОВА_НЕ_НАШЁЛ,
        ДРОВА_ТОПОР_СЛОМАЛСЯ,
        ДРОВА_БЕЗ_СИЛ,
        ДРОВА_УСТАЛ,
        ДРОВА_ВЫСПАЛСЯ,
        ДРОВА_ДОЖДЬ,
        ДРОВА_ДОЖДЬ_ПОШЁЛ,
        ДРОВА_ПРЯЧУСЬ,
        ДРОВА_УКРЫТИЕ_ДЕРЖИ,
        ДРОВА_ДОЖДЬ_ДЕРЖИ,
        ДРОВА_НОЧЬЮ,
        ДРОВА_ПОМОГУ,
        ДРОВА_БЕРУСЬ_РЯДОМ,
        ДРОВА_ПОМОГ_ДЕРЖИ,
        ДРОВА_ЗЛЮСЬ,
        ДРОВА_НЕ_ПОДНЯЛ,
        ДРОВА_УЖЕ,
        ДРОВА_ДОРУБЛЮ,
        ДРОВА_ХВАТИТ,
        ДРОВА_УЖЕ_ПОМОГАЮ,
        ДРОВА_ОТДАМ_СНОВА,
        ДРОВА_БРОСАЮ_СНИЗУ,
        ДРОВА_БРОСАЮ_ОТСЮДА,
        ДРОВА_СПУСКАЙСЯ,
        ДРОВА_МЕСТО_ЕСТЬ,
        ДРОВА_ЕЩЁ_А_В_СУНДУКЕ,
        ДРОВА_БОЛЬШЕ_НЕТ,
        ДРОВА_НЕ_УМЕЮ,
        ДРОВА_ПОДОЖДУ,
        ДРОВА_ДЕРЕВЬЕВ_НЕТ,
        ДРОВА_ДАЛЕКО,
        ДРОВА_ТЫ_УБЕЖАЛ,
        ДРОВА_ТЫ_УШЁЛ,
        ДРОВА_НЕ_УСПЕЛ,
        ДРОВА_ТЫ_ЗАБРАЛ
    );
    public static final ResourceLocation УСТАЛ_ЗА_ТОБОЙ = McFriend.id("tired_follow");
    public static final String БОДРЫЙ = "бодрый";
    public static final String УСТАВШИЙ = "уставший";
    public static final String БЕЗ_СИЛ_МЕТКА = "без сил";
    public static final String ЛЁГ_С_ТОБОЙ = "лёг с тобой";
    public static final String В_ОБМОРОКЕ = "в обмороке";
    public static final String ДОМ_ДАЛЕКО = "дом далеко";
    public static final String КРОВАТИ_НЕТ = "кровати нет";
    public static final String СВОЯ = "своя";
    public static final String ТВОЯ = "твоя";
    public static final String НИЧЬЯ = "ничья";
    public static final ResourceLocation ПАДАЮ = McFriend.id("faint_fall");
    public static final ResourceLocation ГРОЗА_ДНЁМ = McFriend.id("sleep_storm");
    public static final List<String> ЭНЕРГИЯ_МЕТКИ = List.of("энергия 0-3", "энергия 3-5", "энергия 5-7", "энергия 7-9", "энергия 9-10");
    public static final ResourceLocation БОЙ_ЗАМЕТИЛ = McFriend.id("foe_seen");
    public static final ResourceLocation БОЙ_К_ТЕБЕ = McFriend.id("foe_to_you");
    public static final ResourceLocation БОЙ_ЗА_СПИНОЙ = McFriend.id("foe_behind");
    public static final ResourceLocation БОЙ_ДОМОЙ = McFriend.id("foe_home");
    public static final ResourceLocation БОЙ_СПАССЯ = McFriend.id("foe_safe");
    public static final ResourceLocation БОЙ_СЗАДИ = McFriend.id("foe_warn");
    public static final ResourceLocation БОЙ_ДЕРЖИСЬ = McFriend.id("foe_cheer");
    public static final ResourceLocation БОЙ_РАНЕН = McFriend.id("foe_hurt");
    public static final ResourceLocation БОЙ_НА_СТОЛБЕ = McFriend.id("foe_pillar");
    public static final ResourceLocation БОЙ_В_ДОМЕ = McFriend.id("foe_in_house");
    public static final ResourceLocation БОЙ_НОРА = McFriend.id("foe_burrow");
    public static final ResourceLocation БОЙ_КРИПЕР = McFriend.id("foe_creeper");
    public static final ResourceLocation БОЙ_НЕ_ЛЕЧЬ = McFriend.id("foe_no_sleep");
    public static final ResourceLocation БОЙ_ОПАСНО = McFriend.id("foe_refuse");
    public static final ResourceLocation БОЙ_ПРОВОДИ = McFriend.id("foe_escort");
    public static final ResourceLocation БОЙ_НЕ_ПРОВОДИЛ = McFriend.id("foe_escort_no");
    public static final ResourceLocation БОЙ_ПОШЛИ = McFriend.id("foe_escort_yes");
    public static final ResourceLocation БОЙ_ДОШЛИ = McFriend.id("foe_escort_home");
    public static final ResourceLocation БОЙ_СТРЕЛЯЕТ = McFriend.id("foe_arrows");
    public static final ResourceLocation БОЙ_НЕ_ТУДА = McFriend.id("foe_escort_wrong");
    public static final ResourceLocation БОЙ_ПО_ДОРОГЕ = McFriend.id("foe_escort_talk");
    public static final ResourceLocation БОЙ_УТРО = McFriend.id("foe_escort_morning");
    public static final ResourceLocation БОЙ_С_ТОБОЙ = McFriend.id("foe_with_you");
    public static final ResourceLocation БОЙ_ПРОВОДИ_СНОВА = McFriend.id("foe_escort_again");
    public static final ResourceLocation БОЙ_ДЕРУСЬ = McFriend.id("fight_start");
    public static final ResourceLocation БОЙ_ПОМОГАЮ = McFriend.id("fight_help");
    public static final ResourceLocation БОЙ_ПОБЕДИЛ = McFriend.id("fight_won");
    public static final ResourceLocation БОЙ_БРОСАЮ = McFriend.id("fight_quit");
    public static final ResourceLocation БОЙ_ИЗВИНИ = McFriend.id("fight_sorry");
    public static final ResourceLocation БОЙ_ВЗЯЛ = McFriend.id("fight_gear_got");
    public static final ResourceLocation БОЙ_НЕ_УМЕЮ = McFriend.id("fight_gear_too_good");
    public static final ResourceLocation ЛОПАТА_НЕ_УМЕЮ = McFriend.id("shovel_too_good");
    public static final ResourceLocation ПОДАРОК_УДОЧКА = McFriend.id("gift_rod");
    public static final ResourceLocation ПОДАРОК_ЗАНЯТ = McFriend.id("gift_busy");
    public static final ResourceLocation ПОДАРОК_ПОЧТИ = McFriend.id("gift_worn");
    public static final ResourceLocation ПОДАРОК_НЕКУДА = McFriend.id("gift_full");
    public static final ResourceLocation ПОДАРОК_МНОГО = McFriend.id("gift_many");
    public static final Set<ResourceLocation> ПОДАРКИ = подарки();
    public static final ResourceLocation БЛОКИ_ИДУ = McFriend.id("blocks_go");
    public static final ResourceLocation БЛОКИ_РЯДОМ = McFriend.id("blocks_dig_near");
    public static final ResourceLocation БЛОКИ_СПАСИБО = McFriend.id("blocks_thanks");
    public static final ResourceLocation БЛОКИ_ПЕРЕЕХАЛ = McFriend.id("blocks_spot_moved");
    public static final ResourceLocation БЛОКИ_УБЕЖАЛ = McFriend.id("blocks_ran_off");
    public static final ResourceLocation БЛОКИ_МНОГО = McFriend.id("blocks_too_many");
    public static final ResourceLocation БЛОКИ_ДАЙ = McFriend.id("blocks_ask");
    public static final Set<ResourceLocation> БЛОКИ = Set.of(БЛОКИ_ИДУ, БЛОКИ_РЯДОМ, БЛОКИ_СПАСИБО, БЛОКИ_ПЕРЕЕХАЛ, БЛОКИ_УБЕЖАЛ, БЛОКИ_МНОГО, БЛОКИ_ДАЙ);
    public static final ResourceLocation САЖЕНЦЫ_ИДУ = McFriend.id("sapling_go");
    public static final ResourceLocation РОЩА_ИДУ = McFriend.id("grove_go");
    public static final ResourceLocation САЖЕНЦЫ_СПАСИБО = McFriend.id("gift_sapling");
    public static final ResourceLocation САЖЕНЦЫ_МНОГО = McFriend.id("gift_sapling_many");
    public static final ResourceLocation ИНСТР_САМ_ТОПОР = McFriend.id("tools_axe_myself");
    public static final ResourceLocation ИНСТР_ТОПОР_В_ЛЕСУ = McFriend.id("tools_axe_forest");
    public static final ResourceLocation ИНСТР_СПАСИБО = McFriend.id("tools_thanks");
    public static final ResourceLocation ИНСТР_ДЕРЕВА_НЕТ = McFriend.id("tools_no_trees");
    public static final ResourceLocation ИНСТР_СДЕЛАЛ = McFriend.id("tools_made");
    public static final ResourceLocation ИНСТР_ИДУ = McFriend.id("tools_go");
    public static final ResourceLocation ВЕРСТАК_ГДЕ = McFriend.id("table_where");
    public static final ResourceLocation ВЕРСТАК_ПОКАЖУ = McFriend.id("table_show");
    public static final ResourceLocation ВЕРСТАК_ГДЕ_ХОЧЕШЬ = McFriend.id("table_anywhere");
    public static final ResourceLocation ВЕРСТАК_ПОСТАВИЛ = McFriend.id("table_placed");
    public static final Set<ResourceLocation> ИНСТРУМЕНТЫ_САМ = Set.of(
        ИНСТР_САМ_ТОПОР, ИНСТР_ТОПОР_В_ЛЕСУ, ИНСТР_СПАСИБО, ИНСТР_ДЕРЕВА_НЕТ, ИНСТР_ИДУ, ВЕРСТАК_ГДЕ, ВЕРСТАК_ПОКАЖУ, ВЕРСТАК_ГДЕ_ХОЧЕШЬ, ВЕРСТАК_ПОСТАВИЛ
    );
    public static final ResourceLocation КАМЕНЬ_ИДУ = McFriend.id("stone_go");
    public static final ResourceLocation КАМЕНЬ_РЯДОМ = McFriend.id("stone_dig_near");
    public static final ResourceLocation КАМЕНЬ_УБЕЖАЛ = McFriend.id("stone_ran_off");
    public static final ResourceLocation КАМЕНЬ_ДАЙ = McFriend.id("stone_ask");
    public static final ResourceLocation КАМЕНЬ_СПАСИБО = McFriend.id("stone_thanks");
    public static final ResourceLocation КАМЕНЬ_КИРКА_ТУТ = McFriend.id("stone_pickaxe_here");
    public static final ResourceLocation КАМЕНЬ_СДЕЛАЛ = McFriend.id("stone_made");
    public static final Set<ResourceLocation> КАМЕНЬ_САМ = Set.of(КАМЕНЬ_ИДУ, КАМЕНЬ_РЯДОМ, КАМЕНЬ_УБЕЖАЛ, КАМЕНЬ_ДАЙ, КАМЕНЬ_СПАСИБО, КАМЕНЬ_КИРКА_ТУТ);
    public static final ResourceLocation ЖЕЛЕЗО_ДАЙ = McFriend.id("iron_ask");
    public static final String ЖЕЛЕЗА_НЕТ = "железа нет";
    public static final ResourceLocation ЖЕЛЕЗО_СПАСИБО = McFriend.id("iron_thanks");
    public static final ResourceLocation ЖЕЛЕЗО_БЕЗ_ПРОСЬБЫ = McFriend.id("iron_thanks_unasked");
    public static final ResourceLocation ПЕЧКА_ГДЕ = McFriend.id("furnace_where");
    public static final ResourceLocation ПЕЧКА_ПОКАЖУ = McFriend.id("furnace_show");
    public static final ResourceLocation ПЕЧКА_ГДЕ_ХОЧЕШЬ = McFriend.id("furnace_anywhere");
    public static final ResourceLocation ПЕЧКА_ПОСТАВИЛ = McFriend.id("furnace_placed");
    public static final ResourceLocation ПЕЧКА_КАМЕНЬ_ДАЙ = McFriend.id("furnace_stone_ask");
    public static final ResourceLocation ПЕЧКА_КАМЕНЬ_СПАСИБО = McFriend.id("furnace_stone_thanks");
    public static final ResourceLocation ПЕЧКА_КАМЕНЬ_МАЛО = McFriend.id("furnace_stone_few");
    public static final ResourceLocation ПЕЧКА_ЖДЁТ = McFriend.id("furnace_wait");
    public static final ResourceLocation ПЕЧКА_ВЕРНИ_СЛИТКИ = McFriend.id("furnace_give_ingots");
    public static final ResourceLocation ПЕЧКА_ВЕРНИ_РУДУ = McFriend.id("furnace_give_ore");
    public static final ResourceLocation ПЕЧКА_ВЕРНИ_ТОПЛИВО = McFriend.id("furnace_give_fuel");
    public static final ResourceLocation ПЕЧКА_ТОПЛИВО = McFriend.id("furnace_fuel_taken");
    public static final ResourceLocation ПЕЧКА_ВЕРНУЛ = McFriend.id("furnace_returned");
    public static final ResourceLocation ПЕЧКА_ЗЛЮСЬ = McFriend.id("furnace_refuse");
    public static final ResourceLocation ПЕЧКА_ДРОВА_ЗЛЮСЬ = McFriend.id("furnace_wood_refuse");
    public static final ResourceLocation НАЙДИ_ЗЛЮСЬ_ПЕЧКА = McFriend.id("hunger_fetch_refuse_furnace");
    public static final ResourceLocation ПЕЧКА_СЛОМАЛ = McFriend.id("furnace_broken");
    public static final ResourceLocation ШАХТА_ОСТАВИЛ_СЕБЕ = McFriend.id("mine_ore_keep");
    public static final ResourceLocation ЖЕЛЕЗО_СДЕЛАЛ = McFriend.id("iron_made");
    public static final Set<ResourceLocation> ЖЕЛЕЗО_САМ = Set.of(
        ЖЕЛЕЗО_ДАЙ,
        ЖЕЛЕЗО_СПАСИБО,
        ЖЕЛЕЗО_БЕЗ_ПРОСЬБЫ,
        ПЕЧКА_ГДЕ,
        ПЕЧКА_ПОКАЖУ,
        ПЕЧКА_ГДЕ_ХОЧЕШЬ,
        ПЕЧКА_ПОСТАВИЛ,
        ПЕЧКА_КАМЕНЬ_ДАЙ,
        ПЕЧКА_КАМЕНЬ_СПАСИБО,
        ПЕЧКА_КАМЕНЬ_МАЛО,
        ПЕЧКА_ЖДЁТ,
        ПЕЧКА_ВЕРНИ_СЛИТКИ,
        ПЕЧКА_ВЕРНИ_РУДУ,
        ПЕЧКА_ВЕРНИ_ТОПЛИВО,
        ПЕЧКА_ТОПЛИВО,
        ПЕЧКА_ВЕРНУЛ,
        ПЕЧКА_СЛОМАЛ,
        ШАХТА_ОСТАВИЛ_СЕБЕ
    );
    public static final ResourceLocation ИНВ_ДОМОЙ = McFriend.id("inv_go_unload");
    public static final ResourceLocation ИНВ_ЗАБИТ = McFriend.id("inv_follow_full");
    public static final ResourceLocation ИНВ_ВЫКИНУЛ = McFriend.id("inv_drop");
    public static final ResourceLocation ИНВ_ДОГОНЮ = McFriend.id("inv_follow_unload");
    public static final Set<ResourceLocation> ИНВЕНТАРЬ = Set.of(ИНВ_ДОМОЙ, ИНВ_ЗАБИТ, ИНВ_ВЫКИНУЛ, ИНВ_ДОГОНЮ);
    public static final ResourceLocation ШАХТА_ВСКРЫЛ = McFriend.id("mine_ore_opened");
    public static final ResourceLocation ШАХТА_ЗАМЕТИЛ = McFriend.id("mine_ore_seen");
    public static final ResourceLocation ШАХТА_СЛЫШУ_БОЮСЬ = McFriend.id("mine_heard_scared");
    public static final ResourceLocation ШАХТА_СЛЫШУ_НЕ_БОЮСЬ = McFriend.id("mine_heard_brave");
    public static final ResourceLocation ШАХТА_ОТДАЮ = McFriend.id("mine_ore_return");
    public static final ResourceLocation ШАХТА_ПРИМЕТА = McFriend.id("mine_danger_signs");
    public static final ResourceLocation ШАХТА_ПЫШНАЯ = McFriend.id("mine_lush_first");
    public static final ResourceLocation ШАХТА_ЯГОДЫ_ЧТО = McFriend.id("mine_berries_ask");
    public static final ResourceLocation ШАХТА_ЯГОДЫ_СЪЕЛ = McFriend.id("mine_berries_ate");
    public static final ResourceLocation ШАХТА_КАРСТОВАЯ = McFriend.id("mine_dripstone_first");
    public static final ResourceLocation ШАХТА_ВСПОМНИЛ = McFriend.id("mine_first_meet_recall");
    public static final ResourceLocation ШАХТА_ПРОСИТСЯ = McFriend.id("mine_ask_along");
    public static final ResourceLocation ШАХТА_ПОШЛИ = McFriend.id("mine_ask_yes");
    public static final ResourceLocation ШАХТА_НЕ_ВЗЯЛ = McFriend.id("mine_ask_no");
    public static final ResourceLocation ШАХТА_ДНЁМ_ПРОСИТСЯ = McFriend.id("ask_mine_day");
    public static final ResourceLocation ШАХТА_ДНЁМ_ПОШЛИ = McFriend.id("ask_mine_day_yes");
    public static final ResourceLocation ШАХТА_ДНЁМ_НЕТ = McFriend.id("ask_mine_day_no");
    public static final ResourceLocation БОЙ_ПРОСИТСЯ_НОЧЬЮ = McFriend.id("ask_fight_night");
    public static final ResourceLocation БОЙ_ХОТЕЛ_ДРАТЬСЯ = McFriend.id("ask_bed_wanted");
    public static final ResourceLocation ДОЛГИЙ_ПУТЬ = McFriend.id("follow_long_way");
    public static final ResourceLocation ДОЛГИЙ_БЕГ = McFriend.id("follow_run_long");
    public static final ResourceLocation ШАХТА_ЗАБРОШЕННАЯ = McFriend.id("mine_mineshaft_first");
    public static final ResourceLocation ШАХТА_ТЕЛЕЖКА = McFriend.id("mine_cart_chest");
    public static final ResourceLocation ШАХТА_ПАУТИНА = McFriend.id("mine_web_stuck");
    public static final ResourceLocation ШАХТА_РЕЛЬСЫ = McFriend.id("mine_rails");
    public static final ResourceLocation ШАХТА_СПАВНЕР_ПАУКОВ = McFriend.id("mine_spawner_spiders");
    public static final ResourceLocation ШАХТА_ТЕМНИЦА = McFriend.id("mine_dungeon_after");
    public static final ResourceLocation ШАХТА_СПАВНЕР = McFriend.id("mine_dungeon_spawner");
    public static final ResourceLocation ШАХТА_СПАВНЕР_СЛОМАН = McFriend.id("mine_spawner_broken");
    public static final ResourceLocation ШАХТА_ФАКЕЛ = McFriend.id("mine_spawner_torch");
    public static final ResourceLocation ШАХТА_КРЕПОСТЬ = McFriend.id("mine_stronghold_first");
    public static final ResourceLocation ШАХТА_БИБЛИОТЕКА = McFriend.id("mine_library");
    public static final ResourceLocation ШАХТА_РАМКА = McFriend.id("mine_end_portal_room");
    public static final ResourceLocation ШАХТА_ЧЕШУЙНИЦА = McFriend.id("mine_silverfish");
    public static final ResourceLocation ШАХТА_ПОРТАЛ_КРАЙ = McFriend.id("mine_end_portal_open");
    public static final ResourceLocation ШАХТА_ГОРОД = McFriend.id("mine_ancient_city_first");
    public static final ResourceLocation ШАХТА_КРИКУН = McFriend.id("mine_shrieker");
    public static final ResourceLocation ШАХТА_ВАРДЕН = McFriend.id("mine_warden");
    public static final ResourceLocation ШАХТА_ЗАЛЫ = McFriend.id("mine_trial_first");
    public static final ResourceLocation ШАХТА_ИСПЫТАНИЕ = McFriend.id("mine_trial_start");
    public static final ResourceLocation ШАХТА_БРИЗ = McFriend.id("mine_breeze_first");
    public static final ResourceLocation ШАХТА_ХРАНИЛИЩЕ = McFriend.id("mine_vault_open");
    public static final ResourceLocation ШАХТА_РАЗРУШЕННЫЙ_ПОРТАЛ = McFriend.id("mine_ruined_portal");
    public static final ResourceLocation ШАХТА_ПОРТАЛ_АД = McFriend.id("mine_nether_portal_lit");
    public static final ResourceLocation ШАХТА_ТЬМА = McFriend.id("mine_deep_dark_first");
    public static final ResourceLocation ШАХТА_ЖЕОДА = McFriend.id("mine_geode_first");
    public static final ResourceLocation ШАХТА_ЖЕОДА_ИГРАЕТ = McFriend.id("mine_geode_play");
    public static final ResourceLocation ШАХТА_КОСТИ = McFriend.id("mine_fossil_first");
    public static final ResourceLocation ШАХТА_КАНЬОН = McFriend.id("mine_canyon_first");
    public static final ResourceLocation ШАХТА_КАНЬОН_ЛАВА = McFriend.id("mine_canyon_lava");
    public static final ResourceLocation ШАХТА_ОГРОМНАЯ = McFriend.id("mine_huge_cave_first");
    public static final ResourceLocation ШАХТА_СЛИЗЕНЬ = McFriend.id("mine_slime_first");
    public static final ResourceLocation ШАХТА_ВЕРНУЛСЯ = McFriend.id("mine_nether_return");
    public static final ResourceLocation ШАХТА_ДРАКОН = McFriend.id("mine_end_dragon_won");
    public static final ResourceLocation ГОРИТ = McFriend.id("on_fire");
    public static final ResourceLocation ШАХТА_НАУЧИЛСЯ = McFriend.id("mine_pickaxe_learned");
    public static final ResourceLocation ШАХТА_ПЕРВЫЙ_УГОЛЬ = McFriend.id("mine_first_coal");
    public static final ResourceLocation ШАХТА_ПЕРВОЕ_ЖЕЛЕЗО = McFriend.id("mine_first_iron");
    public static final ResourceLocation ШАХТА_ПЕРВЫЙ_ЛАЗУРИТ = McFriend.id("mine_first_lapis");
    public static final ResourceLocation ШАХТА_ПЕРВОЕ_ЗОЛОТО = McFriend.id("mine_first_gold");
    public static final ResourceLocation ШАХТА_ПЕРВАЯ_КРАСНАЯ = McFriend.id("mine_first_redstone");
    public static final ResourceLocation ШАХТА_ПЕРВЫЙ_АЛМАЗ = McFriend.id("mine_first_diamond");
    public static final ResourceLocation ШАХТА_ПЕРВЫЙ_ИЗУМРУД = McFriend.id("mine_first_emerald");
    public static final ResourceLocation ШАХТА_ОТДАЛ_РУДУ = McFriend.id("mine_ore_give");
    public static final ResourceLocation САМ_В_ШАХТУ_ИДУ = McFriend.id("mine_solo_go");
    public static final ResourceLocation САМ_В_ШАХТУ_ПОСЛЕ_ДОЖДЯ = McFriend.id("mine_solo_rain");
    public static final ResourceLocation САМ_В_ШАХТУ_ТЫ_ПРИШЁЛ = McFriend.id("mine_solo_guest");
    public static final ResourceLocation САМ_В_ШАХТУ_Я_С_ТОБОЙ = McFriend.id("mine_solo_with_you");
    public static final ResourceLocation ШАХТА_КИРКА_ТРЕЩИТ = McFriend.id("mine_old_pickaxe_worn");
    public static final ResourceLocation ШАХТА_КИРКА_ХОЗЯЙКИ_ВСЁ = McFriend.id("mine_old_pickaxe_broke");
    public static final ResourceLocation ШАХТА_ДАЙ_КИРКУ = McFriend.id("mine_pickaxe_ask");
    public static final ResourceLocation ШАХТА_КИРКА_ВСЁ = McFriend.id("mine_pickaxe_broke");
    public static final ResourceLocation ШАХТА_НЕ_ВЗЯТЬ = McFriend.id("mine_ore_cant_pickaxe");
    public static final ResourceLocation ШАХТА_ЛАВА_ЗА = McFriend.id("mine_ore_lava_behind");
    public static final ResourceLocation ШАХТА_ЛАВА_У = McFriend.id("mine_ore_lava_near");
    public static final ResourceLocation ШАХТА_УСТАЛ = McFriend.id("mine_tired_stop");
    public static final ResourceLocation ШАХТА_БЕЗ_СИЛ = McFriend.id("mine_exhausted_home");
    public static final ResourceLocation СОН_НЕТ_ВТОРОЙ = McFriend.id("sleep_no_bed_near_you");
    public static final ResourceLocation СОН_ТЫ_ПОСТАВИЛ = McFriend.id("sleep_bed_you_placed");
    public static final ResourceLocation СОН_ОДИН_ДАЛЕКО = McFriend.id("sleep_woke_alone_far");
    public static final ResourceLocation СОН_ТЫ_НЕДАЛЕКО = McFriend.id("sleep_woke_you_near");
    public static final ResourceLocation СОН_ТЫ_ТУТ = McFriend.id("sleep_woke_you_here");
    public static final Set<ResourceLocation> ШАХТА_МЕСТА = Set.of(
        ШАХТА_ЗАБРОШЕННАЯ,
        ШАХТА_ТЕЛЕЖКА,
        ШАХТА_ПАУТИНА,
        ШАХТА_РЕЛЬСЫ,
        ШАХТА_СПАВНЕР_ПАУКОВ,
        ШАХТА_ТЕМНИЦА,
        ШАХТА_СПАВНЕР,
        ШАХТА_СПАВНЕР_СЛОМАН,
        ШАХТА_ФАКЕЛ,
        ШАХТА_КРЕПОСТЬ,
        ШАХТА_БИБЛИОТЕКА,
        ШАХТА_РАМКА,
        ШАХТА_ЧЕШУЙНИЦА,
        ШАХТА_ПОРТАЛ_КРАЙ,
        ШАХТА_ГОРОД,
        ШАХТА_КРИКУН,
        ШАХТА_ВАРДЕН,
        ШАХТА_ЗАЛЫ,
        ШАХТА_ИСПЫТАНИЕ,
        ШАХТА_БРИЗ,
        ШАХТА_ХРАНИЛИЩЕ,
        ШАХТА_РАЗРУШЕННЫЙ_ПОРТАЛ,
        ШАХТА_ПОРТАЛ_АД,
        ШАХТА_ТЬМА,
        ШАХТА_ЖЕОДА,
        ШАХТА_ЖЕОДА_ИГРАЕТ,
        ШАХТА_КОСТИ,
        ШАХТА_КАНЬОН,
        ШАХТА_КАНЬОН_ЛАВА,
        ШАХТА_ОГРОМНАЯ,
        ШАХТА_СЛИЗЕНЬ,
        ШАХТА_ВЕРНУЛСЯ,
        ШАХТА_ДРАКОН
    );
    public static final Set<ResourceLocation> ШАХТА = вместе(
        ШАХТА_МЕСТА,
        ШАХТА_ВСКРЫЛ,
        ШАХТА_ЗАМЕТИЛ,
        ШАХТА_СЛЫШУ_БОЮСЬ,
        ШАХТА_СЛЫШУ_НЕ_БОЮСЬ,
        ШАХТА_ОТДАЮ,
        ШАХТА_ПРИМЕТА,
        ШАХТА_ПЫШНАЯ,
        ШАХТА_ЯГОДЫ_ЧТО,
        ШАХТА_ЯГОДЫ_СЪЕЛ,
        ШАХТА_КАРСТОВАЯ,
        ШАХТА_ВСПОМНИЛ,
        ШАХТА_ПРОСИТСЯ,
        ШАХТА_ПОШЛИ,
        ШАХТА_НЕ_ВЗЯЛ,
        ШАХТА_ДНЁМ_ПРОСИТСЯ,
        ШАХТА_ДНЁМ_ПОШЛИ,
        ШАХТА_ДНЁМ_НЕТ,
        ШАХТА_ПЕРВОЕ_ЖЕЛЕЗО,
        ШАХТА_ПЕРВЫЙ_ЛАЗУРИТ,
        ШАХТА_ПЕРВОЕ_ЗОЛОТО,
        ШАХТА_ПЕРВАЯ_КРАСНАЯ,
        ШАХТА_ПЕРВЫЙ_АЛМАЗ,
        ШАХТА_ПЕРВЫЙ_ИЗУМРУД,
        ШАХТА_НАУЧИЛСЯ,
        ШАХТА_ПЕРВЫЙ_УГОЛЬ,
        ШАХТА_ОТДАЛ_РУДУ,
        САМ_В_ШАХТУ_ИДУ,
        САМ_В_ШАХТУ_ПОСЛЕ_ДОЖДЯ,
        САМ_В_ШАХТУ_ТЫ_ПРИШЁЛ,
        САМ_В_ШАХТУ_Я_С_ТОБОЙ,
        ШАХТА_КИРКА_ТРЕЩИТ,
        ШАХТА_КИРКА_ХОЗЯЙКИ_ВСЁ,
        ШАХТА_ДАЙ_КИРКУ,
        ШАХТА_КИРКА_ВСЁ,
        ШАХТА_НЕ_ВЗЯТЬ,
        ШАХТА_ЛАВА_ЗА,
        ШАХТА_ЛАВА_У,
        ШАХТА_УСТАЛ,
        ШАХТА_БЕЗ_СИЛ,
        СОН_НЕТ_ВТОРОЙ,
        СОН_ТЫ_ПОСТАВИЛ,
        СОН_ОДИН_ДАЛЕКО,
        СОН_ТЫ_НЕДАЛЕКО,
        СОН_ТЫ_ТУТ
    );
    public static final ResourceLocation БОЙ_ДАЙ = McFriend.id("fight_gear_ask");
    public static final ResourceLocation БОЙ_КУЛАКАМИ = McFriend.id("fight_gear_fists");
    public static final ResourceLocation БОЙ_СЛОМАЛОСЬ = McFriend.id("fight_gear_broke");
    public static final ResourceLocation БОЙ_СТРЕЛ_НЕТ = McFriend.id("fight_arrows_out");
    public static final ResourceLocation БОЙ_МИМО = McFriend.id("fight_dodge");
    public static final ResourceLocation БОЙ_В_ЩИТ = McFriend.id("fight_shield_arrow");
    public static final ResourceLocation БОЙ_КРИПЕР_ОТСКОК = McFriend.id("fight_creeper_hop");
    public static final ResourceLocation БОЙ_КРИПЕР_ЦЕЛ = McFriend.id("fight_creeper_safe");
    public static final ResourceLocation БОЙ_КРИПЕР_ЗАДЕЛО = McFriend.id("fight_creeper_hurt");
    public static final ResourceLocation БОЙ_КРИПЕР_ЩИТ = McFriend.id("fight_creeper_pit");
    public static final ResourceLocation БОЙ_БРОСИЛ = McFriend.id("foe_escort_left");
    public static final ResourceLocation БОЙ_С_ТОБОЙ_СНОВА = McFriend.id("foe_with_you_again");
    public static final ResourceLocation БОЙ_ДАЛЬШЕ_САМ = McFriend.id("foe_escort_self");
    public static final ResourceLocation БОЙ_ИЗ_НОРЫ_ДОМОЙ = McFriend.id("foe_burrow_self");
    public static final ResourceLocation БОЙ_Я_ТУТ = McFriend.id("foe_burrow_here");
    public static final ResourceLocation БОЙ_ОН_ТУТ = McFriend.id("foe_burrow_still");
    public static final ResourceLocation БОЙ_НЕ_УХОДИ = McFriend.id("foe_burrow_dontgo");
    public static final ResourceLocation БОЙ_ВЫЛЕЗ = McFriend.id("foe_burrow_out");
    public static final ResourceLocation БОЙ_КОРОБКА = McFriend.id("foe_box");
    public static final ResourceLocation БОЙ_ДРУГОЕ = McFriend.id("fight_gear_more");
    public static final Set<ResourceLocation> БОЙ = Set.of(
        БОЙ_ЗАМЕТИЛ,
        БОЙ_К_ТЕБЕ,
        БОЙ_ЗА_СПИНОЙ,
        БОЙ_ДОМОЙ,
        БОЙ_СПАССЯ,
        БОЙ_СЗАДИ,
        БОЙ_ДЕРЖИСЬ,
        БОЙ_РАНЕН,
        БОЙ_НА_СТОЛБЕ,
        БОЙ_В_ДОМЕ,
        БОЙ_НОРА,
        БОЙ_КРИПЕР,
        БОЙ_НЕ_ЛЕЧЬ,
        БОЙ_ОПАСНО,
        БОЙ_ПРОВОДИ,
        БОЙ_НЕ_ПРОВОДИЛ,
        БОЙ_ПОШЛИ,
        БОЙ_ДОШЛИ,
        БОЙ_СТРЕЛЯЕТ,
        БОЙ_НЕ_ТУДА,
        БОЙ_ПО_ДОРОГЕ,
        БОЙ_УТРО,
        БОЙ_С_ТОБОЙ,
        БОЙ_ПРОВОДИ_СНОВА,
        БОЙ_БРОСИЛ,
        БОЙ_ДЕРУСЬ,
        БОЙ_ПОМОГАЮ,
        БОЙ_ПОБЕДИЛ,
        БОЙ_БРОСАЮ,
        БОЙ_ИЗВИНИ,
        БОЙ_ВЗЯЛ,
        БОЙ_НЕ_УМЕЮ,
        БОЙ_ДАЙ,
        БОЙ_КУЛАКАМИ,
        БОЙ_СЛОМАЛОСЬ,
        БОЙ_С_ТОБОЙ_СНОВА,
        БОЙ_ДАЛЬШЕ_САМ,
        БОЙ_ИЗ_НОРЫ_ДОМОЙ,
        БОЙ_Я_ТУТ,
        БОЙ_ОН_ТУТ,
        БОЙ_НЕ_УХОДИ,
        БОЙ_ВЫЛЕЗ,
        БОЙ_КОРОБКА,
        БОЙ_ДРУГОЕ,
        БОЙ_СТРЕЛ_НЕТ,
        БОЙ_МИМО,
        БОЙ_В_ЩИТ,
        БОЙ_КРИПЕР_ОТСКОК,
        БОЙ_КРИПЕР_ЦЕЛ,
        БОЙ_КРИПЕР_ЗАДЕЛО,
        БОЙ_КРИПЕР_ЩИТ
    );
    public static final List<String> ЦВЕТЫ_ОБЫЧНЫЕ = List.of(
        "dandelion",
        "poppy",
        "blue_orchid",
        "allium",
        "azure_bluet",
        "red_tulip",
        "orange_tulip",
        "white_tulip",
        "pink_tulip",
        "oxeye_daisy",
        "cornflower",
        "lily_of_the_valley",
        "sunflower",
        "lilac",
        "peony",
        "rose_bush"
    );
    public static final List<String> ЦВЕТЫ_ОСОБЫЕ = List.of("wither_rose", "torchflower", "pitcher_plant");
    public static final ResourceLocation ЦВЕТЫ_РАЗНЫЕ = McFriend.id("flower_many");
    public static final Set<ResourceLocation> ЦВЕТЫ = цветы();
    public static final ResourceLocation ЕДА_ПРОСИТ = McFriend.id("hunger_ask");
    public static final ResourceLocation ЕДА_НАПОМНИТЬ = McFriend.id("hunger_remind");
    public static final ResourceLocation ЕДА_СПАСИБО = McFriend.id("hunger_thanks");
    public static final ResourceLocation ЕДА_НЕ_ЕДА = McFriend.id("hunger_not_food");
    public static final ResourceLocation ЕДА_НУ_ЛАДНО = McFriend.id("hunger_never_mind");
    public static final ResourceLocation ЕДА_СХОЖУ = McFriend.id("hunger_go");
    public static final ResourceLocation ЕДА_ПОЕЛ = McFriend.id("hunger_back");
    public static final ResourceLocation ЕДА_МОЁ = McFriend.id("hunger_mine");
    public static final ResourceLocation ЕДА_МОЁ_СПАСИБО = McFriend.id("hunger_mine_thanks");
    public static final ResourceLocation ЕДА_МОЁ_НЕТ = McFriend.id("hunger_mine_no");
    public static final ResourceLocation ДОБЫЧА_ЗЛЮСЬ = McFriend.id("hunger_mine_refuse");
    public static final ResourceLocation ДОБЫЧА_ДРОВА_ЗЛЮСЬ = McFriend.id("hunger_mine_wood_refuse");
    public static final ResourceLocation ЕДА_ОТДАЁТ_СВОЮ = McFriend.id("hunger_give_own");
    public static final ResourceLocation ЕДА_ОХОТА = McFriend.id("hunger_hunt");
    public static final ResourceLocation ЕДА_ДОБЫЛ = McFriend.id("hunger_got");
    public static final ResourceLocation ЕДА_СЫРОЕ = McFriend.id("hunger_raw");
    public static final ResourceLocation ЕДА_ЛЕНЬ = McFriend.id("hunger_lazy_ask");
    public static final ResourceLocation ЕДА_ОХОТА_НЕ_ВЫШЛА = McFriend.id("hunger_hunt_fail");
    public static final ResourceLocation ЕДА_ЗВЕРЬ_В_ВОДЕ = McFriend.id("hunger_animal_water");
    public static final ResourceLocation ЕДА_МЯСО_В_ВОДЕ = McFriend.id("hunger_meat_water");
    public static final ResourceLocation ЕДА_НЕ_ДОСТАТЬ_КОРОВУ = McFriend.id("hunger_cant_reach_cow");
    public static final ResourceLocation ЕДА_НЕ_ДОСТАТЬ_СВИНЬЮ = McFriend.id("hunger_cant_reach_pig");
    public static final ResourceLocation ЕДА_НЕ_ДОСТАТЬ_ОВЦУ = McFriend.id("hunger_cant_reach_sheep");
    public static final ResourceLocation ЕДА_НЕ_ДОСТАТЬ_КУРИЦУ = McFriend.id("hunger_cant_reach_chicken");
    public static final ResourceLocation ЕДА_ЗАМЕТИЛ = McFriend.id("hunger_spotted");
    public static final ResourceLocation ЕДА_ОБОШЁЛ = McFriend.id("hunger_around_empty");
    public static final ResourceLocation ЕДА_ДОМОЙ = McFriend.id("hunger_go_home");
    public static final ResourceLocation ЕДА_ПРИШЁЛ = McFriend.id("hunger_came_to_you");
    public static final ResourceLocation ЕДА_УБЕЖАЛ = McFriend.id("hunger_escaped");
    public static final ResourceLocation НАЙДИ_ИДУ = McFriend.id("hunger_fetch_ok");
    public static final ResourceLocation НАЙДИ_ДОЖДЬ = McFriend.id("hunger_fetch_rain");
    public static final ResourceLocation НАЙДИ_УСТАЛ = McFriend.id("hunger_fetch_tired");
    public static final ResourceLocation НАЙДИ_ПОД_ЗЕМЛЁЙ = McFriend.id("hunger_fetch_underground");
    public static final ResourceLocation НАЙДИ_ДЕРЖИ = McFriend.id("hunger_fetch_give");
    public static final ResourceLocation НАЙДИ_НИЧЕГО = McFriend.id("hunger_fetch_none");
    public static final ResourceLocation НАЙДИ_СЪЕЛ = McFriend.id("hunger_fetch_eat_own");
    public static final ResourceLocation НАЙДИ_НАШЁЛ_ТЕБЯ = McFriend.id("hunger_fetch_found_you");
    public static final ResourceLocation НАЙДИ_ПОЛНЫЙ = McFriend.id("hunger_fetch_full");
    public static final ResourceLocation НАЙДИ_ЗЛЮСЬ_УДАРЫ = McFriend.id("hunger_fetch_refuse_hit");
    public static final ResourceLocation НАЙДИ_ЗЛЮСЬ_СТЕНА = McFriend.id("hunger_fetch_refuse_wall");
    public static final ResourceLocation НАЙДИ_ЗЛЮСЬ_ДОБЫЧА = McFriend.id("hunger_fetch_refuse_loot");
    public static final ResourceLocation НАЙДИ_ЗЛЮСЬ_ВОДА = McFriend.id("hunger_fetch_refuse_push");
    public static final ResourceLocation НАЙДИ_ЗА_МНОЙ_ДЕРЖИ = McFriend.id("hunger_fetch_follow_give");
    public static final ResourceLocation НАЙДИ_ЗА_МНОЙ_ПУСТО = McFriend.id("hunger_fetch_follow_empty");
    public static final ResourceLocation ЕДА_БУРЧИТ = McFriend.id("hunger_follow_grumble");
    public static final ResourceLocation ЕДА_ТЫ_ЕШЬ = McFriend.id("hunger_you_eat");
    public static final ResourceLocation ЕДА_ЖДАЛ = McFriend.id("hunger_long_waited");
    public static final ResourceLocation ЕДА_ЖИТЕЛЬ = McFriend.id("hunger_village_house");
    public static final ResourceLocation ЕДА_ЗОЛОТО = McFriend.id("hunger_golden_given");
    public static final ResourceLocation ЕДА_ЗОЛОТО_СЪЕЛ = McFriend.id("hunger_golden_eaten");
    public static final ResourceLocation ЕДА_БЕЗ_ПРОСЬБЫ = McFriend.id("hunger_unasked_thanks");
    public static final ResourceLocation ЕДА_БЕЗ_ПРОСЬБЫ_МНОГО = McFriend.id("hunger_unasked_plenty");
    public static final ResourceLocation ЕДА_ЗОЛОТО_ВМЕСТО = McFriend.id("hunger_golden_instead");
    public static final Set<ResourceLocation> НАЙДИ = Set.of(
        НАЙДИ_ИДУ,
        НАЙДИ_ДОЖДЬ,
        НАЙДИ_УСТАЛ,
        НАЙДИ_ПОД_ЗЕМЛЁЙ,
        НАЙДИ_ЗЛЮСЬ_УДАРЫ,
        НАЙДИ_ЗЛЮСЬ_СТЕНА,
        НАЙДИ_ЗЛЮСЬ_ДОБЫЧА,
        НАЙДИ_ЗЛЮСЬ_ВОДА,
        НАЙДИ_ЗЛЮСЬ_ПЕЧКА,
        НАЙДИ_ЗА_МНОЙ_ДЕРЖИ,
        НАЙДИ_ЗА_МНОЙ_ПУСТО
    );
    public static final Set<ResourceLocation> ЕДА = Set.of(
        ЕДА_ПРОСИТ, ЕДА_НАПОМНИТЬ, ЕДА_СПАСИБО, ЕДА_НЕ_ЕДА, ЕДА_НУ_ЛАДНО, ЕДА_СХОЖУ, ЕДА_ПОЕЛ, ЕДА_МОЁ, ЕДА_МОЁ_СПАСИБО, ЕДА_МОЁ_НЕТ
    );
    private static final List<ResourceLocation> НЕ_ЗВЕРИ = List.of(
        МЫСЛЬ,
        ЖЕЛЕЗО_ДАЙ,
        ЖЕЛЕЗО_СПАСИБО,
        ЖЕЛЕЗО_БЕЗ_ПРОСЬБЫ,
        ПЕЧКА_ГДЕ,
        ПЕЧКА_ПОКАЖУ,
        ПЕЧКА_ГДЕ_ХОЧЕШЬ,
        ПЕЧКА_ПОСТАВИЛ,
        ПЕЧКА_КАМЕНЬ_ДАЙ,
        ПЕЧКА_КАМЕНЬ_СПАСИБО,
        ПЕЧКА_КАМЕНЬ_МАЛО,
        ПЕЧКА_ЖДЁТ,
        ПЕЧКА_ВЕРНИ_СЛИТКИ,
        ПЕЧКА_ВЕРНИ_РУДУ,
        ПЕЧКА_ВЕРНИ_ТОПЛИВО,
        ПЕЧКА_ТОПЛИВО,
        ПЕЧКА_ВЕРНУЛ,
        ПЕЧКА_ЗЛЮСЬ,
        ПЕЧКА_ДРОВА_ЗЛЮСЬ,
        НАЙДИ_ЗЛЮСЬ_ПЕЧКА,
        ПЕЧКА_СЛОМАЛ,
        ШАХТА_ОСТАВИЛ_СЕБЕ,
        ЖЕЛЕЗО_СДЕЛАЛ,
        ДРОВА_ТЫ_ЗАБРАЛ,
        ЗАМУРОВАН_УКРЫТИЕ,
        ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ,
        ЗАМУРОВАН_УХОЖУ,
        ВОДА_СТОЛКНУЛ,
        ВОДА_ЗЛЮСЬ,
        ВОДА_ДРОВА_ЗЛЮСЬ,
        ЦЕННОЕ,
        НАЙДИ_ЗЛЮСЬ_ВОДА,
        НАЙДИ_ЗА_МНОЙ_ДЕРЖИ,
        НАЙДИ_ЗА_МНОЙ_ПУСТО,
        СОЛНЦЕ,
        ЛУНА,
        УСТАВИЛСЯ,
        ВЗРЫВ,
        МОЛНИЯ,
        СПРЯТАЛСЯ,
        КРОВАТЬ,
        ФИТИЛЬ,
        ПОСЛЕ_ФИТИЛЯ,
        ПЕРЕД_ВОДОЙ,
        ПЛЮХ,
        ВЫЛЕЗ,
        ДОМ_НАЧАЛ,
        ДОМ_ПОЧТИ,
        ДОМ_СТАЛ,
        ДОЖДЬ_НАЧАЛСЯ,
        ДОЖДЬ_БЕЖИТ,
        ДОЖДЬ_УКРЫЛСЯ,
        ДОЖДЬ_ДОМА,
        ДОЖДЬ_НЕГДЕ,
        ДОЖДЬ_ЖДЁТ,
        ДОЖДЬ_КОНЧИЛСЯ,
        СНЕГ,
        СПОКОЙНОЙ_НОЧИ,
        ЖИТЕЛЬ_В_КРОВАТИ,
        ЖИТЕЛЬ_В_ЧУЖОЙ,
        ВСТАЛ_ЗА_ТОБОЙ,
        УСТАЛ,
        ЖДУ_НОЧИ,
        БЕЗ_СИЛ,
        НЕ_ПОЙДУ,
        ОЧНУЛСЯ,
        РАЗБУДИЛ,
        СПЛЮ_ДНЁМ,
        НЕТ_КРОВАТИ,
        НЕТ_ДОМА,
        СПАТЬ_ПОД_ДОЖДЁМ,
        УДАРИЛИ_СОННОГО,
        В_ВОДЕ_БЕЗ_СИЛ,
        КРОВАТЬ_СЛОМАЛИ,
        МОКНУ,
        МОКНУ_БЕЗ_СИЛ,
        ГРОЗА_ДНЁМ,
        ПАДАЮ,
        КРОВАТЬ_ЗАНЯЛ,
        УСТУПИЛ,
        ИДУ_ЗА_ТОБОЙ,
        ЗА_МНОЙ_ХВАТИТ,
        ШАХТА_НЕ_ПОЛЕЗУ,
        ШАХТА_ДОМОЙ,
        ШАХТА_ВЫШЕЛ,
        УСТАЛ_ЗА_ТОБОЙ,
        ДАЛ_СДАЧИ,
        ЗЛЮСЬ,
        ЗАМУРОВАН_ЗЛЮСЬ,
        ЗАМУРОВАН_ДРОВА_ЗЛЮСЬ,
        ДОБЫЧА_ЗЛЮСЬ,
        ДОБЫЧА_ДРОВА_ЗЛЮСЬ,
        ЕДА_ОТДАЁТ_СВОЮ,
        ЕДА_ОХОТА,
        ЕДА_ДОБЫЛ,
        ЕДА_СЫРОЕ,
        ЕДА_ЛЕНЬ,
        ЕДА_ОХОТА_НЕ_ВЫШЛА,
        ЕДА_ЗВЕРЬ_В_ВОДЕ,
        ЕДА_МЯСО_В_ВОДЕ,
        ЕДА_НЕ_ДОСТАТЬ_КОРОВУ,
        ЕДА_НЕ_ДОСТАТЬ_СВИНЬЮ,
        ЕДА_НЕ_ДОСТАТЬ_ОВЦУ,
        ЕДА_НЕ_ДОСТАТЬ_КУРИЦУ,
        ЕДА_ЗАМЕТИЛ,
        ЕДА_ОБОШЁЛ,
        ЕДА_ДОМОЙ,
        ЕДА_ПРИШЁЛ,
        ЕДА_УБЕЖАЛ,
        НАЙДИ_ИДУ,
        НАЙДИ_ДОЖДЬ,
        НАЙДИ_УСТАЛ,
        НАЙДИ_ПОД_ЗЕМЛЁЙ,
        НАЙДИ_ДЕРЖИ,
        НАЙДИ_НИЧЕГО,
        НАЙДИ_СЪЕЛ,
        НАЙДИ_НАШЁЛ_ТЕБЯ,
        НАЙДИ_ПОЛНЫЙ,
        НАЙДИ_ЗЛЮСЬ_УДАРЫ,
        НАЙДИ_ЗЛЮСЬ_СТЕНА,
        НАЙДИ_ЗЛЮСЬ_ДОБЫЧА,
        ЕДА_БУРЧИТ,
        ЕДА_ТЫ_ЕШЬ,
        ЕДА_ЖДАЛ,
        ЕДА_ЖИТЕЛЬ,
        ЕДА_ЗОЛОТО,
        ЕДА_ЗОЛОТО_СЪЕЛ,
        ЕДА_БЕЗ_ПРОСЬБЫ,
        ЕДА_БЕЗ_ПРОСЬБЫ_МНОГО,
        ЕДА_ЗОЛОТО_ВМЕСТО,
        НЕ_ДОГНАЛ,
        ОТСТАЛ,
        НОВАЯ_КРОВАТЬ,
        КРОВАТЬ_СМЕНИЛАСЬ_В_ПУТИ,
        КРОВАТЬ_УЖЕ_НЕ_МОЯ,
        КРОВАТЬ_НЕ_ПРОЙТИ,
        ИДУ_СПАТЬ,
        УТРО,
        НЕ_ВЫСПАЛСЯ,
        ПРОМОК_ВО_СНЕ,
        ДВОЙНАЯ,
        НЕСУ_КРОВАТЬ,
        НЕСУ_А_ТЫ_ЗОВЁШЬ,
        ДРОВА_ИДУ,
        ДРОВА_НЕТ_ТОПОРА,
        ДРОВА_ВЗЯЛ_ТОПОР,
        ДРОВА_СПАСИБО_А_ТОПОР,
        ДРОВА_РУКАМИ,
        ДРОВА_ДРУГАЯ_ПОРОДА,
        ДРОВА_МОЖНО_ТВОЁ,
        ДРОВА_МОЖНО,
        ДРОВА_НЕЛЬЗЯ,
        ДРОВА_ДЕРЖИ,
        ДРОВА_ЯБЛОКО,
        ДРОВА_В_СУНДУКЕ,
        ДРОВА_ИЗ_СУНДУКА,
        ДРОВА_ПРИ_ВСТРЕЧЕ,
        ДРОВА_ИЩУ_ДАЛЬШЕ,
        ДРОВА_НЕ_НАШЁЛ,
        ДРОВА_ТОПОР_СЛОМАЛСЯ,
        ДРОВА_БЕЗ_СИЛ,
        ДРОВА_УСТАЛ,
        ДРОВА_ВЫСПАЛСЯ,
        ДРОВА_ДОЖДЬ,
        ДРОВА_ДОЖДЬ_ПОШЁЛ,
        ДРОВА_ПРЯЧУСЬ,
        ДРОВА_УКРЫТИЕ_ДЕРЖИ,
        ДРОВА_ДОЖДЬ_ДЕРЖИ,
        ДРОВА_НОЧЬЮ,
        ДРОВА_ПОМОГУ,
        ДРОВА_БЕРУСЬ_РЯДОМ,
        ДРОВА_ПОМОГ_ДЕРЖИ,
        ДРОВА_ЗЛЮСЬ,
        ДРОВА_НЕ_ПОДНЯЛ,
        ДРОВА_УЖЕ,
        ДРОВА_ДОРУБЛЮ,
        ДРОВА_ХВАТИТ,
        ДРОВА_УЖЕ_ПОМОГАЮ,
        ДРОВА_ОТДАМ_СНОВА,
        ДРОВА_БРОСАЮ_СНИЗУ,
        ДРОВА_БРОСАЮ_ОТСЮДА,
        ДРОВА_СПУСКАЙСЯ,
        ДРОВА_МЕСТО_ЕСТЬ,
        ДРОВА_ЕЩЁ_А_В_СУНДУКЕ,
        ДРОВА_БОЛЬШЕ_НЕТ,
        ДРОВА_НЕ_УМЕЮ,
        ДРОВА_ПОДОЖДУ,
        ДРОВА_ДЕРЕВЬЕВ_НЕТ,
        ДРОВА_ДАЛЕКО,
        ДРОВА_ТЫ_УБЕЖАЛ,
        ДРОВА_ТЫ_УШЁЛ,
        ДРОВА_НЕ_УСПЕЛ,
        ЗАМУРОВАН_ЗАЧЕМ,
        ЗАМУРОВАН_ЛОМАЮ,
        БОЙ_ЗАМЕТИЛ,
        БОЙ_К_ТЕБЕ,
        БОЙ_ЗА_СПИНОЙ,
        БОЙ_ДОМОЙ,
        БОЙ_СПАССЯ,
        БОЙ_СЗАДИ,
        БОЙ_ДЕРЖИСЬ,
        БОЙ_РАНЕН,
        БОЙ_НА_СТОЛБЕ,
        БОЙ_В_ДОМЕ,
        БОЙ_НОРА,
        БОЙ_КРИПЕР,
        БОЙ_НЕ_ЛЕЧЬ,
        БОЙ_ОПАСНО,
        БОЙ_ПРОВОДИ,
        БОЙ_НЕ_ПРОВОДИЛ,
        БОЙ_ПОШЛИ,
        БОЙ_ДОШЛИ,
        БОЙ_СТРЕЛЯЕТ,
        БОЙ_НЕ_ТУДА,
        БОЙ_ПО_ДОРОГЕ,
        БОЙ_УТРО,
        БОЙ_С_ТОБОЙ,
        БОЙ_ПРОВОДИ_СНОВА,
        БОЙ_БРОСИЛ,
        БОЙ_ДЕРУСЬ,
        БОЙ_ПОМОГАЮ,
        БОЙ_ПОБЕДИЛ,
        БОЙ_БРОСАЮ,
        БОЙ_ИЗВИНИ,
        БОЙ_ВЗЯЛ,
        БОЙ_НЕ_УМЕЮ,
        БОЙ_ДАЙ,
        БОЙ_КУЛАКАМИ,
        БОЙ_СЛОМАЛОСЬ,
        БОЙ_С_ТОБОЙ_СНОВА,
        БОЙ_ДАЛЬШЕ_САМ,
        БОЙ_ИЗ_НОРЫ_ДОМОЙ,
        БОЙ_Я_ТУТ,
        БОЙ_ОН_ТУТ,
        БОЙ_НЕ_УХОДИ,
        БОЙ_ВЫЛЕЗ,
        БОЙ_КОРОБКА,
        БОЙ_ДРУГОЕ,
        БОЙ_СТРЕЛ_НЕТ,
        БОЙ_МИМО,
        БОЙ_В_ЩИТ,
        БОЙ_КРИПЕР_ОТСКОК,
        БОЙ_КРИПЕР_ЦЕЛ,
        БОЙ_КРИПЕР_ЗАДЕЛО,
        БОЙ_КРИПЕР_ЩИТ,
        ЛОПАТА_НЕ_УМЕЮ,
        РЫБА_В_ДЕЛЕ,
        БЛОКИ_ИДУ,
        БЛОКИ_РЯДОМ,
        БЛОКИ_СПАСИБО,
        БЛОКИ_ПЕРЕЕХАЛ,
        БЛОКИ_УБЕЖАЛ,
        БЛОКИ_МНОГО,
        БЛОКИ_ДАЙ,
        САЖЕНЦЫ_ИДУ,
        РОЩА_ИДУ,
        САЖЕНЦЫ_СПАСИБО,
        САЖЕНЦЫ_МНОГО,
        ИНСТР_САМ_ТОПОР,
        ИНСТР_ТОПОР_В_ЛЕСУ,
        ИНСТР_СПАСИБО,
        ИНСТР_ДЕРЕВА_НЕТ,
        ИНСТР_СДЕЛАЛ,
        ИНСТР_ИДУ,
        ВЕРСТАК_ГДЕ,
        ВЕРСТАК_ПОКАЖУ,
        ВЕРСТАК_ГДЕ_ХОЧЕШЬ,
        ВЕРСТАК_ПОСТАВИЛ,
        КАМЕНЬ_ИДУ,
        КАМЕНЬ_РЯДОМ,
        КАМЕНЬ_УБЕЖАЛ,
        КАМЕНЬ_ДАЙ,
        КАМЕНЬ_СПАСИБО,
        КАМЕНЬ_КИРКА_ТУТ,
        КАМЕНЬ_СДЕЛАЛ,
        ШАХТА_ВСКРЫЛ,
        ШАХТА_ЗАМЕТИЛ,
        ШАХТА_СЛЫШУ_БОЮСЬ,
        ШАХТА_СЛЫШУ_НЕ_БОЮСЬ,
        ШАХТА_ОТДАЮ,
        ШАХТА_ПРИМЕТА,
        ШАХТА_ПЫШНАЯ,
        ШАХТА_ЯГОДЫ_ЧТО,
        ШАХТА_ЯГОДЫ_СЪЕЛ,
        ШАХТА_КАРСТОВАЯ,
        ШАХТА_ВСПОМНИЛ,
        ШАХТА_ПРОСИТСЯ,
        ШАХТА_ПОШЛИ,
        ШАХТА_НЕ_ВЗЯЛ,
        ШАХТА_ДНЁМ_ПРОСИТСЯ,
        ШАХТА_ДНЁМ_ПОШЛИ,
        ШАХТА_ДНЁМ_НЕТ,
        БОЙ_ПРОСИТСЯ_НОЧЬЮ,
        БОЙ_ХОТЕЛ_ДРАТЬСЯ,
        ДОЛГИЙ_ПУТЬ,
        ДОЛГИЙ_БЕГ,
        ШАХТА_ЗАБРОШЕННАЯ,
        ШАХТА_ТЕЛЕЖКА,
        ШАХТА_ПАУТИНА,
        ШАХТА_РЕЛЬСЫ,
        ШАХТА_СПАВНЕР_ПАУКОВ,
        ШАХТА_ТЕМНИЦА,
        ШАХТА_СПАВНЕР,
        ШАХТА_СПАВНЕР_СЛОМАН,
        ШАХТА_ФАКЕЛ,
        ШАХТА_КРЕПОСТЬ,
        ШАХТА_БИБЛИОТЕКА,
        ШАХТА_РАМКА,
        ШАХТА_ЧЕШУЙНИЦА,
        ШАХТА_ПОРТАЛ_КРАЙ,
        ШАХТА_ГОРОД,
        ШАХТА_КРИКУН,
        ШАХТА_ВАРДЕН,
        ШАХТА_ЗАЛЫ,
        ШАХТА_ИСПЫТАНИЕ,
        ШАХТА_БРИЗ,
        ШАХТА_ХРАНИЛИЩЕ,
        ШАХТА_РАЗРУШЕННЫЙ_ПОРТАЛ,
        ШАХТА_ПОРТАЛ_АД,
        ШАХТА_ТЬМА,
        ШАХТА_ЖЕОДА,
        ШАХТА_ЖЕОДА_ИГРАЕТ,
        ШАХТА_КОСТИ,
        ШАХТА_КАНЬОН,
        ШАХТА_КАНЬОН_ЛАВА,
        ШАХТА_ОГРОМНАЯ,
        ШАХТА_СЛИЗЕНЬ,
        ШАХТА_ВЕРНУЛСЯ,
        ШАХТА_ДРАКОН,
        ИНВ_ДОМОЙ,
        ИНВ_ЗАБИТ,
        ИНВ_ВЫКИНУЛ,
        ИНВ_ДОГОНЮ,
        ДОМОЙ_ИДУ,
        ДОМОЙ_ЗЛОЙ,
        ДОМОЙ_БЕЗ_СИЛ,
        ПЕРВАЯ_ФРАЗА,
        ГОРИТ,
        ШАХТА_ПЕРВОЕ_ЖЕЛЕЗО,
        ШАХТА_ПЕРВЫЙ_ЛАЗУРИТ,
        ШАХТА_ПЕРВОЕ_ЗОЛОТО,
        ШАХТА_ПЕРВАЯ_КРАСНАЯ,
        ШАХТА_ПЕРВЫЙ_АЛМАЗ,
        ШАХТА_ПЕРВЫЙ_ИЗУМРУД,
        ШАХТА_НАУЧИЛСЯ,
        ШАХТА_ПЕРВЫЙ_УГОЛЬ,
        ШАХТА_ОТДАЛ_РУДУ,
        САМ_В_ШАХТУ_ИДУ,
        САМ_В_ШАХТУ_ПОСЛЕ_ДОЖДЯ,
        САМ_В_ШАХТУ_ТЫ_ПРИШЁЛ,
        САМ_В_ШАХТУ_Я_С_ТОБОЙ,
        ШАХТА_КИРКА_ТРЕЩИТ,
        ШАХТА_КИРКА_ХОЗЯЙКИ_ВСЁ,
        ШАХТА_ДАЙ_КИРКУ,
        ШАХТА_КИРКА_ВСЁ,
        ШАХТА_НЕ_ВЗЯТЬ,
        ШАХТА_ЛАВА_ЗА,
        ШАХТА_ЛАВА_У,
        ШАХТА_УСТАЛ,
        ШАХТА_БЕЗ_СИЛ,
        СОН_НЕТ_ВТОРОЙ,
        СОН_ТЫ_ПОСТАВИЛ,
        СОН_ОДИН_ДАЛЕКО,
        СОН_ТЫ_НЕДАЛЕКО,
        СОН_ТЫ_ТУТ
    );
    private static final Map<ResourceLocation, Integer> ПРИОРИТЕТ = new LinkedHashMap<>();
    private static final double РЯДОМ = 16.0;
    private static final Pattern МЕТКА = Pattern.compile("\\[([^\\]]+)\\]");
    private static final Pattern ХВОСТ = Pattern.compile("\\s*\\[([^\\]]+)\\]\\s*$");
    private static final Map<ResourceLocation, List<Lines.Реплика>> ПРО = new LinkedHashMap<>();
    private static final Map<ResourceLocation, String> ЗОВУТ = new LinkedHashMap<>();
    private static int отложено;
    private static final String ПАПКА = "assets/mcfriend/lines/";
    private static final Pattern С_НОМЕРОМ = Pattern.compile("^\\d+\\.\\s*(.*)$");
    private static final Pattern ПРИОРИТЕТ_СТРОКА = Pattern.compile("^приоритет\\s+(-?\\d+)$");
    private static final Pattern ВЗГЛЯД_СТРОКА = Pattern.compile("^взгляд\\s+(.+)$");
    private static final Pattern ГОЛОС_СТРОКА = Pattern.compile("^голос\\s+(.+)$");
    private static final String ПОТОМ = ", потом ";
    private static final Map<String, Integer> ВЗГЛЯДЫ = Map.ofEntries(
        Map.entry("удивление", 6),
        Map.entry("прищур", 3),
        Map.entry("испуг", 5),
        Map.entry("обычный", 0),
        Map.entry("сильный прищур", 7),
        Map.entry("вопрос", 8),
        Map.entry("радость", 9),
        Map.entry("не испугался", 10),
        Map.entry("злость", 11),
        Map.entry("грусть", 12),
        Map.entry("обида", 13),
        Map.entry("недовольный", 14),
        Map.entry("настороженный", 15),
        Map.entry("страх", 16)
    );
    static final double ТЕБЕ_СЛЫШНО = 16.0;
    private static final Map<ResourceLocation, Integer> ВЗГЛЯД = new LinkedHashMap<>();
    private static final Map<ResourceLocation, String> ГОЛОС = new LinkedHashMap<>();
    private static final Map<ResourceLocation, String> ГОЛОС_СНАЧАЛА = new LinkedHashMap<>();
    private static final Map<ResourceLocation, ResourceLocation> ГРУППА = new LinkedHashMap<>();
    private static final Pattern ГРУППА_СТРОКА = Pattern.compile("^группа\\s+([a-z0-9_]+)$");
    private static final Set<ResourceLocation> БОИТСЯ = new HashSet<>();
    private static final Set<ResourceLocation> ВЕНОЙ = new HashSet<>();
    private static final Map<ResourceLocation, Double> ИЗДАЛЕКА = new LinkedHashMap<>();
    private static final Pattern ИЗДАЛЕКА_СТРОКА = Pattern.compile("^издалека(?:\\s+(\\d+))?$");
    private static final double ИЗДАЛЕКА_ОБЫЧНО = 16.0;
    private static final double ВЫСОКО = Math.sin(Math.toRadians(60.0));

    private Lines() {
    }

    private static Set<String> обстановка() {
        Set<String> все = new LinkedHashSet<>(
            List.of(
                "близко",
                "рядом",
                "видел",
                "у реки",
                "есть кровать",
                "нет кровати",
                "есть укрытие",
                "под крышей",
                "не под крышей",
                "нарочно",
                "случайно",
                "сухой",
                "ты под дождём",
                "не дома",
                "есть печка",
                "печка горит",
                "под деревом",
                "не под деревом",
                "мокрый",
                "энергия 0-3",
                "энергия 3-5",
                "энергия 5-7",
                "энергия 7-9",
                "энергия 9-10",
                "бодрый",
                "уставший",
                "без сил",
                "лёг с тобой",
                "в обмороке",
                "дом далеко",
                "своя",
                "твоя",
                "ничья",
                "колесом",
                "сам",
                "кровати нет"
            )
        );
        все.addAll(Enemies.ГРУППЫ);
        все.addAll(Enemies.ПРИМЕТЫ);
        все.addAll(List.of("ясно", "у дома", "на меня"));
        все.addAll(List.of("один злой", "много злых"));
        все.addAll(
            List.of(
                "неуверенный",
                "нейтральный",
                "уверенный",
                "кулаки",
                "много",
                "разные",
                "ранен",
                "ещё",
                "вместе",
                "меч",
                "броня",
                "лук",
                "стрелы",
                "щит",
                "умеет алмазный",
                "деревянный",
                "каменный",
                "железный",
                "золотой",
                "алмазный",
                "незеритовый",
                "кожаная",
                "кольчужная",
                "железная",
                "золотая",
                "алмазная",
                "незеритовая",
                "в воде",
                "на суше",
                "в деревне"
            )
        );
        все.addAll(List.of("деревянная", "каменная"));
        все.add("ты пришёл");
        все.add("под");
        все.addAll(List.of("первый такой", "раз 1", "раз 2", "раз 3"));
        все.addAll(List.of("охота", "выше", "ниже", "за преградой", "сырое", "ел сам"));
        все.addAll(
            List.of(
                "уголь",
                "железо",
                "золото",
                "красная пыль",
                "лазурит",
                "алмаз",
                "изумруд",
                "в темноте",
                "кто-то",
                "за стеной",
                "лава сверху",
                "лава звук",
                "гравий",
                "вода сверху",
                "пышная",
                "карстовая",
                "летучая мышь",
                "спрут",
                "аксолотль",
                "общее",
                "снова",
                "засвечусь"
            )
        );
        все.add("туда");
        все.addAll(List.of("зачарованное яблоко", "незерит", "тотем", "элитры", "свой в деревне"));
        все.addAll(List.of("дом", "первый взгляд", "зазвенел"));
        все.addAll(List.of("роща есть", "рощи нет"));
        все.add("железа нет");
        все.addAll(Structures.метки());

        for (HomeGuess.Ступень с : HomeGuess.Ступень.values()) {
            все.add(с.слово);
        }

        for (HomeEvents.Как к : HomeEvents.Как.values()) {
            все.add(к.слово);
        }

        return Collections.unmodifiableSet(все);
    }

    public static String меткаЭнергии(double сил) {
        return сил < 3.0
            ? ЭНЕРГИЯ_МЕТКИ.get(0)
            : (сил < 5.0 ? ЭНЕРГИЯ_МЕТКИ.get(1) : (сил < 7.0 ? ЭНЕРГИЯ_МЕТКИ.get(2) : (сил < 9.0 ? ЭНЕРГИЯ_МЕТКИ.get(3) : ЭНЕРГИЯ_МЕТКИ.get(4))));
    }

    public static ResourceLocation подарок(String род, String место) {
        return McFriend.id("gift_" + род + "_" + место);
    }

    private static Set<ResourceLocation> подарки() {
        Set<ResourceLocation> все = new LinkedHashSet<>();

        for (String род : List.of("pickaxe", "axe", "shovel", "hoe")) {
            for (String место : List.of("thanks", "spare", "third", "better_spare", "better_main")) {
                все.add(подарок(род, место));
            }
        }

        все.add(подарок("axe", "too_good"));
        все.add(подарок("hoe", "too_good"));
        все.add(подарок("pickaxe", "too_good"));
        все.addAll(List.of(ПОДАРОК_УДОЧКА, ПОДАРОК_ЗАНЯТ, ПОДАРОК_ПОЧТИ, ПОДАРОК_НЕКУДА, ПОДАРОК_МНОГО));
        return Collections.unmodifiableSet(все);
    }

    private static Set<ResourceLocation> вместе(Set<ResourceLocation> было, ResourceLocation... ещё) {
        Set<ResourceLocation> все = new HashSet<>(было);
        Collections.addAll(все, ещё);
        return Set.copyOf(все);
    }

    public static ResourceLocation цветок(String имя) {
        return McFriend.id("flower_" + имя);
    }

    private static Set<ResourceLocation> цветы() {
        Set<ResourceLocation> все = new LinkedHashSet<>();

        for (String имя : ЦВЕТЫ_ОБЫЧНЫЕ) {
            все.add(цветок(имя));
        }

        for (String имя : ЦВЕТЫ_ОСОБЫЕ) {
            все.add(цветок(имя));
        }

        все.add(ЦВЕТЫ_РАЗНЫЕ);
        return Collections.unmodifiableSet(все);
    }

    public static boolean дождь(ResourceLocation вид) {
        return ДОЖДЬ_НАЧАЛСЯ.equals(вид)
            || ДОЖДЬ_БЕЖИТ.equals(вид)
            || ДОЖДЬ_УКРЫЛСЯ.equals(вид)
            || ДОЖДЬ_ДОМА.equals(вид)
            || ДОЖДЬ_НЕГДЕ.equals(вид)
            || ДОЖДЬ_ЖДЁТ.equals(вид)
            || ДОЖДЬ_КОНЧИЛСЯ.equals(вид)
            || СНЕГ.equals(вид);
    }

    public static boolean грохот(ResourceLocation вид) {
        return ВЗРЫВ.equals(вид) || МОЛНИЯ.equals(вид) || СПРЯТАЛСЯ.equals(вид) || КРОВАТЬ.equals(вид) || ФИТИЛЬ.equals(вид) || ПОСЛЕ_ФИТИЛЯ.equals(вид);
    }

    public static boolean вода(ResourceLocation вид) {
        return ПЕРЕД_ВОДОЙ.equals(вид) || ПЛЮХ.equals(вид) || ВЫЛЕЗ.equals(вид);
    }

    private static Integer взгляд(String слово) {
        Integer встроенное = ВЗГЛЯДЫ.get(слово);
        return встроенное != null ? встроенное : Trick.свой(слово);
    }

    private static boolean тыРядом(Entity кто) {
        return кто.level().getNearestPlayer(кто.getX(), кто.getY(), кто.getZ(), 16.0, ты -> !ты.isSpectator() && ты.isAlive()) != null;
    }

    private static List<String> прочитать(String имя) {
        String файл = "assets/mcfriend/lines/" + имя + ".md";

        try (InputStream in = Lines.class.getClassLoader().getResourceAsStream(файл)) {
            return in == null ? null : new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList();
        } catch (Exception беда) {
            McFriend.LOGGER.warn("Реплики: {} не прочитался — {}", файл, беда.toString());
            return null;
        }
    }

    private static String группа(List<String> строки) {
        for (String строка : строки) {
            Matcher м = ГРУППА_СТРОКА.matcher(строка.trim().toLowerCase(Locale.ROOT));
            if (м.matches()) {
                return м.group(1);
            }
        }

        return null;
    }

    public static void load() {
        ПРО.clear();
        ЗОВУТ.clear();
        ПРИОРИТЕТ.clear();
        ВЗГЛЯД.clear();
        ГОЛОС.clear();
        ГОЛОС_СНАЧАЛА.clear();
        БОИТСЯ.clear();
        ВЕНОЙ.clear();
        ИЗДАЛЕКА.clear();
        отложено = 0;
        ГРУППА.clear();

        for (ResourceLocation вид : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            List<String> строки = прочитать("minecraft".equals(вид.getNamespace()) ? вид.getPath() : вид.getNamespace() + "_" + вид.getPath());
            if (строки != null) {
                String группа = группа(строки);
                if (группа != null) {
                    ГРУППА.put(вид, McFriend.id(группа));
                } else {
                    разобрать(вид, строки);
                }
            }
        }

        for (ResourceLocation группа : new LinkedHashSet<>(ГРУППА.values())) {
            List<String> строки = прочитать(группа.getPath());
            if (строки == null) {
                McFriend.LOGGER.warn("Реплики: группы «{}» нет — файла {}{}.md не нашлось", группа.getPath(), "assets/mcfriend/lines/", группа.getPath());
            } else {
                разобрать(группа, строки);
            }
        }

        for (ResourceLocation что : НЕ_ЗВЕРИ) {
            List<String> строки = прочитать(что.getPath());
            if (строки != null) {
                разобрать(что, строки);
            }
        }

        for (ResourceLocation что : ЦВЕТЫ) {
            List<String> строки = прочитать(что.getPath());
            if (строки != null) {
                разобрать(что, строки);
            }
        }

        for (ResourceLocation что : ЕДА) {
            List<String> строки = прочитать(что.getPath());
            if (строки != null) {
                разобрать(что, строки);
            }
        }

        for (ResourceLocation что : ПОДАРКИ) {
            List<String> строки = прочитать(что.getPath());
            if (строки != null) {
                разобрать(что, строки);
            } else {
                McFriend.LOGGER.warn("Реплики: нет файла {}{}.md (инструменты, список беты п. 22)", "assets/mcfriend/lines/", что.getPath());
            }
        }

        int всего = ПРО.values().stream().mapToInt(List::size).sum();
        McFriend.LOGGER.info("Реплики: {} зверей, {} фраз; ещё {} ждут условий и пока молчат", ПРО.size(), всего, отложено);
    }

    private static void разобрать(ResourceLocation вид, List<String> строки) {
        ЗОВУТ.put(вид, вид.getPath());
        ПРИОРИТЕТ.put(вид, 1);

        for (String сырая : строки) {
            String строка = сырая.trim();
            if (строка.startsWith("# ")) {
                ЗОВУТ.put(вид, строка.substring(2).trim());
            } else if ("боится".equals(строка.toLowerCase(Locale.ROOT))) {
                БОИТСЯ.add(вид);
            } else if ("значок вена".equals(строка.toLowerCase(Locale.ROOT))) {
                ВЕНОЙ.add(вид);
            } else {
                Matcher издалека = ИЗДАЛЕКА_СТРОКА.matcher(строка.toLowerCase(Locale.ROOT));
                if (издалека.matches()) {
                    ИЗДАЛЕКА.put(вид, издалека.group(1) == null ? 16.0 : Double.parseDouble(издалека.group(1)));
                } else {
                    Matcher приоритет = ПРИОРИТЕТ_СТРОКА.matcher(строка.toLowerCase(Locale.ROOT));
                    if (приоритет.matches()) {
                        ПРИОРИТЕТ.put(вид, Integer.parseInt(приоритет.group(1)));
                    } else {
                        Matcher взгляд = ВЗГЛЯД_СТРОКА.matcher(строка.toLowerCase(Locale.ROOT));
                        if (взгляд.matches()) {
                            Integer какой = взгляд(взгляд.group(1).trim());
                            if (какой != null) {
                                ВЗГЛЯД.put(вид, какой);
                            } else {
                                McFriend.LOGGER.warn("Реплики: у «{}» взгляд «{}» мод не знает — знает {}", вид, взгляд.group(1).trim(), ВЗГЛЯДЫ.keySet());
                            }
                        } else {
                            Matcher голос = ГОЛОС_СТРОКА.matcher(строка.toLowerCase(Locale.ROOT));
                            if (голос.matches()) {
                                String какой = голос.group(1).trim();
                                String сначала = null;
                                int потом = какой.indexOf(", потом ");
                                if (потом >= 0) {
                                    сначала = какой.substring(0, потом).trim();
                                    какой = какой.substring(потом + ", потом ".length()).trim();
                                }

                                if (Sounds.знаю(какой) && (сначала == null || Sounds.знаю(сначала))) {
                                    ГОЛОС.put(вид, какой);
                                    if (сначала != null) {
                                        ГОЛОС_СНАЧАЛА.put(вид, сначала);
                                    }
                                } else {
                                    McFriend.LOGGER.warn("Реплики: у «{}» голос «{}» мод не знает", вид, голос.group(1).trim());
                                }
                            } else {
                                Matcher номер = С_НОМЕРОМ.matcher(строка);
                                if (номер.matches()) {
                                    String текст = номер.group(1).trim();
                                    if (текст.contains("(")) {
                                        отложено++;
                                    } else {
                                        Lines.Реплика реплика = реплика(текст);
                                        if (реплика == null) {
                                            отложено++;
                                        } else if (!реплика.текст().isEmpty()) {
                                            ПРО.computeIfAbsent(вид, любой -> new ArrayList<>()).add(реплика);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static Lines.Реплика реплика(String строка) {
        List<String> условия = new ArrayList<>();
        List<Lines.Часть> части = new ArrayList<>();
        Integer взгляд = null;
        String голос = null;
        int пауза = 0;
        boolean моргнуть = false;
        Integer взглядВсей = null;
        String голосВсей = null;
        String тело = строка.trim();
        List<String> хвост = new ArrayList<>();

        for (Matcher конец = ХВОСТ.matcher(тело); конец.find(); конец = ХВОСТ.matcher(тело)) {
            хвост.add(0, конец.group(1));
            тело = тело.substring(0, конец.start()).trim();
        }

        boolean мурчитВКонце = false;

        for (String сырая : хвост) {
            if ("мурчит".equals(сырая.trim().toLowerCase(Locale.ROOT))) {
                мурчитВКонце = true;
            } else {
                Lines.Что что = разобрать(сырая, строка);
                if (что == null) {
                    return null;
                }

                взглядВсей = что.взгляд() != null ? что.взгляд() : взглядВсей;
                голосВсей = что.голос() != null ? что.голос() : голосВсей;
                if (что.условие() != null) {
                    условия.add(что.условие());
                }
            }
        }

        for (String сырой : Bubble.нарезать(тело)) {
            Matcher м = МЕТКА.matcher(сырой);

            while (м.find()) {
                Matcher какПауза = ПАУЗА.matcher(м.group(1).trim().toLowerCase(Locale.ROOT));
                if (какПауза.matches()) {
                    пауза = Math.round(Float.parseFloat(какПауза.group(1).replace(',', '.')) * 20.0F);
                } else if ("моргнуть".equals(м.group(1).trim().toLowerCase(Locale.ROOT))) {
                    моргнуть = true;
                } else if ("мурчит".equals(м.group(1).trim().toLowerCase(Locale.ROOT))) {
                    части.add(new Lines.Часть("", взгляд, "мурчит", пауза, моргнуть));
                    пауза = 0;
                    моргнуть = false;
                } else {
                    Lines.Что что = разобрать(м.group(1), строка);
                    if (что == null) {
                        return null;
                    }

                    взгляд = что.взгляд() != null ? что.взгляд() : взгляд;
                    голос = что.голос() != null ? что.голос() : голос;
                    if (что.условие() != null) {
                        условия.add(что.условие());
                    }
                }
            }

            String текст = МЕТКА.matcher(сырой).replaceAll("").trim();
            if (!текст.isEmpty()) {
                части.add(new Lines.Часть(текст, взгляд, голос, пауза, моргнуть));
                пауза = 0;
                моргнуть = false;
            }
        }

        if (мурчитВКонце) {
            части.add(new Lines.Часть("", взгляд, "мурчит", пауза, моргнуть));
        }

        if (взглядВсей != null || голосВсей != null) {
            for (int i = 0; i < части.size(); i++) {
                Lines.Часть ч = части.get(i);
                части.set(
                    i,
                    new Lines.Часть(ч.текст(), ч.взгляд() != null ? ч.взгляд() : взглядВсей, ч.голос() != null ? ч.голос() : голосВсей, ч.пауза(), ч.моргнуть())
                );
            }
        }

        StringBuilder текст = new StringBuilder();

        for (Lines.Часть ч : части) {
            текст.append(текст.isEmpty() ? "" : " ").append(ч.текст().isEmpty() && "мурчит".equals(ч.голос()) ? "(мурчит)" : ч.текст());
        }

        return new Lines.Реплика(текст.toString(), List.copyOf(условия), List.copyOf(части));
    }

    private static Lines.Что разобрать(String сырая, String строка) {
        String метка = сырая.trim().toLowerCase(Locale.ROOT);
        Matcher какВзгляд = ВЗГЛЯД_СТРОКА.matcher(метка);
        if (какВзгляд.matches()) {
            Integer взгляд = взгляд(какВзгляд.group(1).trim());
            if (взгляд == null) {
                McFriend.LOGGER.warn("Реплики: [{}] — такого взгляда мод не знает, знает {}; «{}» пока молчит", метка, ВЗГЛЯДЫ.keySet(), строка);
                return null;
            } else {
                return new Lines.Что(взгляд, null, null);
            }
        } else {
            Matcher какГолос = ГОЛОС_СТРОКА.matcher(метка);
            if (какГолос.matches()) {
                String голос = какГолос.group(1).trim();
                if (!Sounds.знаю(голос)) {
                    McFriend.LOGGER.warn("Реплики: [{}] — такого голоса мод не знает; «{}» пока молчит", метка, строка);
                    return null;
                } else {
                    return new Lines.Что(null, голос, null);
                }
            } else if (ПОВАДКИ.contains(метка)) {
                return new Lines.Что(null, null, метка);
            } else if (!УСЛОВИЯ.contains(метка) && !ОБСТАНОВКА.contains(метка)) {
                McFriend.LOGGER.warn("Реплики: метку [{}] мод не знает — «{}» пока молчит", метка, строка);
                return null;
            } else {
                return new Lines.Что(null, null, метка);
            }
        }
    }

    public static boolean знаем(Entity кто) {
        return знаем(имя(кто));
    }

    public static boolean знаем(ResourceLocation вид) {
        return !ПРО.getOrDefault(вид, List.of()).isEmpty();
    }

    public static boolean сМетками(ResourceLocation вид, Set<String> метки) {
        for (Lines.Реплика р : ПРО.getOrDefault(вид, List.of())) {
            if (р.условия().containsAll(метки)) {
                return true;
            }
        }

        return false;
    }

    public static boolean сМеткой(ResourceLocation вид, String метка) {
        for (Lines.Реплика р : ПРО.getOrDefault(вид, List.of())) {
            if (р.условия().contains(метка)) {
                return true;
            }
        }

        return false;
    }

    public static Lines.Фраза про(Entity кто, Met встречи, RandomSource жребий) {
        return про(имя(кто), кто, встречи, жребий);
    }

    public static Lines.Фраза про(ResourceLocation вид, Entity кто, Met встречи, RandomSource жребий) {
        return про(вид, кто, встречи, жребий, Set.of());
    }

    public static Lines.Фраза про(ResourceLocation вид, Entity кто, Met встречи, RandomSource жребий, Set<String> есть) {
        return про(вид, кто, встречи, жребий, есть, Set.of());
    }

    public static Lines.Фраза про(ResourceLocation вид, Entity кто, Met встречи, RandomSource жребий, Set<String> есть, Set<String> нужно) {
        List<Lines.Реплика> можно = new ArrayList<>();

        for (Lines.Реплика р : ПРО.getOrDefault(вид, List.of())) {
            if (р.условия().containsAll(нужно) && выполнено(р, вид, кто, встречи, есть)) {
                можно.add(р);
            }
        }

        if (можно.isEmpty()) {
            return new Lines.Фраза(List.of(), взгляд(вид), голос(вид));
        }

        if (кто != null
            && можно.stream().anyMatch(рx -> рx.условия().contains("тебе"))
            && (!тыРядом(кто) || кто instanceof BoryaEntity боря && боря.тебяНеВидит(null))) {
            List<Lines.Реплика> безТебя = new ArrayList<>();

            for (Lines.Реплика р : можно) {
                if (!р.условия().contains("тебе")) {
                    безТебя.add(р);
                }
            }

            if (!безТебя.isEmpty()) {
                можно = безТебя;
            }
        }

        List<Lines.Реплика> впервые = new ArrayList<>();
        boolean перваяВстреча = встречи.встреч(вид) == 0;

        for (Lines.Реплика р : можно) {
            if (р.условия().contains("впервые") || перваяВстреча && р.условия().contains("первой")) {
                впервые.add(р);
            }
        }

        if (!впервые.isEmpty()) {
            можно = впервые;
        }

        Set<String> было = встречи.колода(вид);
        List<Lines.Реплика> свежие = new ArrayList<>();

        for (Lines.Реплика р : можно) {
            if (!было.contains(р.текст())) {
                свежие.add(р);
            }
        }

        if (свежие.isEmpty()) {
            было.clear();
            String прошлая = встречи.прошлая(вид);

            for (Lines.Реплика р : можно) {
                if (!р.текст().equals(прошлая)) {
                    свежие.add(р);
                }
            }

            if (свежие.isEmpty()) {
                свежие.addAll(можно);
            }
        }

        Lines.Реплика выбрана = свежие.get(жребий.nextInt(свежие.size()));
        String взята = выбрана.текст();
        было.add(взята);
        встречи.прошлая(вид, взята);
        if (выбрана.условия().contains("один раз")) {
            встречи.сказалРаз(вид, взята);
        }

        return собрать(выбрана, вид);
    }

    public static List<Lines.Фраза> все(ResourceLocation вид) {
        List<Lines.Фраза> все = new ArrayList<>();

        for (Lines.Реплика р : ПРО.getOrDefault(вид, List.of())) {
            все.add(собрать(р, вид));
        }

        return все;
    }

    private static Lines.Фраза собрать(Lines.Реплика выбрана, ResourceLocation вид) {
        int взглядЗверя = взгляд(вид);
        String голосЗверя = голос(вид);
        String голосСначала = ГОЛОС_СНАЧАЛА.get(вид);
        List<Lines.Кусок> куски = new ArrayList<>();

        for (Lines.Часть ч : выбрана.части()) {
            String голосКуска = ч.голос() != null ? ч.голос() : (куски.isEmpty() && голосСначала != null ? голосСначала : голосЗверя);
            куски.add(new Lines.Кусок(ч.текст(), ч.взгляд() != null ? ч.взгляд() : взглядЗверя, голосКуска, ч.пауза(), ч.моргнуть()));
        }

        Set<String> повадки = new HashSet<>(выбрана.условия());
        повадки.retainAll(ПОВАДКИ);
        if (ВЕНОЙ.contains(вид)) {
            повадки.add("вена");
        }

        return new Lines.Фраза(List.copyOf(куски), взглядЗверя, голосЗверя, Set.copyOf(повадки));
    }

    public static Set<String> тексты(ResourceLocation вид, String условие) {
        Set<String> все = new HashSet<>();

        for (Lines.Реплика р : ПРО.getOrDefault(вид, List.of())) {
            if (р.условия().contains(условие)) {
                все.add(р.текст());
            }
        }

        return все;
    }

    private static boolean выполнено(Lines.Реплика р, ResourceLocation вид, Entity кто, Met встречи, Set<String> есть) {
        int встреч = встречи.встреч(вид);

        for (String условие : р.условия()) {
            boolean да = switch (условие) {
                case "нет других" -> !естьТакиеЖе(кто);
                case "впервые" -> встреч == 0;
                case "уже видел" -> встреч > 0;
                case "один раз" -> !встречи.сказанаРаз(вид, р.текст());
                case "есть шерсть" -> {
                    if (кто instanceof Sheep овца && !овца.isSheared()) {
                        yield true;
                    }

                    yield false;
                }
                case "стриженая" -> {
                    if (кто instanceof Sheep овца && овца.isSheared()) {
                        yield true;
                    }

                    yield false;
                }
                case "ручной" -> ручной(кто);
                case "дикий" -> !ручной(кто);
                case "сидит" -> сидит(кто);
                case "не сидит" -> !сидит(кто);
                case "с торговцем" -> сТорговцем(кто);
                case "без торговца" -> !сТорговцем(кто);
                case "встречал торговца" -> встречи.встреч(ТОРГОВЕЦ) > 0;
                case "не встречал торговца" -> встречи.встреч(ТОРГОВЕЦ) == 0;
                case "пятится", "не моргает", "тебе", "храбрится", "прячется", "под кровать", "смотрит на вещи", "вена", "на рельсы" -> true;
                case "близко", "рядом", "видел", "у реки", "есть кровать", "нет кровати", "есть укрытие", "под крышей", "не под крышей", "нарочно", "случайно" -> есть.contains(
                    условие
                );
                case "первой" -> true;
                case "летает" -> летает(кто);
                case "висит" -> {
                    if (кто instanceof Bat мышь && мышь.isResting()) {
                        yield true;
                    }

                    yield false;
                }
                case "в снегу" -> вСнегу(кто);
                case "не в снегу" -> !вСнегу(кто);
                case "высоко" -> солнцеВысоко(кто);
                case "полнолуние" -> кто.level().getMoonPhase() == 0;
                default -> ОБСТАНОВКА.contains(условие) && есть.contains(условие);
            };
            if (!да) {
                return false;
            }
        }

        return true;
    }

    public static boolean ручной(Entity кто) {
        return кто instanceof TamableAnimal зверь ? зверь.isTame() : кто instanceof AbstractHorse лошадь && лошадь.isTamed();
    }

    private static boolean сидит(Entity кто) {
        return кто instanceof TamableAnimal зверь && зверь.isInSittingPose();
    }

    public static boolean боится(Entity кто) {
        return БОИТСЯ.contains(имя(кто));
    }

    public static boolean боится(ResourceLocation вид) {
        return БОИТСЯ.contains(вид);
    }

    public static boolean издалека(Entity кто) {
        return ИЗДАЛЕКА.containsKey(имя(кто));
    }

    public static double издалекаДаль(Entity кто) {
        return ИЗДАЛЕКА.getOrDefault(имя(кто), 0.0);
    }

    private static boolean летает(Entity кто) {
        return кто instanceof Bat мышь && !мышь.isResting();
    }

    private static boolean сТорговцем(Entity кто) {
        return !кто.level().getEntitiesOfClass(WanderingTrader.class, кто.getBoundingBox().inflate(16.0), Entity::isAlive).isEmpty();
    }

    public static int приоритет(Entity кто) {
        return ПРИОРИТЕТ.getOrDefault(имя(кто), 1);
    }

    public static int взгляд(ResourceLocation вид) {
        return ВЗГЛЯД.getOrDefault(вид, 6);
    }

    private static String голос(ResourceLocation вид) {
        return ГОЛОС.getOrDefault(вид, "спокойно");
    }

    private static boolean вСнегу(Entity кто) {
        BlockPos где = кто.blockPosition();
        return кто.level().getBiome(где).value().coldEnoughToSnow(где);
    }

    private static boolean солнцеВысоко(Entity кто) {
        return Math.cos(кто.level().getSunAngle(1.0F)) >= ВЫСОКО;
    }

    private static boolean естьТакиеЖе(Entity кто) {
        EntityType<?> вид = кто.getType();
        return !кто.level().getEntities(кто, кто.getBoundingBox().inflate(16.0), рядом -> рядом.getType() == вид && рядом.isAlive()).isEmpty();
    }

    public static ResourceLocation имя(Entity кто) {
        ResourceLocation вид = BuiltInRegistries.ENTITY_TYPE.getKey(кто.getType());
        return ГРУППА.getOrDefault(вид, вид);
    }

    public static String зовут(ResourceLocation вид) {
        return ЗОВУТ.getOrDefault(вид, вид.getPath());
    }

    public static Map<ResourceLocation, String> звери() {
        return Collections.unmodifiableMap(ЗОВУТ);
    }

    public static boolean незверь(ResourceLocation вид) {
        return НЕ_ЗВЕРИ.contains(вид) || ПОДАРКИ.contains(вид);
    }

    public static int сколько(ResourceLocation вид) {
        return ПРО.getOrDefault(вид, List.of()).size();
    }

    public static EntityType<?> вид(ResourceLocation имя) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(имя).orElse(null);
    }

    public record Кусок(String текст, int взгляд, String голос, int пауза, boolean моргнуть) {
        public Кусок(String текст, int взгляд, String голос) {
            this(текст, взгляд, голос, 0, false);
        }

        public Кусок(String текст, int взгляд, String голос, int пауза) {
            this(текст, взгляд, голос, пауза, false);
        }

        public boolean мурчит() {
            return this.текст.isEmpty() && "мурчит".equals(this.голос);
        }

        String слово() {
            return this.мурчит() ? "(мурчит)" : this.текст;
        }
    }

    private record Реплика(String текст, List<String> условия, List<Lines.Часть> части) {
    }

    public record Фраза(List<Lines.Кусок> куски, int взгляд, String голос, Set<String> повадки) {
        public Фраза(List<Lines.Кусок> куски, int взгляд, String голос) {
            this(куски, взгляд, голос, Set.of());
        }

        public boolean пусто() {
            return this.куски.isEmpty();
        }

        public boolean пятится() {
            return this.повадки.contains("пятится");
        }

        public boolean неМоргает() {
            return this.повадки.contains("не моргает");
        }

        public boolean вена() {
            return this.повадки.contains("вена");
        }

        public boolean тебе() {
            return this.повадки.contains("тебе");
        }

        public boolean храбрится() {
            return this.повадки.contains("храбрится");
        }

        public boolean прячется() {
            return this.повадки.contains("прячется");
        }

        public boolean подКровать() {
            return this.повадки.contains("под кровать");
        }

        public boolean наРельсы() {
            return this.повадки.contains("на рельсы");
        }

        public boolean наВещи() {
            return this.повадки.contains("смотрит на вещи");
        }

        public Lines.Фраза тон(String взгляд, String голос) {
            Integer лицо = взгляд == null ? null : Lines.взгляд(взгляд);
            List<Lines.Кусок> вышло = new ArrayList<>();

            for (Lines.Кусок к : this.куски) {
                вышло.add(new Lines.Кусок(к.текст(), лицо != null ? лицо : к.взгляд(), голос != null ? голос : к.голос(), к.пауза(), к.моргнуть()));
            }

            return new Lines.Фраза(List.copyOf(вышло), лицо != null ? лицо : this.взгляд, голос != null ? голос : this.голос, this.повадки);
        }

        public Lines.Фраза безИспуга() {
            List<Lines.Кусок> тише = new ArrayList<>();

            for (Lines.Кусок к : this.куски) {
                тише.add(
                    new Lines.Кусок(к.текст(), к.взгляд() == 5 ? 15 : к.взгляд(), "урон".equals(к.голос()) ? "ворчит" : к.голос(), к.пауза(), к.моргнуть())
                );
            }

            return new Lines.Фраза(List.copyOf(тише), this.взгляд == 5 ? 15 : this.взгляд, "урон".equals(this.голос) ? "ворчит" : this.голос, this.повадки);
        }

        public Lines.Фраза подставить(Map<String, String> слова) {
            if (слова.isEmpty()) {
                return this;
            }

            List<Lines.Кусок> вышло = new ArrayList<>();

            for (Lines.Кусок к : this.куски) {
                String т = к.текст();

                for (Entry<String, String> с : слова.entrySet()) {
                    String метка = "{" + с.getKey() + "}";

                    int i;
                    while ((i = т.indexOf(метка)) >= 0) {
                        String до = т.substring(0, i).stripTrailing();
                        boolean сБольшой = до.isEmpty() || до.endsWith(".") || до.endsWith("!") || до.endsWith("?");
                        String слово = с.getValue();
                        if (сБольшой && !слово.isEmpty()) {
                            слово = Character.toUpperCase(слово.charAt(0)) + слово.substring(1);
                        }

                        т = т.substring(0, i) + слово + т.substring(i + метка.length());
                    }
                }

                вышло.add(new Lines.Кусок(т, к.взгляд(), к.голос(), к.пауза(), к.моргнуть()));
            }

            return new Lines.Фраза(List.copyOf(вышло), this.взгляд, this.голос, this.повадки);
        }

        public String текст() {
            StringBuilder всё = new StringBuilder();

            for (Lines.Кусок к : this.куски) {
                всё.append(всё.isEmpty() ? "" : " ").append(к.слово());
            }

            return всё.toString();
        }

        public int взглядНачала() {
            return this.куски.isEmpty() ? this.взгляд : this.куски.get(0).взгляд();
        }

        public int взглядКуска(int с) {
            return с >= 0 && с < this.куски.size() ? this.куски.get(с).взгляд() : this.взгляд;
        }

        public float прогон(int с) {
            if (с >= 0 && с < this.куски.size()) {
                int лицо = this.куски.get(с).взгляд();
                int тиков = 0;

                for (int i = с; i < this.куски.size() && this.куски.get(i).взгляд() == лицо; i++) {
                    тиков += Bubble.висеть(this.куски.get(i));
                }

                return тиков / 20.0F;
            } else {
                return 0.0F;
            }
        }

        public float держать(int с) {
            if (с >= 0 && с < this.куски.size()) {
                int лицо = this.куски.get(с).взгляд();
                int тиков = 0;

                for (int i = с; i < this.куски.size() && this.куски.get(i).взгляд() == лицо; i++) {
                    тиков += Bubble.висеть(this.куски.get(i)) + this.куски.get(i).пауза();
                }

                return тиков / 20.0F;
            } else {
                return 0.0F;
            }
        }

        public float длится() {
            int тиков = 0;

            for (Lines.Кусок к : this.куски) {
                тиков += Bubble.висеть(к) + к.пауза();
            }

            return тиков / 20.0F;
        }
    }

    private record Часть(String текст, Integer взгляд, String голос, int пауза, boolean моргнуть) {
    }

    private record Что(Integer взгляд, String голос, String условие) {
    }
}
