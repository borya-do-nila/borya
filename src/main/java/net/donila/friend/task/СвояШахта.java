package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.wheel.Wheel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class СвояШахта {
    public static final int ДНО = -58;
    public static final int НОРМА_ОТ = 8;
    public static final int НОРМА_ДО = 32;
    public static final long ПОХОД_НЕ_ДОЛЬШЕ = 24000L;
    public static final int ПОЯСОВ = 3;
    public static final int ВИДОВ = ПодЗемлёй.Руда.values().length;
    public static final int[] ЭТАЖИ = new int[]{16, -16, -58};
    public static final int КОРИДОР = 64;
    public static final int ВЕТКА = 16;
    public static final int МЕЖДУ = 3;
    public static final int ЭТАЖ_ШАГ = 5;
    private static final int[][] СТОРОНЫ = new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    private final СвояШахта.Этаж[] этажи = new СвояШахта.Этаж[]{new СвояШахта.Этаж(), new СвояШахта.Этаж(), new СвояШахта.Этаж()};
    private final Map<Long, Integer> ходы = new HashMap<>();
    private BlockPos вход;
    private final List<BlockPos> ступени = new ArrayList<>();
    private final Set<Long> полы = new HashSet<>();
    private final Set<Long> свои = new HashSet<>();
    private final Set<Long> места = new HashSet<>();
    private final List<BlockPos> крошки = new ArrayList<>();
    private static final int КРОШЕК = 600;
    private final List<BlockPos> опасные = new ArrayList<>();
    private static final int ОПАСНЫХ = 24;
    static final int ОПАСНО_ВПЛОТНУЮ = 6;
    static final int ОПАСНО_ОБХОД = 14;
    static final int ОПАСНО_ЦЕНА = 150;
    private final List<BlockPos> стены = new ArrayList<>();
    private СвояШахта.Согнали согнали;
    private boolean наверхСам;
    private final Set<BlockPos> неКопать = new HashSet<>();
    private BlockPos окно;
    private long спокойноС = -1L;
    private long коробкаС = -1L;
    private long коробкаВидел = -1L;
    private СвояШахта.Поход поход;
    private boolean вернутьКнопку;
    public static final double ДАЛЕКО = 200.0;
    private static final long ЖДАТЬ_ДОЖДЬ = 24000L;
    private UUID послеДождяЧей;
    private long послеДождяС = -1L;

    public static int пояс(int y) {
        return y >= 0 ? 0 : (y >= -32 ? 1 : 2);
    }

    public static boolean высотаЭтажа(int пояс, int y) {
        return пояс(y) == пояс && Math.floorMod(ЭТАЖИ[пояс] - y, 5) == 0 && (пояс == 2 ? y >= ЭТАЖИ[пояс] : y <= ЭТАЖИ[пояс]);
    }

    public СвояШахта.Этаж этаж(int пояс) {
        return this.этажи[пояс];
    }

    public int этажГде(BoryaEntity who) {
        BlockPos я = who.blockPosition();

        for (BlockPos к : new BlockPos[]{я, я.north(), я.south(), я.east(), я.west()}) {
            Integer этаж = this.ходы.get(к.asLong());
            if (этаж != null) {
                return этаж;
            }
        }

        return -1;
    }

    public int этажКлетки(BlockPos ноги) {
        Integer этаж = this.ходы.get(ноги.asLong());
        return этаж == null ? -1 : этаж;
    }

    public void начатьЭтаж(int пояс, BlockPos площадка, int вдоль) {
        this.этажи[пояс].начать(площадка, вдоль);
    }

    public void прошёл(int пояс, СвояШахта.Забой з) {
        this.этажи[пояс].прошёл(з);
        this.учестьХод(пояс, з.к());
    }

    private void учестьХод(int пояс, BlockPos ноги) {
        this.места.add(ноги.asLong());
        this.ходы.put(ноги.asLong(), пояс);
        this.полы.add(ноги.below().asLong());
        this.свои.add(ноги.asLong());
        this.свои.add(ноги.above().asLong());
    }

    public void крошка(BlockPos где) {
        if (!this.былТут(где, 1.0)) {
            this.крошки.add(где.immutable());
            if (this.крошки.size() > 600) {
                this.крошки.remove(0);
            }
        }
    }

    public boolean былТут(BlockPos где, double ближе) {
        for (BlockPos крошка : this.крошки) {
            if (крошка.distSqr(где) < ближе * ближе) {
                return true;
            }
        }

        return false;
    }

    public void опасно(BlockPos где) {
        if (!this.опасноБлиже(где, 3.0)) {
            this.опасные.add(где.immutable());
            if (this.опасные.size() > 24) {
                this.опасные.remove(0);
            }
        }
    }

    public List<BlockPos> опасные() {
        return this.опасные;
    }

    public boolean опасноБлиже(BlockPos где, double ближе) {
        for (BlockPos о : this.опасные) {
            if (о.distSqr(где) < ближе * ближе) {
                return true;
            }
        }

        return false;
    }

    int ценаОпасности(int x, int y, int z, BlockPos старт) {
        int цена = 0;

        for (BlockPos о : this.опасные) {
            double dx = x - о.getX();
            double dy = y - о.getY();
            double dz = z - о.getZ();
            double даль = dx * dx + dy * dy + dz * dz;
            if (даль < 36.0 && даль <= о.distSqr(старт)) {
                return -1;
            }

            if (даль < 196.0) {
                цена += 150;
            }
        }

        return цена;
    }

    public void стена(BlockPos где) {
        this.стены.add(где.immutable());
        if (this.стены.size() > 64) {
            this.стены.remove(0);
        }
    }

    public List<BlockPos> стены() {
        return this.стены;
    }

    public void согнал(BlockPos злой, List<BlockPos> стена, long когда) {
        this.согнали = new СвояШахта.Согнали(злой.immutable(), стена == null ? List.of() : List.copyOf(стена), когда);
    }

    public СвояШахта.Согнали взятьСогнали() {
        СвояШахта.Согнали с = this.согнали;
        this.согнали = null;
        return с;
    }

    public void наверхСам(boolean сам) {
        this.наверхСам = сам;
    }

    public boolean наверхСам() {
        return this.наверхСам;
    }

    public Set<BlockPos> неКопать() {
        return this.неКопать;
    }

    public void запретить(Set<BlockPos> стенки) {
        this.неКопать.clear();
        this.неКопать.addAll(стенки);
    }

    public BlockPos окно() {
        return this.окно;
    }

    public void окно(BlockPos окно) {
        this.окно = окно == null ? null : окно.immutable();
    }

    public long спокойноС() {
        return this.спокойноС;
    }

    public void спокойноС(long с) {
        this.спокойноС = с;
    }

    public long коробкаС() {
        return this.коробкаС;
    }

    public void коробкаС(long с) {
        this.коробкаС = с;
    }

    public long коробкаВидел() {
        return this.коробкаВидел;
    }

    public void коробкаВидел(long с) {
        this.коробкаВидел = с;
    }

    public int обрезать(int до) {
        if (до >= 0 && до < this.ступени.size() - 1) {
            int было = this.ступени.size();
            Set<Long> брошены = new HashSet<>();

            for (int i = до + 1; i < было; i++) {
                брошены.add(this.ступени.get(i).asLong());
            }

            this.ступени.subList(до + 1, было).clear();

            for (СвояШахта.Этаж э : this.этажи) {
                if (э.начат() && брошены.contains(э.площадка().asLong())) {
                    э.load(new CompoundTag());
                }
            }

            this.полы.clear();
            this.свои.clear();
            this.места.clear();
            this.ходы.clear();

            for (BlockPos с : this.ступени) {
                this.учесть(с);
            }

            for (int i = 0; i < this.этажи.length; i++) {
                for (BlockPos клетка : this.этажи[i].клетки()) {
                    this.учестьХод(i, клетка);
                }
            }

            return было - this.ступени.size();
        } else {
            return 0;
        }
    }

    public boolean есть() {
        return this.вход != null && !this.ступени.isEmpty();
    }

    public BlockPos вход() {
        return this.вход;
    }

    public List<BlockPos> ступени() {
        return this.ступени;
    }

    public BlockPos низ() {
        return this.ступени.isEmpty() ? null : this.ступени.get(this.ступени.size() - 1);
    }

    public СвояШахта.Поход поход() {
        return this.поход;
    }

    public boolean вПоходе() {
        return this.поход != null && this.поход.идёт();
    }

    public boolean пол(BlockPos где) {
        return this.полы.contains(где.asLong());
    }

    public boolean своя(BlockPos где) {
        return this.свои.contains(где.asLong());
    }

    public boolean место(BlockPos ноги) {
        return this.места.contains(ноги.asLong());
    }

    public void основать(BlockPos вход) {
        this.вход = вход.immutable();
        this.ступени.clear();
        this.полы.clear();
        this.свои.clear();
        this.места.clear();
        this.забытьЭтажи();
        this.добавить(вход);
    }

    private void забытьЭтажи() {
        this.ходы.clear();
        this.крошки.clear();
        this.опасные.clear();
        this.стены.clear();

        for (СвояШахта.Этаж э : this.этажи) {
            э.load(new CompoundTag());
        }
    }

    public void добавить(BlockPos ноги) {
        BlockPos ступень = ноги.immutable();
        this.ступени.add(ступень);
        this.учесть(ступень);
    }

    private void учесть(BlockPos ступень) {
        this.места.add(ступень.asLong());
        this.полы.add(ступень.below().asLong());
        this.свои.add(ступень.asLong());
        this.свои.add(ступень.above().asLong());
        this.свои.add(ступень.above(2).asLong());
    }

    public void засыпатьИЗабыть(ServerLevel мир) {
        List<BlockPos> клетки = new ArrayList<>(this.ступени);

        for (СвояШахта.Этаж э : this.этажи) {
            клетки.addAll(э.клетки());
        }

        for (BlockPos ступень : клетки) {
            мир.getChunk(ступень.getX() >> 4, ступень.getZ() >> 4);
            int земля = мир.getChunkSource()
                .getGenerator()
                .getBaseHeight(ступень.getX(), ступень.getZ(), Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());

            for (int i = 0; i < 3; i++) {
                BlockPos к = ступень.above(i);
                if (к.getY() < земля && мир.getBlockState(к).getCollisionShape(мир, к).isEmpty() && мир.getFluidState(к).isEmpty()) {
                    мир.setBlock(
                        к,
                        (к.getY() == земля - 1 ? Blocks.GRASS_BLOCK : (к.getY() >= земля - 4 ? Blocks.DIRT : (к.getY() >= 0 ? Blocks.STONE : Blocks.DEEPSLATE)))
                            .defaultBlockState(),
                        3
                    );
                }
            }
        }

        this.вход = null;
        this.ступени.clear();
        this.полы.clear();
        this.свои.clear();
        this.места.clear();
        this.забытьЭтажи();
        this.поход = null;
        this.вернутьКнопку = false;
    }

    public int гдеЯ(BoryaEntity who) {
        BlockPos я = who.blockPosition();
        int лучшая = -1;
        double ближе = 2.5600000000000005;

        for (int i = 0; i < this.ступени.size(); i++) {
            BlockPos с = this.ступени.get(i);
            if (Math.abs(с.getY() - я.getY()) <= 1) {
                double даль = who.distanceToSqr(с.getX() + 0.5, с.getY(), с.getZ() + 0.5);
                if (даль < ближе) {
                    ближе = даль;
                    лучшая = i;
                }
            }
        }

        return лучшая;
    }

    public int ближняя(BoryaEntity who) {
        int лучшая = -1;
        double ближе = Double.MAX_VALUE;

        for (int i = 0; i < this.ступени.size(); i++) {
            BlockPos с = this.ступени.get(i);
            double даль = who.distanceToSqr(с.getX() + 0.5, с.getY(), с.getZ() + 0.5);
            if (даль < ближе) {
                ближе = даль;
                лучшая = i;
            }
        }

        return лучшая;
    }

    public static int норма(int уровень, int последний) {
        if (последний <= 1) {
            return 32;
        }

        int у = Math.max(1, Math.min(последний, уровень));
        return 8 + Math.round((float)(24 * (у - 1)) / (последний - 1));
    }

    public void послеДождя(UUID чей, long сейчас) {
        this.послеДождяЧей = чей;
        this.послеДождяС = сейчас;
    }

    public boolean ждётДождя() {
        return this.послеДождяЧей != null;
    }

    public boolean гость() {
        return this.поход != null && this.поход.гость;
    }

    public void забыть() {
        this.вход = null;
        this.ступени.clear();
        this.полы.clear();
        this.свои.clear();
        this.места.clear();
        this.крошки.clear();
        this.забытьЭтажи();
        this.поход = null;
        this.вернутьКнопку = false;
    }

    public СвояШахта.Поход начать(UUID чей, long сейчас, int норма, boolean заМной) {
        this.послеДождяЧей = null;
        СвояШахта.Поход п = new СвояШахта.Поход();
        п.чей = чей;
        п.начат = сейчас;
        п.норма = Math.max(1, норма);
        п.заМной = заМной;
        п.шаг = this.есть() ? СвояШахта.Шаг.ВНИЗ : СвояШахта.Шаг.МЕСТО;

        for (int i = 0; i < 3; i++) {
            п.доля[i] = п.норма / 3 + (i < п.норма % 3 ? 1 : 0);
        }

        this.поход = п;
        this.вернутьКнопку = false;
        this.неКопать.clear();
        return п;
    }

    public void кончить(boolean кнопку) {
        this.поход = null;
        this.наверхСам = false;
        this.неКопать.clear();
        this.вернутьКнопку = кнопку;
    }

    public void tick(BoryaEntity who) {
        if (who.tickCount % 20 == 0 && who.level() instanceof ServerLevel мир) {
            this.послеДождяПроверить(who, мир);
            if (this.вернутьКнопку) {
                Player ты = мир.getNearestPlayer(who, 16.0);
                if (РудаВСундук.нести(who).isEmpty() || ты != null && ты.isAlive() && !ты.isSpectator()) {
                    this.вернутьКнопку = false;
                    if (!who.шахта().нельзяЗаТобой()) {
                        who.flip("ходить за мной", true);
                    }
                }
            }
        }
    }

    private void послеДождяПроверить(BoryaEntity who, ServerLevel мир) {
        if (this.послеДождяЧей != null) {
            long сейчас = мир.getGameTime();
            if (this.поход != null || сейчас - this.послеДождяС > 24000L) {
                this.послеДождяЧей = null;
            } else if (!Wood.дождь(мир, who) && Wheel.вШахтуНельзя(who).isEmpty()) {
                UUID чей = this.послеДождяЧей;
                McFriend.LOGGER.info("Боря: своя шахта — дождь кончился: иду в шахту, как обещал");
                Wheel.вШахтуПойти(who, чей, сейчас);
                if (мир.getPlayerByUUID(чей) instanceof ServerPlayer игрок && игрок.isAlive() && игрок.distanceTo(who) <= 24.0) {
                    who.ответить(Lines.САМ_В_ШАХТУ_ИДУ, игрок);
                }
            }
        }
    }

    public void save(CompoundTag tag) {
        CompoundTag т = new CompoundTag();
        if (this.вход != null) {
            т.putLong("entry", this.вход.asLong());
            long[] ступени = new long[this.ступени.size()];

            for (int i = 0; i < ступени.length; i++) {
                ступени[i] = this.ступени.get(i).asLong();
            }

            т.putLongArray("steps", ступени);

            for (int i = 0; i < this.этажи.length; i++) {
                т.put("floor" + i, this.этажи[i].save());
            }

            long[] крошки = new long[this.крошки.size()];

            for (int i = 0; i < крошки.length; i++) {
                крошки[i] = this.крошки.get(i).asLong();
            }

            т.putLongArray("crumbs", крошки);
            long[] опасные = new long[this.опасные.size()];

            for (int i = 0; i < опасные.length; i++) {
                опасные[i] = this.опасные.get(i).asLong();
            }

            т.putLongArray("danger", опасные);
            long[] стены = new long[this.стены.size()];

            for (int i = 0; i < стены.length; i++) {
                стены[i] = this.стены.get(i).asLong();
            }

            т.putLongArray("walls", стены);
        }

        т.putBoolean("button", this.вернутьКнопку);
        if (this.послеДождяЧей != null) {
            т.putUUID("rainOwner", this.послеДождяЧей);
            т.putLong("rainSince", this.послеДождяС);
        }

        if (this.поход != null) {
            CompoundTag п = new CompoundTag();
            п.putUUID("owner", this.поход.чей);
            п.putLong("start", this.поход.начат);
            п.putInt("quota", this.поход.норма);
            п.putIntArray("share", this.поход.доля);
            п.putIntArray("got", this.поход.добыто);
            п.putIntArray("kinds", this.поход.виды);
            п.putString("step", this.поход.шаг.name());
            п.putBoolean("follow", this.поход.заМной);
            п.putString("quit", this.поход.бросил);
            п.putLong("notBefore", this.поход.неРаньше);
            п.putBoolean("guest", this.поход.гость);
            п.putInt("scared", this.поход.согнали);
            п.putBoolean("upself", this.наверхСам);
            т.put("trip", п);
        }

        tag.put("СвояШахта", т);
    }

    public void load(CompoundTag tag, long сейчас) {
        this.вход = null;
        this.ступени.clear();
        this.полы.clear();
        this.свои.clear();
        this.места.clear();
        this.забытьЭтажи();
        this.поход = null;
        this.вернутьКнопку = false;
        this.послеДождяЧей = null;
        this.послеДождяС = -1L;
        this.крошки.clear();
        this.согнали = null;
        this.наверхСам = false;
        this.окно = null;
        this.неКопать.clear();
        if (tag.contains("СвояШахта")) {
            CompoundTag т = tag.getCompound("СвояШахта");
            if (т.hasUUID("rainOwner")) {
                this.послеДождяЧей = т.getUUID("rainOwner");
                this.послеДождяС = Math.min(т.getLong("rainSince"), сейчас);
            }

            if (т.contains("entry")) {
                this.вход = BlockPos.of(т.getLong("entry"));

                for (long ступень : т.getLongArray("steps")) {
                    BlockPos с = BlockPos.of(ступень);
                    this.ступени.add(с);
                    this.учесть(с);
                }

                if (this.ступени.isEmpty()) {
                    this.добавить(this.вход);
                }

                for (int i = 0; i < this.этажи.length; i++) {
                    this.этажи[i].load(т.getCompound("floor" + i));

                    for (BlockPos клетка : this.этажи[i].клетки()) {
                        this.учестьХод(i, клетка);
                    }
                }

                for (long крошка : т.getLongArray("crumbs")) {
                    this.крошки.add(BlockPos.of(крошка));
                }

                for (long о : т.getLongArray("danger")) {
                    this.опасные.add(BlockPos.of(о));
                }

                for (long с : т.getLongArray("walls")) {
                    this.стены.add(BlockPos.of(с));
                }
            }

            this.вернутьКнопку = т.getBoolean("button");
            if (т.contains("trip")) {
                CompoundTag п = т.getCompound("trip");
                СвояШахта.Поход поход = new СвояШахта.Поход();
                поход.чей = п.hasUUID("owner") ? п.getUUID("owner") : null;
                поход.начат = Math.min(п.getLong("start"), сейчас);
                поход.норма = Math.max(1, п.getInt("quota"));
                int[] доля = п.getIntArray("share");
                int[] добыто = п.getIntArray("got");

                for (int i = 0; i < 3; i++) {
                    поход.доля[i] = i < доля.length ? доля[i] : 0;
                    поход.добыто[i] = i < добыто.length ? добыто[i] : 0;
                }

                int[] виды = п.getIntArray("kinds");

                for (int i = 0; i < поход.виды.length && i < виды.length; i++) {
                    поход.виды[i] = виды[i];
                }

                try {
                    поход.шаг = СвояШахта.Шаг.valueOf(п.getString("step"));
                } catch (IllegalArgumentException неизвестный) {
                    поход.шаг = СвояШахта.Шаг.НАВЕРХ;
                }

                поход.заМной = п.getBoolean("follow");
                поход.бросил = п.getString("quit");
                поход.неРаньше = п.contains("notBefore") ? Math.min(п.getLong("notBefore"), сейчас + 1200L) : -1L;
                поход.гость = п.getBoolean("guest");
                поход.согнали = п.getInt("scared");
                this.наверхСам = п.getBoolean("upself");
                if (!this.есть() && поход.шаг == СвояШахта.Шаг.ВНИЗ) {
                    поход.шаг = СвояШахта.Шаг.МЕСТО;
                }

                this.поход = поход;
            }
        }
    }

    public record Забой(BlockPos от, BlockPos к, int коридор, int ветка) {
    }

    public static final class Поход {
        public UUID чей;
        public long начат;
        public int норма;
        public final int[] доля = new int[3];
        public final int[] добыто = new int[3];
        public СвояШахта.Шаг шаг = СвояШахта.Шаг.ВНИЗ;
        public boolean заМной;
        public String бросил = "";
        public long неРаньше = -1L;
        public boolean гость;
        public int согнали;
        public final int[] виды = new int[3 * СвояШахта.ВИДОВ];

        public int всего() {
            int всего = 0;

            for (int сколько : this.добыто) {
                всего += сколько;
            }

            return всего;
        }

        public boolean надо(int пояс) {
            return this.добыто[пояс] < this.доля[пояс];
        }

        public boolean вСчёт(int пояс, ПодЗемлёй.Руда какая) {
            if (!this.надо(пояс)) {
                return false;
            }

            if (пояс == 2) {
                return true;
            }

            int вид = какая.ordinal();
            int всего = 0;

            for (int i = 0; i < 3; i++) {
                всего += this.виды[i * СвояШахта.ВИДОВ + вид];
            }

            return this.виды[пояс * СвояШахта.ВИДОВ + вид] < (this.доля[пояс] + 1) / 2 && всего < (this.норма + 2) / 3;
        }

        public void перенестиВниз(int пояс) {
            for (int выше = 0; выше < пояс; выше++) {
                int остаток = this.доля[выше] - this.добыто[выше];
                if (остаток > 0) {
                    this.доля[выше] = this.доля[выше] - остаток;
                    this.доля[пояс] = this.доля[пояс] + остаток;
                }
            }
        }

        public void выкопал(int пояс, ПодЗемлёй.Руда какая) {
            this.добыто[пояс]++;
            this.виды[пояс * СвояШахта.ВИДОВ + какая.ordinal()]++;
        }

        public boolean набрал() {
            if (this.всего() >= this.норма) {
                return true;
            }

            for (int i = 0; i < 3; i++) {
                if (this.надо(i)) {
                    return false;
                }
            }

            return true;
        }

        public boolean идёт() {
            return this.шаг != СвояШахта.Шаг.ПРИ_ВСТРЕЧЕ;
        }
    }

    public record Согнали(BlockPos злой, List<BlockPos> стена, long когда) {
    }

    public enum Шаг {
        МЕСТО,
        ВНИЗ,
        НАВЕРХ,
        ОТДАТЬ,
        ПРИ_ВСТРЕЧЕ;
    }

    public static final class Этаж {
        private BlockPos площадка;
        private int вдоль;
        private final int[] длина = new int[2];
        private final boolean[] закрыт = new boolean[2];
        private final int[] веткиДо = new int[2];
        private final int[] ветка = new int[4];
        private final boolean[] веткаЗакрыта = new boolean[4];

        public boolean начат() {
            return this.площадка != null;
        }

        public BlockPos площадка() {
            return this.площадка;
        }

        void начать(BlockPos площадка, int вдоль) {
            this.площадка = площадка.immutable();
            this.вдоль = Math.floorMod(вдоль, 4);
            Arrays.fill(this.длина, 0);
            Arrays.fill(this.закрыт, false);
            Arrays.fill(this.веткиДо, 0);
            Arrays.fill(this.ветка, 0);
            Arrays.fill(this.веткаЗакрыта, false);
        }

        public int выкопано() {
            return this.клетки().size();
        }

        private int вбок(int коридор) {
            return (this.вдоль + (коридор == 0 ? 1 : 3)) % 4;
        }

        private BlockPos вКоридоре(int коридор, int i) {
            int d = this.вбок(коридор);
            return this.площадка.offset(СвояШахта.СТОРОНЫ[d][0] * i, 0, СвояШахта.СТОРОНЫ[d][1] * i);
        }

        private BlockPos вВетке(int коридор, int у, int бок, int j) {
            int d = бок == 0 ? this.вдоль : (this.вдоль + 2) % 4;
            return this.вКоридоре(коридор, у).offset(СвояШахта.СТОРОНЫ[d][0] * j, 0, СвояШахта.СТОРОНЫ[d][1] * j);
        }

        public СвояШахта.Забой следующий() {
            if (this.площадка == null) {
                return null;
            }

            for (int к = 0; к < 2; к++) {
                if (!this.закрыт[к]) {
                    int у = this.длина[к];
                    if (у > 0 && у % 4 == 0 && this.веткиДо[к] < у) {
                        for (int бок = 0; бок < 2; бок++) {
                            int м = к * 2 + бок;
                            if (!this.веткаЗакрыта[м] && this.ветка[м] < 16) {
                                return new СвояШахта.Забой(this.вВетке(к, у, бок, this.ветка[м]), this.вВетке(к, у, бок, this.ветка[м] + 1), к, бок);
                            }
                        }

                        this.веткиДо[к] = у;

                        for (int бок = 0; бок < 2; бок++) {
                            this.ветка[к * 2 + бок] = 0;
                            this.веткаЗакрыта[к * 2 + бок] = false;
                        }
                    }

                    if (у < 64) {
                        return new СвояШахта.Забой(this.вКоридоре(к, у), this.вКоридоре(к, у + 1), к, -1);
                    }

                    this.закрыт[к] = true;
                }
            }

            return null;
        }

        void прошёл(СвояШахта.Забой з) {
            if (з.ветка() < 0) {
                this.длина[з.коридор()]++;
            } else {
                this.ветка[з.коридор() * 2 + з.ветка()]++;
            }
        }

        void упёрся(СвояШахта.Забой з) {
            if (з.ветка() < 0) {
                this.закрыт[з.коридор()] = true;
            } else {
                this.веткаЗакрыта[з.коридор() * 2 + з.ветка()] = true;
            }
        }

        void закрыть(int коридор) {
            this.закрыт[коридор] = true;
            this.веткаЗакрыта[коридор * 2] = true;
            this.веткаЗакрыта[коридор * 2 + 1] = true;
        }

        int коридорГде(BlockPos ноги) {
            if (this.площадка == null) {
                return -1;
            }

            for (int к = 0; к < 2; к++) {
                int d = this.вбок(к);
                if ((ноги.getX() - this.площадка.getX()) * СвояШахта.СТОРОНЫ[d][0] + (ноги.getZ() - this.площадка.getZ()) * СвояШахта.СТОРОНЫ[d][1] > 0) {
                    return к;
                }
            }

            return -1;
        }

        List<BlockPos> клетки() {
            List<BlockPos> клетки = new ArrayList<>();
            if (this.площадка == null) {
                return клетки;
            }

            for (int к = 0; к < 2; к++) {
                for (int i = 1; i <= this.длина[к]; i++) {
                    клетки.add(this.вКоридоре(к, i));
                    if (i % 4 == 0) {
                        for (int бок = 0; бок < 2; бок++) {
                            int до = i <= this.веткиДо[к] ? 16 : (i == this.длина[к] ? this.ветка[к * 2 + бок] : 0);

                            for (int j = 1; j <= до; j++) {
                                клетки.add(this.вВетке(к, i, бок, j));
                            }
                        }
                    }
                }
            }

            return клетки;
        }

        CompoundTag save() {
            CompoundTag т = new CompoundTag();
            if (this.площадка != null) {
                т.putLong("landing", this.площадка.asLong());
                т.putInt("along", this.вдоль);
                т.putIntArray("length", this.длина);
                т.putIntArray("branchesUpTo", this.веткиДо);
                т.putIntArray("branch", this.ветка);
                т.putByteArray("closed", new byte[]{(byte)(this.закрыт[0] ? 1 : 0), (byte)(this.закрыт[1] ? 1 : 0)});
                byte[] ветки = new byte[4];

                for (int i = 0; i < 4; i++) {
                    ветки[i] = (byte)(this.веткаЗакрыта[i] ? 1 : 0);
                }

                т.putByteArray("branchClosed", ветки);
            }

            return т;
        }

        void load(CompoundTag т) {
            this.площадка = null;
            Arrays.fill(this.длина, 0);
            Arrays.fill(this.закрыт, false);
            Arrays.fill(this.веткиДо, 0);
            Arrays.fill(this.ветка, 0);
            Arrays.fill(this.веткаЗакрыта, false);
            if (т.contains("landing")) {
                this.площадка = BlockPos.of(т.getLong("landing"));
                this.вдоль = Math.floorMod(т.getInt("along"), 4);
                int[] длина = т.getIntArray("length");
                int[] веткиДо = т.getIntArray("branchesUpTo");
                int[] ветка = т.getIntArray("branch");
                byte[] закрыт = т.getByteArray("closed");
                byte[] ветки = т.getByteArray("branchClosed");

                for (int i = 0; i < 2; i++) {
                    this.длина[i] = i < длина.length ? Math.max(0, Math.min(64, длина[i])) : 0;
                    this.веткиДо[i] = i < веткиДо.length ? веткиДо[i] : 0;
                    this.закрыт[i] = i < закрыт.length && закрыт[i] != 0;
                }

                for (int i = 0; i < 4; i++) {
                    this.ветка[i] = i < ветка.length ? Math.max(0, Math.min(16, ветка[i])) : 0;
                    this.веткаЗакрыта[i] = i < ветки.length && ветки[i] != 0;
                }
            }
        }
    }
}
