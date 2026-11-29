package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Zones;
import net.donila.friend.move.Route;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.donila.friend.perception.Weather;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class Shelter {
    public static final double ДОМ = 24.0;
    public static final int ДАЛЬ = 100;
    static final int ЗА_ТИК = 400;
    static final int ВНИЗ = 12;
    static final int ПО_ВЫСОТЕ = 24;
    static final int ПУТЕЙ = 8;
    static final int ВЫХОД = 24;
    static final int ВЫХОД_КЛЕТОК = 1500;
    static final int РЯДОМ_С_НЕУДАЧЕЙ = 3;
    static final double ОТОШЁЛ = 8.0;
    static final int ЗАНОВО = 200;
    static final List<Block> ПЕЧКИ = List.of(Blocks.FURNACE, Blocks.SMOKER, Blocks.BLAST_FURNACE, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);
    private Shelter.Шаг шаг = Shelter.Шаг.НЕ_ИЩЕТ;
    private BlockPos откуда;
    private long начат;
    private int кольцо;
    private int вКольце;
    private final List<Shelter.Место> кандидаты = new ArrayList<>();
    private final List<BlockPos> неудачи = new ArrayList<>();
    private final Set<BlockPos> безВыхода = new HashSet<>();
    private final Map<BlockPos, Long> плохие = new HashMap<>();
    static final int ПЛОХОЕ = 1200;
    private BlockPos спрятался;
    private Thinker дорога;
    private Shelter.Место пробуем;
    private Shelter.Место вДоме;
    private Shelter.Место нашёл;
    private int путей;
    private int столбов;
    private String итог = "";
    static final int ВГЛУБЬ = 2;

    public BlockPos спрятался() {
        return this.спрятался;
    }

    void спрятался(BlockPos где) {
        this.спрятался = где;
    }

    public Shelter.Место место() {
        return this.шаг == Shelter.Шаг.НАШЁЛ ? this.нашёл : null;
    }

    public boolean нет() {
        return this.шаг == Shelter.Шаг.НЕТ;
    }

    public boolean ищет() {
        return this.шаг == Shelter.Шаг.ДОМ || this.шаг == Shelter.Шаг.КОЛЬЦА || this.шаг == Shelter.Шаг.ПУТЬ;
    }

    public String словами() {
        return switch (this.шаг) {
            case НЕ_ИЩЕТ -> "не ищет";
            case НАШЁЛ -> this.нашёл.словами();
            case НЕТ -> "укрытия нет — " + this.итог;
            default -> String.format(Locale.ROOT, "ищет: кольцо %d, путей %d", this.кольцо, this.путей);
        };
    }

    public int путей() {
        return this.путей;
    }

    public int столбов() {
        return this.столбов;
    }

    public void искать(BoryaEntity who) {
        this.бросить();
        this.откуда = who.blockPosition();
        this.начат = who.level().getGameTime();
        this.кольцо = 0;
        this.вКольце = 0;
        this.путей = 0;
        this.столбов = 0;
        this.кандидаты.clear();
        this.неудачи.clear();
        this.безВыхода.clear();
        this.нашёл = null;
        this.вДоме = null;
        long сейчас = who.level().getGameTime();
        this.плохие.values().removeIf(до -> до <= сейчас);
        this.неудачи.addAll(this.плохие.keySet());
        this.вДоме = вДоме(who);
        if (this.вДоме != null && this.уНеудачи(this.вДоме.где())) {
            this.вДоме = null;
        }

        if (this.вДоме != null) {
            this.пробовать(who, this.вДоме);
            this.шаг = Shelter.Шаг.ДОМ;
        } else if (сухоТут(who)) {
            this.нашёл(who, new Shelter.Место(who.blockPosition(), Shelter.Вид.ТУТ, 0.0, 0));
        } else {
            this.шаг = Shelter.Шаг.КОЛЬЦА;
        }
    }

    public void неудача(BoryaEntity who, BlockPos где) {
        this.плохие.put(где, who.level().getGameTime() + 1200L);
        this.искать(who);
    }

    public void бросить() {
        if (this.дорога != null) {
            this.дорога.drop();
            this.дорога = null;
        }

        this.шаг = Shelter.Шаг.НЕ_ИЩЕТ;
    }

    public void tick(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            Weather.Сводка погода = who.погода().сейчас();
            boolean дождь = погода.что() == Weather.Осадки.ДОЖДЬ || погода.что() == Weather.Осадки.ГРОЗА;
            boolean нужно = дождь && (погода.где() == Weather.Где.НА_НЁМ || погода.где() == Weather.Где.УКРЫТ);
            if (!нужно) {
                if (this.шаг != Shelter.Шаг.НЕ_ИЩЕТ) {
                    this.бросить();
                }

                this.спрятался = null;
            } else {
                if (this.спрятался == null && who.погода().вУкрытии()) {
                    this.спрятался = who.blockPosition();
                }

                if (!(who.tasks().current() instanceof Hide)) {
                    long сейчас = мир.getGameTime();
                    boolean вытолкнули = this.шаг == Shelter.Шаг.НАШЁЛ && this.нашёл.вид() == Shelter.Вид.ТУТ && погода.где() == Weather.Где.НА_НЁМ;
                    boolean устарел = this.шаг == Shelter.Шаг.НЕ_ИЩЕТ
                        || вытолкнули
                        || (this.шаг == Shelter.Шаг.НАШЁЛ || this.шаг == Shelter.Шаг.НЕТ)
                            && (сейчас - this.начат >= 200L || Math.sqrt(who.blockPosition().distSqr(this.откуда)) > 8.0);
                    if (устарел) {
                        this.искать(who);
                    }

                    switch (this.шаг) {
                        case ДОМ:
                        case ПУТЬ:
                            this.ждатьДорогу(who);
                            break;
                        case КОЛЬЦА:
                            this.кольца(who, мир);
                    }
                }
            }
        }
    }

    static Shelter.Место вДоме(BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && who.level() instanceof ServerLevel мир) {
            double даль = Math.hypot(дом.x() - who.getX(), дом.z() - who.getZ());
            if (даль > 24.0) {
                return null;
            }

            Zones.Зона зона = new Zones.Зона(вДвойные(дом.углыX()), вДвойные(дом.углыZ()), дом.низ(), дом.верх(), 0);
            List<BlockPos> места = new ArrayList<>();

            for (BlockPos м : HomeGuess.места(мир, зона, who.getBbHeight())) {
                if (сухо(мир, м)) {
                    места.add(м);
                }
            }

            if (места.isEmpty()) {
                return null;
            }

            BlockPos печка = печка(мир, дом);
            BlockPos куда;
            if (печка != null) {
                куда = места.stream().min(Comparator.comparingDouble(м -> м.distSqr(печка))).orElseThrow();
            } else {
                double x = места.stream().mapToDouble(Vec3i::getX).average().orElse(0.0);
                double y = места.stream().mapToDouble(Vec3i::getY).average().orElse(0.0);
                double z = места.stream().mapToDouble(Vec3i::getZ).average().orElse(0.0);
                куда = места.stream().min(Comparator.comparingDouble(м -> м.distToCenterSqr(x, y, z))).orElseThrow();
            }

            return new Shelter.Место(куда, печка != null ? Shelter.Вид.ДОМ_У_ПЕЧКИ : Shelter.Вид.ДОМ, Math.sqrt(who.blockPosition().distSqr(куда)), 0);
        } else {
            return null;
        }
    }

    private static double[] вДвойные(float[] из) {
        double[] в = new double[из.length];

        for (int i = 0; i < из.length; i++) {
            в[i] = из[i];
        }

        return в;
    }

    public static boolean дома(BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && !(who.getY() < дом.низ() - 1) && !(who.getY() > дом.верх() + 1)) {
            Zones.Зона зона = new Zones.Зона(вДвойные(дом.углыX()), вДвойные(дом.углыZ()), дом.низ(), дом.верх(), 0);
            return HomeGuess.внутри(зона, who.getX(), who.getZ());
        } else {
            return false;
        }
    }

    public static BlockPos печкаДома(BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        return дом != null && who.level() instanceof ServerLevel мир ? печка(мир, дом) : null;
    }

    private static BlockPos печка(ServerLevel мир, HomeMemory.Дом дом) {
        double минX = Double.MAX_VALUE;
        double максX = -Double.MAX_VALUE;
        double минZ = Double.MAX_VALUE;
        double максZ = -Double.MAX_VALUE;

        for (int i = 0; i < дом.углыX().length; i++) {
            минX = Math.min(минX, дом.углыX()[i]);
            максX = Math.max(максX, дом.углыX()[i]);
            минZ = Math.min(минZ, дом.углыZ()[i]);
            максZ = Math.max(максZ, дом.углыZ()[i]);
        }

        BlockPos лучшая = null;
        double лучше = Double.MAX_VALUE;
        MutableBlockPos где = new MutableBlockPos();

        for (int x = (int)Math.floor(минX); x <= (int)Math.ceil(максX); x++) {
            for (int z = (int)Math.floor(минZ); z <= (int)Math.ceil(максZ); z++) {
                for (int y = дом.низ(); y <= дом.верх(); y++) {
                    BlockState блок = мир.getBlockState(где.set(x, y, z));
                    if (ПЕЧКИ.contains(блок.getBlock())) {
                        double д = Math.hypot(x + 0.5 - дом.x(), z + 0.5 - дом.z());
                        if (д < лучше) {
                            лучше = д;
                            лучшая = где.immutable();
                        }
                    }
                }
            }
        }

        return лучшая;
    }

    private void кольца(BoryaEntity who, ServerLevel мир) {
        int осталось = 400;

        while (осталось > 0) {
            if (this.кольцо > 100) {
                if (!this.кандидаты.isEmpty()) {
                    this.следующий(who);
                } else {
                    this.кончить(who, String.format(Locale.ROOT, "искал до %d бл, столбов %d, путей %d", 100, this.столбов, this.путей));
                }

                return;
            }

            int r = this.кольцо;

            int длина;
            for (длина = r == 0 ? 1 : 8 * r; this.вКольце < длина && осталось > 0; осталось--) {
                int[] dxz = наКольце(r, this.вКольце);
                if (dxz[0] * dxz[0] + dxz[1] * dxz[1] <= 10000) {
                    this.столбов++;
                    BlockPos сухая = вСтолбе(мир, this.откуда, this.откуда.getX() + dxz[0], this.откуда.getZ() + dxz[1], who.getBbHeight());
                    if (сухая != null && !this.уНеудачи(сухая)) {
                        BlockPos глубже = вглубь(мир, сухая, who.getBbHeight());
                        Shelter.Вид вид = !подКрышей(мир, глубже) ? Shelter.Вид.СУХО : (подЛиствой(мир, глубже) ? Shelter.Вид.ЛИСТВА : Shelter.Вид.КРЫША);
                        this.кандидаты.add(new Shelter.Место(глубже, вид, Math.sqrt(this.откуда.distSqr(сухая)), 0));
                    }
                }

                this.вКольце++;
            }

            if (this.вКольце < длина) {
                return;
            }

            this.кольцо++;
            this.вКольце = 0;
            if (this.кандидаты.stream().anyMatch(м -> м.даль() <= this.кольцо)) {
                this.следующий(who);
                return;
            }
        }
    }

    private static int[] наКольце(int r, int i) {
        if (r == 0) {
            return new int[]{0, 0};
        }

        int сторона = 2 * r;
        int грань = i / сторона;
        int шаг = i % сторона;

        return switch (грань) {
            case 0 -> new int[]{-r + шаг, -r};
            case 1 -> new int[]{r, -r + шаг};
            case 2 -> new int[]{r - шаг, r};
            default -> new int[]{-r, r - шаг};
        };
    }

    static BlockPos вСтолбе(ServerLevel мир, BlockPos откуда, int x, int z, double рост) {
        if (!мир.hasChunk(x >> 4, z >> 4)) {
            return null;
        }

        int верх = мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int низ = Math.max(верх - 12, откуда.getY() - 24);
        MutableBlockPos где = new MutableBlockPos();

        for (int y = Math.min(верх, откуда.getY() + 24); y >= низ; y--) {
            где.set(x, y, z);
            if (мир.getFluidState(где).isEmpty() && Terrain.standable(мир, где, рост) && сухо(мир, где)) {
                return где.immutable();
            }
        }

        return null;
    }

    static BlockPos вглубь(ServerLevel мир, BlockPos клетка, double рост) {
        BlockPos лучшая = клетка;
        int больше = сухихВокруг(мир, клетка, рост);
        double ближе = 0.0;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos та = клетка.offset(dx, dy, dz);
                    if (!та.equals(клетка) && мир.getFluidState(та).isEmpty() && Terrain.standable(мир, та, рост) && сухо(мир, та)) {
                        int сухих = сухихВокруг(мир, та, рост);
                        double даль = Math.sqrt(та.distSqr(клетка));
                        if (сухих > больше || сухих == больше && даль < ближе) {
                            лучшая = та;
                            больше = сухих;
                            ближе = даль;
                        }
                    }
                }
            }
        }

        return лучшая;
    }

    private static int сухихВокруг(ServerLevel мир, BlockPos клетка, double рост) {
        int сухих = 0;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos сосед = клетка.offset(dx, 0, dz);
                if ((dx != 0 || dz != 0) && Terrain.standable(мир, сосед, рост) && сухо(мир, сосед)) {
                    сухих++;
                }
            }
        }

        return сухих;
    }

    static boolean сухо(ServerLevel мир, BlockPos ноги) {
        return Weather.падает(мир, ноги) == Precipitation.NONE
            && Weather.падает(мир, ноги.above()) == Precipitation.NONE
            && (подКрышей(мир, ноги) || мир.isRaining());
    }

    static boolean подКрышей(ServerLevel мир, BlockPos ноги) {
        return мир.getHeightmapPos(Types.MOTION_BLOCKING, ноги).getY() > ноги.getY() + 1;
    }

    private static boolean сухоТут(BoryaEntity who) {
        return who.level() instanceof ServerLevel мир && сухо(мир, who.blockPosition());
    }

    private static boolean подЛиствой(ServerLevel мир, BlockPos ноги) {
        MutableBlockPos где = new MutableBlockPos();
        int верх = мир.getHeightmapPos(Types.MOTION_BLOCKING, ноги).getY();

        for (int y = ноги.getY() + 2; y < верх; y++) {
            BlockState блок = мир.getBlockState(где.set(ноги.getX(), y, ноги.getZ()));
            if (блок.getBlock() instanceof LeavesBlock) {
                return true;
            }

            if (блок.blocksMotion() || !блок.getFluidState().isEmpty()) {
                return false;
            }
        }

        return false;
    }

    private boolean уНеудачи(BlockPos где) {
        for (BlockPos н : this.неудачи) {
            if (н.distManhattan(где) <= 3) {
                return true;
            }
        }

        return false;
    }

    private void следующий(BoryaEntity who) {
        while (true) {
            this.кандидаты.removeIf(мx -> this.уНеудачи(мx.где()));
            this.кандидаты.sort(Comparator.comparingDouble(Shelter.Место::даль));
            boolean кольцаЕщё = this.кольцо <= 100;
            if (this.кандидаты.isEmpty() || кольцаЕщё && this.кандидаты.get(0).даль() > this.кольцо) {
                if (кольцаЕщё) {
                    this.шаг = Shelter.Шаг.КОЛЬЦА;
                } else {
                    this.кончить(who, String.format(Locale.ROOT, "искал до %d бл, столбов %d, путей %d", 100, this.столбов, this.путей));
                }

                return;
            }

            Shelter.Место м = this.кандидаты.get(0);
            boolean знаю = this.безВыхода.contains(м.где());
            if (!(who.level() instanceof ServerLevel мир && !this.выход(мир, м.где(), who.getBbHeight()))) {
                if (this.путей >= 8) {
                    this.кончить(who, String.format(Locale.ROOT, "до %d ближних не дойти, столбов %d", this.путей, this.столбов));
                    return;
                }

                this.пробовать(who, this.кандидаты.remove(0));
                this.шаг = Shelter.Шаг.ПУТЬ;
                return;
            }

            this.кандидаты.remove(0);
            if (!знаю) {
                McFriend.LOGGER.info("Боря: укрытие {} в {} — выхода на улицу нет", м.вид().слово, м.где().toShortString());
            }
        }
    }

    private boolean выход(ServerLevel мир, BlockPos откуда, double рост) {
        if (this.безВыхода.contains(откуда)) {
            return false;
        }

        if (!подКрышей(мир, откуда)) {
            return true;
        }

        Map<BlockPos, Integer> шагов = new HashMap<>();
        ArrayDeque<BlockPos> очередь = new ArrayDeque<>();
        шагов.put(откуда, 0);
        очередь.add(откуда);
        boolean упёрся = false;
        List<BlockPos> куда = new ArrayList<>(6);

        while (!очередь.isEmpty()) {
            BlockPos тут = очередь.poll();
            int ш = шагов.get(тут);
            if (ш >= 24) {
                упёрся = true;
            } else {
                куда.clear();

                for (Direction к : Plane.HORIZONTAL) {
                    for (int dy = 1; dy >= -3; dy--) {
                        куда.add(тут.offset(к.getStepX(), dy, к.getStepZ()));
                    }
                }

                куда.add(тут.above());
                куда.add(тут.below());

                for (BlockPos та : куда) {
                    if (!шагов.containsKey(та)) {
                        if (!мир.hasChunk(та.getX() >> 4, та.getZ() >> 4)) {
                            упёрся = true;
                        } else if (шагнуть(мир, тут, та, рост)) {
                            if (!подКрышей(мир, та)) {
                                return true;
                            }

                            if (шагов.size() >= 1500) {
                                this.безВыхода.add(откуда);
                                return false;
                            }

                            шагов.put(та, ш + 1);
                            очередь.add(та);
                        }
                    }
                }
            }
        }

        if (упёрся) {
            this.безВыхода.add(откуда);
        } else {
            this.безВыхода.addAll(шагов.keySet());
        }

        return false;
    }

    private static boolean шагнуть(ServerLevel мир, BlockPos тут, BlockPos та, double рост) {
        if (!Terrain.standable(мир, та, рост)) {
            return false;
        }

        int клеток = Math.max(1, (int)Math.ceil(рост));
        int dy = та.getY() - тут.getY();
        if (та.getX() == тут.getX() && та.getZ() == тут.getZ()) {
            return лазалка(мир, та) || dy > 0 && лазалка(мир, тут);
        }

        if (dy > 0) {
            for (int k = 1; k <= клеток; k++) {
                if (!Terrain.passable(мир, тут.above(k))) {
                    return false;
                }
            }

            return true;
        } else {
            for (int y = та.getY() + клеток; y <= тут.getY() + клеток - 1; y++) {
                if (!Terrain.passable(мир, new BlockPos(та.getX(), y, та.getZ()))) {
                    return false;
                }
            }

            return true;
        }
    }

    private static boolean лазалка(ServerLevel мир, BlockPos где) {
        return мир.getBlockState(где).is(BlockTags.CLIMBABLE);
    }

    private void пробовать(BoryaEntity who, Shelter.Место место) {
        this.пробуем = место;
        this.путей++;
        this.дорога = Thinker.start(who.level(), who.blockPosition(), место.где(), who.body(), 0.0, false);
    }

    private void ждатьДорогу(BoryaEntity who) {
        if (this.дорога != null && this.дорога.ready()) {
            Route ответ = this.дорога.answer();
            this.дорога = null;
            if (ответ.reached()) {
                this.нашёл(who, new Shelter.Место(this.пробуем.где(), this.пробуем.вид(), this.пробуем.даль(), ответ.size()));
            } else {
                McFriend.LOGGER.info("Боря: укрытие {} в {} — не дойти: {}", this.пробуем.вид().слово, this.пробуем.где().toShortString(), ответ.why());
                this.неудачи.add(this.пробуем.где());
                if (this.шаг == Shelter.Шаг.ДОМ) {
                    if (сухоТут(who)) {
                        this.нашёл(who, new Shelter.Место(who.blockPosition(), Shelter.Вид.ТУТ, 0.0, 0));
                    } else {
                        this.шаг = Shelter.Шаг.КОЛЬЦА;
                    }
                } else {
                    this.следующий(who);
                }
            }
        }
    }

    private void нашёл(BoryaEntity who, Shelter.Место место) {
        this.нашёл = место;
        this.шаг = Shelter.Шаг.НАШЁЛ;
        this.итог = "";
        McFriend.LOGGER.info("Боря: укрытие — {} ({}; столбов {}, путей {})", место.словами(), место.где().toShortString(), this.столбов, this.путей);
    }

    private void кончить(BoryaEntity who, String почему) {
        this.шаг = Shelter.Шаг.НЕТ;
        this.итог = почему;
        McFriend.LOGGER.info("Боря: укрытия нет — {}", почему);
    }

    public enum Вид {
        ТУТ("уже в укрытии"),
        ДОМ("дом"),
        ДОМ_У_ПЕЧКИ("дом, у печки"),
        КРЫША("под крышей"),
        ЛИСТВА("под листвой"),
        СУХО("на сухом, где дождя нет");

        public final String слово;

        Вид(String слово) {
            this.слово = слово;
        }
    }

    public record Место(BlockPos где, Shelter.Вид вид, double даль, int ходов) {
        public String словами() {
            return this.вид == Shelter.Вид.ТУТ ? this.вид.слово : String.format(Locale.ROOT, "%s, %.0f бл, ходов %d", this.вид.слово, this.даль, this.ходов);
        }
    }

    private enum Шаг {
        НЕ_ИЩЕТ,
        ДОМ,
        КОЛЬЦА,
        ПУТЬ,
        НАШЁЛ,
        НЕТ;
    }
}
