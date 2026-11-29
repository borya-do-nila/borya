package net.donila.friend.debug;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class HomePlots {
    public static final int ШАГ = 20;
    public static final int РЯД = 10;
    public static final int СЕРЕДИНА = 10;
    public static final int БЕТОН = 2;
    private static final int ЯКОРЕЙ = 15;
    static final int ТИХО = 18;
    private static final int ВЫСОТА = 12;
    private static final Block[][] МАТЕРИАЛЫ = new Block[][]{
        {Blocks.DIRT, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.NETHERRACK},
        {Blocks.COBBLESTONE, Blocks.COBBLESTONE, Blocks.STONE, Blocks.ANDESITE, Blocks.COBBLED_DEEPSLATE, Blocks.MOSSY_COBBLESTONE},
        {Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.OAK_LOG, Blocks.SPRUCE_LOG},
        {
                Blocks.STONE_BRICKS,
                Blocks.BRICKS,
                Blocks.WHITE_WOOL,
                Blocks.WHITE_CONCRETE,
                Blocks.TERRACOTTA,
                Blocks.QUARTZ_BLOCK,
                Blocks.POLISHED_ANDESITE,
                Blocks.SANDSTONE,
                Blocks.DEEPSLATE_BRICKS,
                Blocks.MUD_BRICKS
        }
    };
    private static final Block[] КРЫШИ = new Block[]{
        Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.STONE_BRICKS, Blocks.COBBLESTONE, Blocks.OAK_SLAB, Blocks.SPRUCE_SLAB, Blocks.DIRT
    };
    private static final Block[] КРОВАТИ = new Block[]{
        Blocks.RED_BED, Blocks.BLUE_BED, Blocks.GREEN_BED, Blocks.YELLOW_BED, Blocks.WHITE_BED, Blocks.BROWN_BED
    };
    private static final Block[] КОВРЫ = new Block[]{
        Blocks.RED_CARPET, Blocks.BLUE_CARPET, Blocks.GREEN_CARPET, Blocks.YELLOW_CARPET, Blocks.WHITE_CARPET, Blocks.BROWN_CARPET
    };
    private static final Block[] ГОРШКИ = new Block[]{Blocks.POTTED_POPPY, Blocks.POTTED_DANDELION, Blocks.POTTED_FERN, Blocks.POTTED_OAK_SAPLING};
    private static final String[] ДОМА = new String[]{"поле.txt", "участки.tsv", "итог.tsv"};
    private static final String[] ПЕЩЕРЫ = new String[]{"пещеры.txt", "пещеры-участки.tsv", "итог-пещеры.tsv"};

    private HomePlots() {
    }

    public static void register() {
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            CommandRegistrationCallback.EVENT
                .register(
                    (dispatcher, registry, environment) -> dispatcher.register(
                        Commands.literal("калибровка")
                            .requires(кто -> кто.hasPermission(2))
                            .then(
                                Commands.literal("строить")
                                    .executes(c -> строить(c.getSource(), 1L))
                                    .then(
                                        Commands.argument("зерно", LongArgumentType.longArg())
                                            .executes(c -> строить(c.getSource(), LongArgumentType.getLong(c, "зерно")))
                                    )
                            )
                            .then(
                                Commands.literal("пещеры")
                                    .executes(c -> пещеры(c.getSource(), 1L))
                                    .then(
                                        Commands.argument("зерно", LongArgumentType.longArg())
                                            .executes(c -> пещеры(c.getSource(), LongArgumentType.getLong(c, "зерно")))
                                    )
                            )
                            .then(Commands.literal("итог").executes(c -> итог(c.getSource())))
                            .then(Commands.literal("сброс").executes(c -> сброс(c.getSource())))
                            .then(
                                Commands.literal("постройка")
                                    .then(
                                        Commands.argument("имя", StringArgumentType.word())
                                            .suggests((c, b) -> SharedSuggestionProvider.suggest(Structures.имена(), b))
                                            .executes(c -> постройка(c.getSource(), StringArgumentType.getString(c, "имя")))
                                    )
                            )
                    )
                );
        }
    }

    private static int сброс(CommandSourceStack кто) throws CommandSyntaxException {
        ServerPlayer игрок = кто.getPlayerOrException();
        List<BoryaEntity> бори = игрок.serverLevel().getEntitiesOfClass(BoryaEntity.class, игрок.getBoundingBox().inflate(64.0));

        for (BoryaEntity боря : бори) {
            боря.событияДома().сбросить();
            боря.дом().забыть();
        }

        int сколько = бори.size();
        кто.sendSuccess(
            () -> Component.literal(
                сколько == 0 ? "[калибровка] Бори рядом нет — сбрасывать некому" : "[калибровка] события дома и Борин дом сброшены — можно проверять заново"
            ),
            false
        );
        return сколько;
    }

    private static int постройка(CommandSourceStack кто, String имя) throws CommandSyntaxException {
        ServerPlayer игрок = кто.getPlayerOrException();
        BlockPos где = игрок.blockPosition().offset(8, 0, 8);
        StructureStart начало = Structures.поставить(игрок.serverLevel(), ResourceLocation.withDefaultNamespace(имя), где);
        if (начало == null) {
            кто.sendFailure(Component.literal("[калибровка] не встала: " + имя));
            return 0;
        } else {
            BoundingBox рамка = начало.getBoundingBox();
            кто.sendSuccess(
                () -> Component.literal(
                    String.format(
                        Locale.ROOT,
                        "[калибровка] %s: от %d %d %d до %d %d %d",
                        имя,
                        рамка.minX(),
                        рамка.minY(),
                        рамка.minZ(),
                        рамка.maxX(),
                        рамка.maxY(),
                        рамка.maxZ()
                    )
                ),
                false
            );
            return 1;
        }
    }

    private static int строить(CommandSourceStack кто, long зерно) throws CommandSyntaxException {
        ServerPlayer игрок = кто.getPlayerOrException();
        ServerLevel мир = игрок.serverLevel();
        BlockPos начало = прежнее(мир, ДОМА[0]);
        if (начало == null) {
            int x = игрок.getBlockX() + 3;
            int z = игрок.getBlockZ() + 3;
            начало = new BlockPos(x, мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        }

        int плохо = записать(кто, мир, ДОМА, начало, зерно, поле(мир, начало, 10, 10, зерно));
        BlockPos н = начало;
        кто.sendSuccess(
            () -> Component.literal(
                String.format(
                    Locale.ROOT,
                    "[калибровка] 100 участков от %d %d %d%s. На белый бетон у таблички — шерсть: зелёная — дом, красная — не дом, жёлтая — не знаю. F9 лучше выключить. Потом /калибровка итог",
                    н.getX(),
                    н.getY(),
                    н.getZ(),
                    плохо == 0 ? "" : ", не встало блоков: " + плохо
                )
            ),
            false
        );
        return 1;
    }

    private static int пещеры(CommandSourceStack кто, long зерно) throws CommandSyntaxException {
        ServerPlayer игрок = кто.getPlayerOrException();
        ServerLevel мир = игрок.serverLevel();
        BlockPos начало = прежнее(мир, ПЕЩЕРЫ[0]);
        BlockPos дома = прежнее(мир, ДОМА[0]);
        if (начало == null && дома != null) {
            начало = дома.offset(0, 0, -130);
        }

        if (начало == null) {
            int x = игрок.getBlockX() + 3;
            int z = игрок.getBlockZ() + 3;
            начало = new BlockPos(x, мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        }

        int плохо = записать(кто, мир, ПЕЩЕРЫ, начало, зерно, поле(мир, начало, 6, 6, (угол, номер) -> CavePlots.построить(мир, угол, номер, зерно)));
        BlockPos н = начало;
        кто.sendSuccess(
            () -> Component.literal(
                String.format(
                    Locale.ROOT,
                    "[калибровка] %d пещерных участков от %d %d %d%s. Шерсть — так же. В этот раз можно заглядывать в сундуки. Потом /калибровка итог",
                    36,
                    н.getX(),
                    н.getY(),
                    н.getZ(),
                    плохо == 0 ? "" : ", не встало блоков: " + плохо
                )
            ),
            false
        );
        return 1;
    }

    private static int записать(CommandSourceStack кто, ServerLevel мир, String[] файлы, BlockPos начало, long зерно, List<HomePlots.Участок> участки) {
        int неВстало = 0;
        StringBuilder опись = new StringBuilder("номер\tописание\n");

        for (HomePlots.Участок у : участки) {
            неВстало += у.неВстало();
            опись.append(у.номер()).append('\t').append(у.описание()).append('\n');
        }

        try {
            Path папка = папка();
            Files.writeString(
                папка.resolve(файлы[0]),
                String.format(
                    Locale.ROOT,
                    "%s\n%d\n%d %d %d\n%d\n",
                    мир.getServer().getWorldData().getLevelName(),
                    мир.getSeed(),
                    начало.getX(),
                    начало.getY(),
                    начало.getZ(),
                    зерно
                ),
                StandardCharsets.UTF_8
            );
            Files.writeString(папка.resolve(файлы[1]), опись.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            кто.sendFailure(Component.literal("[калибровка] не записать: " + e.getMessage()));
        }

        return неВстало;
    }

    private static int итог(CommandSourceStack кто) {
        ServerLevel мир = кто.getLevel();
        BlockPos дома = прежнее(мир, ДОМА[0]);
        BlockPos пещеры = прежнее(мир, ПЕЩЕРЫ[0]);
        if (дома == null && пещеры == null) {
            кто.sendFailure(Component.literal("[калибровка] полей в этом мире нет — сперва /калибровка строить"));
            return 0;
        }

        if (дома != null) {
            итог(кто, мир, ДОМА, дома, 10);
        }

        if (пещеры != null) {
            итог(кто, мир, ПЕЩЕРЫ, пещеры, 6);
        }

        return 1;
    }

    private static void итог(CommandSourceStack кто, ServerLevel мир, String[] файлы, BlockPos начало, int ряд) {
        List<HomePlots.Строка> строки = итог(мир, начало, ряд, ряд);
        Map<Integer, String> описания = new HashMap<>();
        int да = 0;
        int нет = 0;
        int незнаю = 0;

        try {
            Path папка = папка();
            Path опись = папка.resolve(файлы[1]);
            if (Files.exists(опись)) {
                for (String s : Files.readAllLines(опись, StandardCharsets.UTF_8)) {
                    String[] ч = s.split("\t", 2);
                    if (ч.length == 2 && ч[0].matches("\\d+")) {
                        описания.put(Integer.parseInt(ч[0]), ч[1]);
                    }
                }
            }

            StringBuilder s = new StringBuilder(шапка()).append('\n');

            for (HomePlots.Строка с : строки) {
                s.append(строка(с, описания.get(с.номер()))).append('\n');
                if (с.ответ() != null) {
                    if (с.ответ() == 1.0) {
                        да++;
                    } else if (с.ответ() == 0.0) {
                        нет++;
                    } else {
                        незнаю++;
                    }
                }
            }

            Files.writeString(папка.resolve(файлы[2]), s.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            кто.sendFailure(Component.literal("[калибровка] не записать: " + e.getMessage()));
            return;
        }

        int зелёных = да;
        int красных = нет;
        int жёлтых = незнаю;
        кто.sendSuccess(
            () -> Component.literal(
                String.format(
                    Locale.ROOT,
                    "[калибровка] %s: дом — %d, не дом — %d, не знаю — %d, без ответа — %d. Записано в run/mcfriend/калибровка/%s",
                    файлы == ПЕЩЕРЫ ? "пещеры" : "дома",
                    зелёных,
                    красных,
                    жёлтых,
                    строки.size() - зелёных - красных - жёлтых,
                    файлы[2]
                )
            ),
            false
        );
    }

    private static BlockPos прежнее(ServerLevel мир, String имя) {
        try {
            Path файл = папка().resolve(имя);
            if (!Files.exists(файл)) {
                return null;
            } else {
                List<String> s = Files.readAllLines(файл, StandardCharsets.UTF_8);
                if (s.size() >= 3 && s.get(0).equals(мир.getServer().getWorldData().getLevelName()) && s.get(1).trim().equals(Long.toString(мир.getSeed()))) {
                    String[] ч = s.get(2).trim().split(" ");
                    return new BlockPos(Integer.parseInt(ч[0]), Integer.parseInt(ч[1]), Integer.parseInt(ч[2]));
                } else {
                    return null;
                }
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static Path папка() throws IOException {
        Path папка = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("калибровка");
        Files.createDirectories(папка);
        return папка;
    }

    public static List<HomePlots.Участок> поле(ServerLevel мир, BlockPos начало, int столбцов, int строк, long зерно) {
        return поле(мир, начало, столбцов, строк, (угол, номер) -> построить(мир, угол, номер, проект(зерно, номер)));
    }

    public static List<HomePlots.Участок> поле(ServerLevel мир, BlockPos начало, int столбцов, int строк, HomePlots.Строитель строитель) {
        int ширина = столбцов * 20;
        int глубина = строк * 20;
        очистить(мир, начало, ширина + 1, глубина + 1);
        List<BlockPos> забор = new ArrayList<>();

        for (int x = 0; x <= ширина; x++) {
            for (int z = 0; z <= глубина; z++) {
                if (x % 20 == 0 || z % 20 == 0) {
                    BlockPos p = начало.offset(x, 0, z);
                    мир.setBlock(p, Blocks.OAK_FENCE.defaultBlockState(), 18);
                    забор.add(p);
                }
            }
        }

        сомкнуть(мир, забор);
        List<HomePlots.Участок> участки = new ArrayList<>();

        for (int j = 0; j < строк; j++) {
            for (int i = 0; i < столбцов; i++) {
                int номер = j * столбцов + i + 1;
                BlockPos угол = начало.offset(i * 20, 0, j * 20);
                подставка(мир, угол, номер);
                участки.add(строитель.построить(угол, номер));
            }
        }

        return участки;
    }

    public static List<HomePlots.Строка> итог(ServerLevel мир, BlockPos начало, int столбцов, int строк) {
        Placed отметки = Placed.of(мир);
        List<HomePlots.Строка> строки = new ArrayList<>();

        for (int j = 0; j < строк; j++) {
            for (int i = 0; i < столбцов; i++) {
                int номер = j * столбцов + i + 1;
                BlockPos угол = начало.offset(i * 20, 0, j * 20);

                for (int cx = угол.getX() >> 4; cx <= угол.getX() + 20 >> 4; cx++) {
                    for (int cz = угол.getZ() >> 4; cz <= угол.getZ() + 20 >> 4; cz++) {
                        мир.getChunk(cx, cz);
                    }
                }

                BlockPos шерсть = угол.offset(2, 1, 2);
                BlockState s = мир.getBlockState(шерсть);
                Double ответ = !s.is(Blocks.GREEN_WOOL) && !s.is(Blocks.LIME_WOOL)
                    ? (s.is(Blocks.RED_WOOL) ? 0.0 : (s.is(Blocks.YELLOW_WOOL) ? 0.5 : null))
                    : 1.0;
                boolean отмечена = отметки.есть(шерсть);
                if (отмечена) {
                    отметки.снять(шерсть);
                }

                BlockPos центр = угол.offset(10, 0, 10);
                List<HomeGuess.Оценка> все = HomeGuess.оценить(мир, центр, 9);
                if (отмечена) {
                    отметки.отметить(шерсть);
                }

                HomeGuess.Оценка своя = все.isEmpty() ? null : все.get(0);

                for (HomeGuess.Оценка о : все) {
                    if (HomeGuess.внутри(о.зона(), центр.getX() + 0.5, центр.getZ() + 0.5)) {
                        своя = о;
                        break;
                    }
                }

                строки.add(new HomePlots.Строка(номер, ответ, все.size(), своя));
            }
        }

        return строки;
    }

    public static String шапка() {
        StringBuilder s = new StringBuilder("номер\tответ\tзон\tвероятность");

        for (HomeGuess.Улика у : HomeGuess.Улика.values()) {
            if (у != HomeGuess.Улика.СТЕНЫ) {
                s.append('\t').append(у.name());
            }
        }

        for (HomeGuess.Материал м : HomeGuess.Материал.values()) {
            s.append('\t').append(м.name());
        }

        return s.append("\tПРИРОДНЫЕ\tплощадь\tописание").toString();
    }

    public static String строка(HomePlots.Строка с, String описание) {
        HomeGuess.Оценка о = с.оценка();
        StringBuilder s = new StringBuilder();
        s.append(с.номер())
            .append('\t')
            .append(с.ответ() == null ? "-" : (с.ответ() == 1.0 ? "1" : (с.ответ() == 0.0 ? "0" : "0.5")))
            .append('\t')
            .append(с.зон());
        s.append('\t').append(о == null ? "-" : String.format(Locale.ROOT, "%.3f", о.вероятность()));

        for (HomeGuess.Улика у : HomeGuess.Улика.values()) {
            if (у != HomeGuess.Улика.СТЕНЫ) {
                s.append('\t').append(о != null && о.есть(у) ? 1 : 0);
            }
        }

        for (HomeGuess.Материал м : HomeGuess.Материал.values()) {
            s.append('\t').append(о == null ? "0" : String.format(Locale.ROOT, "%.3f", о.признаки().доля(м)));
        }

        s.append('\t').append(о == null ? "0" : String.format(Locale.ROOT, "%.3f", о.признаки().природные()));
        s.append('\t').append(о == null ? 0 : о.признаки().площадь());
        return s.append('\t').append(описание == null ? "" : описание).toString();
    }

    public static void очистить(ServerLevel мир, BlockPos начало, int ширина, int глубина) {
        BlockState воздух = Blocks.AIR.defaultBlockState();
        BlockState трава = Blocks.GRASS_BLOCK.defaultBlockState();
        MutableBlockPos p = new MutableBlockPos();

        for (int x = 0; x < ширина; x++) {
            for (int z = 0; z < глубина; z++) {
                p.set(начало.getX() + x, начало.getY() - 1, начало.getZ() + z);
                if (!мир.getBlockState(p).is(Blocks.GRASS_BLOCK)) {
                    мир.setBlock(p, трава, 18);
                }

                for (int y = 0; y <= 12; y++) {
                    p.setY(начало.getY() + y);
                    if (!мир.getBlockState(p).isAir()) {
                        мир.setBlock(p, воздух, 18);
                    }
                }
            }
        }
    }

    private static void подставка(ServerLevel мир, BlockPos угол, int номер) {
        мир.setBlock(угол.offset(2, 0, 2), Blocks.WHITE_CONCRETE.defaultBlockState(), 18);
        BlockPos знак = угол.offset(2, 0, 3);
        мир.setBlock(знак, Blocks.OAK_SIGN.defaultBlockState(), 18);
        if (мир.getBlockEntity(знак) instanceof SignBlockEntity табличка) {
            табличка.setText(
                табличка.getFrontText()
                    .setMessage(0, Component.literal("участок " + номер))
                    .setMessage(1, Component.literal("зелёная — дом"))
                    .setMessage(2, Component.literal("красная — нет"))
                    .setMessage(3, Component.literal("жёлтая — не знаю")),
                true
            );
        }
    }

    static void сомкнуть(ServerLevel мир, List<BlockPos> где) {
        for (BlockPos p : где) {
            BlockState было = мир.getBlockState(p);
            BlockState стало = Block.updateFromNeighbourShapes(было, мир, p);
            if (стало != было) {
                мир.setBlock(p, стало, 18);
            }
        }
    }

    public static HomePlots.Проект проект(long зерно, int номер) {
        if (номер <= 15) {
            return якорь(номер);
        }

        Random r = new Random(зерно * 1000003L + номер);
        HomePlots.Проект п = new HomePlots.Проект();
        п.цвет = r.nextInt(КОВРЫ.length);
        п.фонарь = r.nextBoolean();
        п.стена = материал(r, r.nextInt(МАТЕРИАЛЫ.length));
        double к = r.nextDouble();
        п.вид = к < 0.68
            ? HomePlots.Вид.ДОМ
            : (
                к < 0.74
                    ? HomePlots.Вид.НАВЕС
                    : (
                        к < 0.78
                            ? HomePlots.Вид.СТЕНА
                            : (
                                к < 0.81
                                    ? HomePlots.Вид.УГОЛ
                                    : (
                                        к < 0.84
                                            ? HomePlots.Вид.ЗАГОН
                                            : (
                                                к < 0.86
                                                    ? HomePlots.Вид.СТОЛБ
                                                    : (
                                                        к < 0.91
                                                            ? HomePlots.Вид.ПЛОЩАДКА
                                                            : (к < 0.94 ? HomePlots.Вид.БАШНЯ : (к < 0.97 ? HomePlots.Вид.СУНДУКИ : HomePlots.Вид.КРОВАТЬ))
                                                    )
                                            )
                                    )
                            )
                    )
            );
        switch (п.вид) {
            case ДОМ: {
                double р = r.nextDouble();
                int[] размер = р < 0.07
                    ? new int[]{1, 2}
                    : (
                        р < 0.32
                            ? new int[]{3, 3}
                            : (
                                р < 0.4
                                    ? new int[]{3, 5}
                                    : (р < 0.47 ? new int[]{5, 3} : (р < 0.8 ? new int[]{5, 5} : (р < 0.92 ? new int[]{7, 5} : new int[]{7, 7})))
                            )
                    );
                п.ш = размер[0];
                п.г = размер[1];
                double h = r.nextDouble();
                п.в = h < 0.3 ? 2 : (h < 0.85 ? 3 : 4);
                if (r.nextDouble() < 0.25) {
                    if (r.nextBoolean()) {
                        п.углы = r.nextBoolean() ? Blocks.OAK_LOG : Blocks.SPRUCE_LOG;
                    } else {
                        п.низ = r.nextBoolean() ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS;
                    }
                }

                double кр = r.nextDouble();
                п.крыша = кр < 0.2 ? null : (кр < 0.65 ? п.стена : (кр < 0.9 ? КРЫШИ[r.nextInt(КРЫШИ.length)] : Blocks.GLASS));
                double вх = r.nextDouble();
                п.вход = вх < 0.1 ? HomePlots.Вход.НЕТ : (вх < 0.4 ? HomePlots.Вход.ПРОЁМ : (вх < 0.9 ? HomePlots.Вход.ДВЕРЬ : HomePlots.Вход.ЖЕЛЕЗНАЯ));
                double ок = r.nextDouble();
                п.окна = ок < 0.5 ? HomePlots.Окна.НЕТ : (ок < 0.75 ? HomePlots.Окна.СТЕКЛО : HomePlots.Окна.ПАНЕЛИ);
                double пл = r.nextDouble();
                п.пол = пл < 0.6 ? null : (пл < 0.8 ? Blocks.OAK_PLANKS : (пл < 0.9 ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS));
                п.кровать = r.nextDouble() < 0.5;
                double сн = r.nextDouble();
                п.сундук = сн < 0.45 ? -1 : (сн < 0.65 ? 0 : 1);
                п.верстак = r.nextDouble() < 0.35;
                п.печь = r.nextDouble() < 0.3;
                п.свет = r.nextDouble() < 0.55;
                п.ковры = r.nextDouble() < 0.25;
                п.горшки = r.nextDouble() < 0.2;
                п.полки = r.nextDouble() < 0.15;
                п.знамя = r.nextDouble() < 0.1;
                п.свечи = r.nextDouble() < 0.1;
                break;
            }
            case НАВЕС:
                п.ш = r.nextBoolean() ? 3 : 5;
                п.г = 3;
                п.в = 2 + r.nextInt(2);
                п.крыша = п.стена;
                п.кровать = r.nextDouble() < 0.5;
                п.сундук = r.nextDouble() < 0.5 ? r.nextInt(2) : -1;
                п.свет = r.nextDouble() < 0.4;
                break;
            case СТЕНА:
                п.ш = 5 + r.nextInt(5);
                п.в = 2 + r.nextInt(3);
                break;
            case УГОЛ:
                п.в = 2 + r.nextInt(2);
                п.кровать = r.nextDouble() < 0.4;
                п.сундук = r.nextDouble() < 0.4 ? 1 : -1;
                п.свет = r.nextDouble() < 0.3;
                break;
            case ЗАГОН:
                п.стена = Blocks.OAK_FENCE;
                break;
            case СТОЛБ:
                п.стена = материал(r, r.nextInt(2));
                п.в = 4 + r.nextInt(5);
                break;
            case ПЛОЩАДКА: {
                п.ш = 5;
                п.г = 5;
                double пл = r.nextDouble();
                п.пол = пл < 0.3 ? null : (пл < 0.65 ? Blocks.OAK_PLANKS : (пл < 0.85 ? Blocks.COBBLESTONE : Blocks.STONE_BRICKS));
                п.кровать = r.nextDouble() < 0.7;
                п.сундук = r.nextDouble() < 0.6 ? r.nextInt(2) : -1;
                п.верстак = r.nextDouble() < 0.5;
                п.печь = r.nextDouble() < 0.3;
                п.свет = r.nextDouble() < 0.5;
                break;
            }
            case БАШНЯ:
                п.ш = 3;
                п.г = 3;
                п.в = 6 + r.nextInt(3);
                п.крыша = п.стена;
                п.окна = r.nextDouble() < 0.6 ? HomePlots.Окна.СТЕКЛО : HomePlots.Окна.НЕТ;
                п.кровать = r.nextDouble() < 0.4;
                п.сундук = r.nextDouble() < 0.4 ? 1 : -1;
                п.свет = r.nextDouble() < 0.5;
                break;
            case СУНДУКИ:
                п.сундук = r.nextDouble() < 0.7 ? 1 : 0;
                break;
            case КРОВАТЬ:
                п.кровать = true;
                п.свет = r.nextBoolean();
        }

        return п;
    }

    private static Block материал(Random r, int группа) {
        Block[] ряд = МАТЕРИАЛЫ[группа];
        return ряд[r.nextInt(ряд.length)];
    }

    private static HomePlots.Проект якорь(int номер) {
        HomePlots.Проект п = new HomePlots.Проект();
        switch (номер) {
            case 1:
                п.вид = HomePlots.Вид.СТЕНА;
                п.ш = 7;
                break;
            case 2:
                коробка(п, 5, 5, 3, Blocks.OAK_PLANKS, null, HomePlots.Вход.ПРОЁМ, HomePlots.Окна.НЕТ);
                п.сундук = 0;
                break;
            case 3:
                коробка(п, 5, 5, 3, Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, HomePlots.Вход.ДВЕРЬ, HomePlots.Окна.СТЕКЛО);
                п.кровать = true;
                п.сундук = 1;
                п.верстак = true;
                п.печь = true;
                п.свет = true;
                п.ковры = true;
                п.горшки = true;
                break;
            case 4:
                коробка(п, 3, 3, 2, Blocks.DIRT, null, HomePlots.Вход.НЕТ, HomePlots.Окна.НЕТ);
                п.кровать = true;
                п.сундук = 1;
                break;
            case 5:
                коробка(п, 3, 3, 3, Blocks.DIRT, Blocks.DIRT, HomePlots.Вход.ДВЕРЬ, HomePlots.Окна.НЕТ);
                п.кровать = true;
                п.сундук = 1;
                п.верстак = true;
                п.свет = true;
                break;
            case 6:
                коробка(п, 3, 3, 3, Blocks.COBBLESTONE, Blocks.COBBLESTONE, HomePlots.Вход.ДВЕРЬ, HomePlots.Окна.НЕТ);
                п.кровать = true;
                break;
            case 7:
                коробка(п, 5, 5, 3, Blocks.COBBLESTONE, Blocks.COBBLESTONE, HomePlots.Вход.ДВЕРЬ, HomePlots.Окна.ПАНЕЛИ);
                п.кровать = true;
                п.сундук = 1;
                п.верстак = true;
                п.печь = true;
                п.свет = true;
                п.ковры = true;
                break;
            case 8:
                коробка(п, 5, 5, 3, Blocks.STONE_BRICKS, Blocks.STONE_BRICKS, HomePlots.Вход.ДВЕРЬ, HomePlots.Окна.СТЕКЛО);
                break;
            case 9:
                коробка(п, 3, 3, 3, Blocks.GLASS, Blocks.GLASS, HomePlots.Вход.ДВЕРЬ, HomePlots.Окна.НЕТ);
                п.кровать = true;
                break;
            case 10:
                коробка(п, 3, 3, 3, Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, HomePlots.Вход.ДВЕРЬ, HomePlots.Окна.НЕТ);
                п.кровать = true;
                break;
            case 11:
                коробка(п, 1, 2, 2, Blocks.DIRT, Blocks.DIRT, HomePlots.Вход.НЕТ, HomePlots.Окна.НЕТ);
                п.кровать = true;
                break;
            case 12:
                коробка(п, 3, 3, 3, Blocks.NETHERRACK, Blocks.NETHERRACK, HomePlots.Вход.ПРОЁМ, HomePlots.Окна.НЕТ);
                п.кровать = true;
                п.сундук = 1;
                break;
            case 13:
                коробка(п, 5, 5, 3, Blocks.OAK_LOG, Blocks.OAK_PLANKS, HomePlots.Вход.ДВЕРЬ, HomePlots.Окна.СТЕКЛО);
                п.кровать = true;
                п.сундук = 1;
                break;
            case 14:
                коробка(п, 5, 5, 3, Blocks.OAK_PLANKS, Blocks.OAK_PLANKS, HomePlots.Вход.ДВЕРЬ, HomePlots.Окна.СТЕКЛО);
                п.сундук = 1;
                п.верстак = true;
                п.печь = true;
                п.свет = true;
                п.ковры = true;
                п.полки = true;
                break;
            default:
                п.вид = HomePlots.Вид.ПЛОЩАДКА;
                п.ш = 5;
                п.г = 5;
                п.кровать = true;
                п.сундук = 1;
                п.верстак = true;
                п.свет = true;
        }

        return п;
    }

    private static void коробка(HomePlots.Проект п, int ш, int г, int в, Block стена, Block крыша, HomePlots.Вход вход, HomePlots.Окна окна) {
        п.вид = HomePlots.Вид.ДОМ;
        п.ш = ш;
        п.г = г;
        п.в = в;
        п.стена = стена;
        п.крыша = крыша;
        п.вход = вход;
        п.окна = окна;
    }

    public static HomePlots.Участок построить(ServerLevel мир, BlockPos угол, int номер, HomePlots.Проект п) {
        HomePlots.Стройка с = new HomePlots.Стройка(мир, угол);

        String что = switch (п.вид) {
            case ДОМ -> стены(с, п, false, false);
            case НАВЕС -> стены(с, п, true, false);
            case СТЕНА -> стена(с, п);
            case УГОЛ -> угол(с, п);
            case ЗАГОН -> загон(с);
            case СТОЛБ -> столб(с, п);
            case ПЛОЩАДКА -> площадка(с, п);
            case БАШНЯ -> стены(с, п, false, true);
            case СУНДУКИ -> сундуки(с, п);
            case КРОВАТЬ -> кровать(с, п);
        };
        сомкнуть(мир, с.свои);

        for (BlockPos p : с.свои) {
            if (мир.getBlockState(p).isAir()) {
                с.неВстало++;
            }
        }

        String обстановка = String.join(", ", с.обстановка);
        return new HomePlots.Участок(номер, с.свои.size(), с.неВстало, что + (обстановка.isEmpty() ? "" : "; " + обстановка));
    }

    private static String стены(HomePlots.Стройка с, HomePlots.Проект п, boolean безЮга, boolean лестница) {
        int ix0 = 10 - п.ш / 2;
        int iz0 = 10 - п.г / 2;
        int ix1 = ix0 + п.ш - 1;
        int iz1 = iz0 + п.г - 1;
        int дверьX = ix0 + п.ш / 2;
        boolean вход = !безЮга && п.вход != HomePlots.Вход.НЕТ;
        if (п.пол != null) {
            for (int x = ix0; x <= ix1; x++) {
                for (int z = iz0; z <= iz1; z++) {
                    с.блок(x, -1, z, п.пол.defaultBlockState());
                }
            }
        }

        for (int y = 0; y < п.в; y++) {
            for (int x = ix0 - 1; x <= ix1 + 1; x++) {
                for (int z = iz0 - 1; z <= iz1 + 1; z++) {
                    boolean запад = x == ix0 - 1;
                    boolean восток = x == ix1 + 1;
                    boolean север = z == iz0 - 1;
                    boolean юг = z == iz1 + 1;
                    if (запад || восток || север || юг) {
                        boolean угол = (запад || восток) && (север || юг);
                        if (!юг || угол || !безЮга && (!вход || x != дверьX || y > 1)) {
                            boolean окно = п.окна != HomePlots.Окна.НЕТ
                                && !угол
                                && (y == 1 || y == 4 && п.в >= 6)
                                && (север && x == дверьX && п.ш >= 3 || (запад || восток) && z == iz0 + п.г / 2 && п.г >= 3);
                            Block б = окно
                                ? (п.окна == HomePlots.Окна.СТЕКЛО ? Blocks.GLASS : Blocks.GLASS_PANE)
                                : (угол && п.углы != null ? п.углы : (y == 0 && п.низ != null ? п.низ : п.стена));
                            с.блок(x, y, z, б.defaultBlockState());
                        }
                    }
                }
            }
        }

        if (вход && п.вход != HomePlots.Вход.ПРОЁМ) {
            дверь(с, дверьX, iz1 + 1, п.вход == HomePlots.Вход.ЖЕЛЕЗНАЯ ? Blocks.IRON_DOOR : Blocks.OAK_DOOR);
        }

        if (п.крыша != null) {
            for (int x = ix0 - 1; x <= ix1 + 1; x++) {
                for (int z = iz0 - 1; z <= iz1 + 1; z++) {
                    с.блок(x, п.в, z, п.крыша.defaultBlockState());
                }
            }
        }

        if (лестница) {
            for (int y = 0; y < п.в; y++) {
                с.блок(ix0, y, iz0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
            }

            с.занять(ix0, iz0);
        }

        if (вход) {
            с.проход(дверьX, iz1);
        }

        обставить(с, п, ix0, iz0, ix1, iz1);
        String вид = безЮга ? "навес, юг открыт" : (лестница ? "башня" : "дом");
        StringBuilder s = new StringBuilder(String.format(Locale.ROOT, "%s %d×%d×%d; стены %s", вид, п.ш, п.г, п.в, имя(п.стена)));
        if (п.углы != null) {
            s.append(" + углы ").append(имя(п.углы));
        }

        if (п.низ != null) {
            s.append(" + низ ").append(имя(п.низ));
        }

        s.append("; крыша ").append(п.крыша == null ? "нет" : имя(п.крыша));
        if (!безЮга) {
            s.append("; вход ").append(switch (п.вход) {
                case НЕТ -> "нет";
                case ПРОЁМ -> "проём";
                case ДВЕРЬ -> "дверь";
                case ЖЕЛЕЗНАЯ -> "железная дверь";
            });
        }
        s.append("; окна ").append(switch (п.окна) {
            case НЕТ -> "нет";
            case СТЕКЛО -> "стекло";
            case ПАНЕЛИ -> "панели";
        });
        if (п.пол != null) {
            s.append("; пол ").append(имя(п.пол));
        }

        if (лестница) {
            s.append("; лестница");
        }

        return s.toString();
    }

    private static String стена(HomePlots.Стройка с, HomePlots.Проект п) {
        int x0 = 10 - п.ш / 2;

        for (int y = 0; y < п.в; y++) {
            for (int x = x0; x < x0 + п.ш; x++) {
                с.блок(x, y, 10, п.стена.defaultBlockState());
            }
        }

        return String.format(Locale.ROOT, "стена %d в длину, %d в высоту; %s", п.ш, п.в, имя(п.стена));
    }

    private static String угол(HomePlots.Стройка с, HomePlots.Проект п) {
        for (int y = 0; y < п.в; y++) {
            for (int i = 7; i <= 13; i++) {
                с.блок(i, y, 7, п.стена.defaultBlockState());
                if (i > 7) {
                    с.блок(7, y, i, п.стена.defaultBlockState());
                }
            }
        }

        обставить(с, п, 8, 8, 10, 10);
        return String.format(Locale.ROOT, "угол из двух стен по 7, высота %d; %s", п.в, имя(п.стена));
    }

    private static String загон(HomePlots.Стройка с) {
        for (int x = 7; x <= 13; x++) {
            for (int z = 7; z <= 13; z++) {
                boolean край = x == 7 || x == 13 || z == 7 || z == 13;
                if (край) {
                    if (x == 10 && z == 13) {
                        с.блок(x, 0, z, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.SOUTH));
                    } else {
                        с.блок(x, 0, z, Blocks.OAK_FENCE.defaultBlockState());
                    }
                }
            }
        }

        return "загон 7×7 из забора с калиткой";
    }

    private static String столб(HomePlots.Стройка с, HomePlots.Проект п) {
        for (int y = 0; y < п.в; y++) {
            с.блок(10, y, 10, п.стена.defaultBlockState());
        }

        return String.format(Locale.ROOT, "столб высотой %d; %s", п.в, имя(п.стена));
    }

    private static String площадка(HomePlots.Стройка с, HomePlots.Проект п) {
        if (п.пол != null) {
            for (int x = 8; x <= 12; x++) {
                for (int z = 8; z <= 12; z++) {
                    с.блок(x, -1, z, п.пол.defaultBlockState());
                }
            }
        }

        int край = п.пол == null ? 1 : 2;
        обставить(с, п, 10 - край, 10 - край, 10 + край, 10 + край);
        return "под открытым небом, пол " + (п.пол == null ? "трава" : имя(п.пол));
    }

    private static String сундуки(HomePlots.Стройка с, HomePlots.Проект п) {
        for (int x = 7; x <= 11; x += 2) {
            сундук(с, x, 10, п.сундук > 0);
        }

        с.обстановка.clear();
        return п.сундук > 0 ? "три сундука с вещами в поле" : "три пустых сундука в поле";
    }

    private static String кровать(HomePlots.Стройка с, HomePlots.Проект п) {
        кровать(с, 10, 10, КРОВАТИ[п.цвет]);
        if (п.свет) {
            с.блок(12, 0, 10, Blocks.TORCH.defaultBlockState());
        }

        return п.свет ? "кровать в поле, рядом факел" : "кровать в поле";
    }

    static void обставить(HomePlots.Стройка с, HomePlots.Проект п, int ix0, int iz0, int ix1, int iz1) {
        if (п.кровать && iz1 > iz0) {
            for (int x : new int[]{ix0, ix1}) {
                if (с.свободно(x, iz0) && с.свободно(x, iz0 + 1)) {
                    кровать(с, x, iz0, КРОВАТИ[п.цвет]);
                    с.обстановка.add("кровать");
                    break;
                }
            }
        }

        if (п.сундук >= 0) {
            int[] к = с.место(ix0, iz0, ix1, iz1, ix1, iz0);
            if (к != null) {
                сундук(с, к[0], к[1], п.сундук > 0);
            }
        }

        мебель(с, п.верстак, Blocks.CRAFTING_TABLE, "верстак", ix0, iz0, ix1, iz1, ix1, iz0 + 1);
        мебель(с, п.печь, Blocks.FURNACE, "печь", ix0, iz0, ix1, iz1, ix1 - 1, iz0);
        if (п.полки) {
            мебель(с, true, Blocks.BOOKSHELF, "книжные полки", ix0, iz0, ix1, iz1, ix0 + 1, iz0);
            мебель(с, true, Blocks.BOOKSHELF, null, ix0, iz0, ix1, iz1, ix0 + 2, iz0);
        }

        мебель(с, п.свет, п.фонарь ? Blocks.LANTERN : Blocks.TORCH, п.фонарь ? "фонарь" : "факел", ix0, iz0, ix1, iz1, ix0, iz1);
        мебель(с, п.горшки, ГОРШКИ[п.цвет % ГОРШКИ.length], "горшок с цветком", ix0, iz0, ix1, iz1, ix1, iz1);
        мебель(с, п.знамя, Blocks.WHITE_BANNER, "знамя", ix0, iz0, ix1, iz1, ix0 + 1, iz1);
        мебель(с, п.свечи, Blocks.CANDLE, "свеча", ix0, iz0, ix1, iz1, ix1 - 1, iz1);
        if (п.ковры) {
            int ковров = 0;

            for (int x = ix0; x <= ix1; x++) {
                for (int z = iz0; z <= iz1; z++) {
                    if (!с.стоит(x, z)) {
                        с.блок(x, 0, z, КОВРЫ[п.цвет].defaultBlockState());
                        с.занять(x, z);
                        ковров++;
                    }
                }
            }

            if (ковров > 0) {
                с.обстановка.add("ковры");
            }
        }
    }

    private static void мебель(HomePlots.Стройка с, boolean надо, Block б, String слово, int ix0, int iz0, int ix1, int iz1, int x, int z) {
        if (надо) {
            int[] к = с.место(ix0, iz0, ix1, iz1, x, z);
            if (к != null) {
                с.блок(к[0], 0, к[1], б.defaultBlockState());
                if (слово != null) {
                    с.обстановка.add(слово);
                }
            }
        }
    }

    static void сундук(HomePlots.Стройка с, int x, int z, boolean вещи) {
        с.блок(x, 0, z, Blocks.CHEST.defaultBlockState());
        с.занять(x, z);
        if (вещи && с.мир.getBlockEntity(с.угол.offset(x, 0, z)) instanceof ChestBlockEntity ящик) {
            ящик.setItem(0, new ItemStack(Items.BREAD, 6));
            ящик.setItem(1, new ItemStack(Items.COBBLESTONE, 32));
        }

        с.обстановка.add(вещи ? "сундук с вещами" : "пустой сундук");
    }

    static void кровать(HomePlots.Стройка с, int x, int z, Block кровать) {
        BlockState голова = кровать.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD);
        с.блок(x, 0, z, голова);
        с.блок(x, 0, z + 1, голова.setValue(BedBlock.PART, BedPart.FOOT));
        с.занять(x, z);
        с.занять(x, z + 1);
    }

    static void дверь(HomePlots.Стройка с, int x, int z, Block дверь) {
        BlockState низ = дверь.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        с.блок(x, 0, z, низ);
        с.блок(x, 1, z, низ.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    static String имя(Block б) {
        return б.getName().getString();
    }

    public enum Вид {
        ДОМ,
        НАВЕС,
        СТЕНА,
        УГОЛ,
        ЗАГОН,
        СТОЛБ,
        ПЛОЩАДКА,
        БАШНЯ,
        СУНДУКИ,
        КРОВАТЬ;
    }

    public enum Вход {
        НЕТ,
        ПРОЁМ,
        ДВЕРЬ,
        ЖЕЛЕЗНАЯ;
    }

    public enum Окна {
        НЕТ,
        СТЕКЛО,
        ПАНЕЛИ;
    }

    public static final class Проект {
        public HomePlots.Вид вид = HomePlots.Вид.ДОМ;
        public int ш = 3;
        public int г = 3;
        public int в = 3;
        public Block стена = Blocks.OAK_PLANKS;
        public Block углы;
        public Block низ;
        public Block крыша;
        public Block пол;
        public HomePlots.Вход вход = HomePlots.Вход.ДВЕРЬ;
        public HomePlots.Окна окна = HomePlots.Окна.НЕТ;
        public boolean кровать;
        public int сундук = -1;
        public boolean верстак;
        public boolean печь;
        public boolean свет;
        public boolean фонарь;
        public boolean ковры;
        public boolean горшки;
        public boolean полки;
        public boolean знамя;
        public boolean свечи;
        public int цвет;
    }

    public interface Строитель {
        HomePlots.Участок построить(BlockPos var1, int var2);
    }

    static final class Стройка {
        final ServerLevel мир;
        final BlockPos угол;
        final Placed отметки;
        final List<BlockPos> свои = new ArrayList<>();
        final List<String> обстановка = new ArrayList<>();
        private final Set<Integer> занято = new HashSet<>();
        private final Set<Integer> проход = new HashSet<>();
        int неВстало;

        Стройка(ServerLevel мир, BlockPos угол) {
            this.мир = мир;
            this.угол = угол;
            this.отметки = Placed.of(мир);
        }

        void блок(int x, int y, int z, BlockState state) {
            BlockPos p = this.угол.offset(x, y, z);
            this.мир.setBlock(p, state, 18);
            if (this.мир.getBlockState(p).is(state.getBlock())) {
                this.отметки.отметить(p);
                this.свои.add(p);
            } else {
                this.неВстало++;
            }
        }

        void занять(int x, int z) {
            this.занято.add(x * 64 + z);
        }

        void проход(int x, int z) {
            this.проход.add(x * 64 + z);
        }

        boolean стоит(int x, int z) {
            return this.занято.contains(x * 64 + z);
        }

        boolean свободно(int x, int z) {
            return !this.стоит(x, z) && !this.проход.contains(x * 64 + z);
        }

        int[] место(int ix0, int iz0, int ix1, int iz1, int x, int z) {
            if (x >= ix0 && x <= ix1 && z >= iz0 && z <= iz1 && this.свободно(x, z)) {
                this.занять(x, z);
                return new int[]{x, z};
            }

            for (int zz = iz0; zz <= iz1; zz++) {
                for (int xx = ix0; xx <= ix1; xx++) {
                    if (this.свободно(xx, zz)) {
                        this.занять(xx, zz);
                        return new int[]{xx, zz};
                    }
                }
            }

            return null;
        }
    }

    public record Строка(int номер, Double ответ, int зон, HomeGuess.Оценка оценка) {
    }

    public record Участок(int номер, int блоков, int неВстало, String описание) {
    }
}
