package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;

public final class WorldSkills extends SavedData {
    private static final String ИМЯ = "mcfriend_skills";
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    private static final List<String> ИНСТРУМЕНТЫ_НА_СТЕНДЕ = List.of("borya.и1", "borya.и2", "borya.и3", "borya.и4", "borya.и5");
    private static final Factory<WorldSkills> FACTORY = new Factory<>(WorldSkills::новая, WorldSkills::load, null);
    private static volatile WorldSkills сейчас = new WorldSkills();
    volatile List<String> открытые = List.of();
    volatile int очкиБоя;
    volatile int уровеньБоя;
    volatile int опытБоя;
    volatile List<Integer> стенкиПоказаны;
    volatile List<String> узлыПоказаны;
    volatile Integer ступеньБояПоказана;
    volatile boolean замокБояСломан;
    volatile long прожито = -1L;
    volatile long часыБыли = -1L;
    volatile int очкиБориВзято;
    volatile int очкиБориПоказано;
    volatile Integer ступеньБориПоказана;
    volatile int очкиШахты;
    volatile int уровеньШахты;
    volatile int опытШахты;
    volatile List<Integer> стенкиШахтыПоказаны;
    volatile List<String> узлыШахтыПоказаны;
    volatile Integer ступеньШахтыПоказана;
    volatile boolean киркаШахтыПоказана;
    volatile long вместеВШахте;
    volatile List<String> рудыУчёбы = List.of();
    volatile boolean первыйУголь;
    volatile boolean первоеЖелезо;
    volatile boolean первыйЛазурит;
    volatile List<String> первыеРуды = List.of();
    volatile boolean первоеКопаниеЖдёт;
    volatile long окноШахтыОткрылосьМс;
    volatile boolean вернулсяВИгру;
    volatile long первоеКопаниеЖдётСМс;

    private WorldSkills() {
    }

    private static WorldSkills новая() {
        WorldSkills п = new WorldSkills();
        if (СТЕНД) {
            п.открытые = ИНСТРУМЕНТЫ_НА_СТЕНДЕ;
        }

        return п;
    }

    public static WorldSkills get() {
        return сейчас;
    }

    public static void register() {
        ServerWorldEvents.LOAD.register((сервер, мир) -> {
            if (мир.dimension() == Level.OVERWORLD) {
                открыт(мир);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(сервер -> сейчас = new WorldSkills());
        ServerTickEvents.END_SERVER_TICK.register(сервер -> BoryaProgress.тик(сервер.overworld()));
    }

    private static void открыт(ServerLevel мир) {
        сейчас = мир.getDataStorage().computeIfAbsent(FACTORY, "mcfriend_skills");
    }

    void изменено() {
        this.setDirty();
    }

    private static WorldSkills load(CompoundTag тег, Provider реестры) {
        WorldSkills п = new WorldSkills();
        п.открытые = строки(тег, "открытые");
        п.очкиБоя = тег.getInt("очкиБоя");
        п.уровеньБоя = тег.getInt("уровеньБоя");
        п.опытБоя = тег.getInt("опытБоя");
        п.стенкиПоказаны = тег.contains("стенкиПоказаны") ? числа(тег, "стенкиПоказаны") : null;
        п.узлыПоказаны = тег.contains("узлыПоказаны") ? строки(тег, "узлыПоказаны") : null;
        п.ступеньБояПоказана = тег.contains("ступеньБояПоказана") ? тег.getInt("ступеньБояПоказана") : null;
        п.замокБояСломан = тег.getBoolean("замокБояСломан");
        п.прожито = тег.contains("прожито") ? тег.getLong("прожито") : -1L;
        п.часыБыли = тег.contains("часыБыли") ? тег.getLong("часыБыли") : -1L;
        п.очкиБориВзято = тег.getInt("очкиБориВзято");
        п.очкиБориПоказано = тег.getInt("очкиБориПоказано");
        п.ступеньБориПоказана = тег.contains("ступеньБориПоказана") ? тег.getInt("ступеньБориПоказана") : null;
        п.очкиШахты = тег.getInt("очкиШахты");
        п.уровеньШахты = тег.getInt("уровеньШахты");
        п.опытШахты = тег.getInt("опытШахты");
        п.стенкиШахтыПоказаны = тег.contains("стенкиШахтыПоказаны") ? числа(тег, "стенкиШахтыПоказаны") : null;
        п.узлыШахтыПоказаны = тег.contains("узлыШахтыПоказаны") ? строки(тег, "узлыШахтыПоказаны") : null;
        п.ступеньШахтыПоказана = тег.contains("ступеньШахтыПоказана") ? тег.getInt("ступеньШахтыПоказана") : null;
        п.киркаШахтыПоказана = тег.getBoolean("киркаШахтыПоказана");
        п.вместеВШахте = тег.getLong("вместеВШахте");
        п.рудыУчёбы = тег.contains("рудыУчёбы") ? строки(тег, "рудыУчёбы") : List.of();
        п.первыйУголь = тег.getBoolean("первыйУголь");
        п.первоеЖелезо = тег.getBoolean("первоеЖелезо");
        п.первыйЛазурит = тег.getBoolean("первыйЛазурит");
        п.первыеРуды = тег.contains("первыеРуды") ? строки(тег, "первыеРуды") : List.of();
        п.первоеКопаниеЖдёт = тег.getBoolean("первоеКопаниеЖдёт");
        return п;
    }

    @Override
    public CompoundTag save(CompoundTag тег, Provider реестры) {
        ListTag открытые = new ListTag();
        this.открытые.forEach(s -> открытые.add(StringTag.valueOf(s)));
        тег.put("открытые", открытые);
        тег.putInt("очкиБоя", this.очкиБоя);
        тег.putInt("уровеньБоя", this.уровеньБоя);
        тег.putInt("опытБоя", this.опытБоя);
        if (this.стенкиПоказаны != null) {
            ListTag стенки = new ListTag();
            this.стенкиПоказаны.forEach(i -> стенки.add(IntTag.valueOf(i)));
            тег.put("стенкиПоказаны", стенки);
        }

        if (this.узлыПоказаны != null) {
            ListTag узлы = new ListTag();
            this.узлыПоказаны.forEach(s -> узлы.add(StringTag.valueOf(s)));
            тег.put("узлыПоказаны", узлы);
        }

        if (this.ступеньБояПоказана != null) {
            тег.putInt("ступеньБояПоказана", this.ступеньБояПоказана);
        }

        тег.putBoolean("замокБояСломан", this.замокБояСломан);
        тег.putLong("прожито", this.прожито);
        тег.putLong("часыБыли", this.часыБыли);
        тег.putInt("очкиБориВзято", this.очкиБориВзято);
        тег.putInt("очкиБориПоказано", this.очкиБориПоказано);
        if (this.ступеньБориПоказана != null) {
            тег.putInt("ступеньБориПоказана", this.ступеньБориПоказана);
        }

        тег.putInt("очкиШахты", this.очкиШахты);
        тег.putInt("уровеньШахты", this.уровеньШахты);
        тег.putInt("опытШахты", this.опытШахты);
        if (this.стенкиШахтыПоказаны != null) {
            ListTag стенки = new ListTag();
            this.стенкиШахтыПоказаны.forEach(i -> стенки.add(IntTag.valueOf(i)));
            тег.put("стенкиШахтыПоказаны", стенки);
        }

        if (this.узлыШахтыПоказаны != null) {
            ListTag узлы = new ListTag();
            this.узлыШахтыПоказаны.forEach(s -> узлы.add(StringTag.valueOf(s)));
            тег.put("узлыШахтыПоказаны", узлы);
        }

        if (this.ступеньШахтыПоказана != null) {
            тег.putInt("ступеньШахтыПоказана", this.ступеньШахтыПоказана);
        }

        тег.putBoolean("киркаШахтыПоказана", this.киркаШахтыПоказана);
        тег.putLong("вместеВШахте", this.вместеВШахте);
        ListTag руды = new ListTag();
        this.рудыУчёбы.forEach(s -> руды.add(StringTag.valueOf(s)));
        тег.put("рудыУчёбы", руды);
        тег.putBoolean("первыйУголь", this.первыйУголь);
        тег.putBoolean("первоеЖелезо", this.первоеЖелезо);
        тег.putBoolean("первыйЛазурит", this.первыйЛазурит);
        ListTag первые = new ListTag();
        this.первыеРуды.forEach(s -> первые.add(StringTag.valueOf(s)));
        тег.put("первыеРуды", первые);
        тег.putBoolean("первоеКопаниеЖдёт", this.первоеКопаниеЖдёт);
        return тег;
    }

    private static List<String> строки(CompoundTag тег, String ключ) {
        List<String> с = new ArrayList<>();
        ListTag список = тег.getList(ключ, 8);

        for (int i = 0; i < список.size(); i++) {
            с.add(список.getString(i));
        }

        return List.copyOf(с);
    }

    private static List<Integer> числа(CompoundTag тег, String ключ) {
        List<Integer> с = new ArrayList<>();
        ListTag список = тег.getList(ключ, 3);

        for (int i = 0; i < список.size(); i++) {
            с.add(список.getInt(i));
        }

        return List.copyOf(с);
    }
}
