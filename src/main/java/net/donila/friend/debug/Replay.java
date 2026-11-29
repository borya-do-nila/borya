package net.donila.friend.debug;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Function;
import java.util.zip.GZIPInputStream;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Move;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class Replay {
    public static final String МЕТКА = "mcfriend_povtor";
    static final Path ПАПКА = Path.of(System.getProperty("mcfriend.replays", "Z:\\стенд-сервер\\отчёты\\повторы"));
    private static final int ДО_БЕДЫ = 400;
    private static final int ЧАСТИЦЫ_КАЖДЫЕ = 10;
    private static final int ФЛАГИ = 50;
    private static Replay.Показ идёт;
    private static final int КАНАЛ_ПОВТОРА = 3;

    private Replay() {
    }

    private static Replay.Запись прочитать(Path файл) throws IOException {
        Replay.Запись з = new Replay.Запись();
        RegistryLookup<Block> реестр = BuiltInRegistries.BLOCK.asLookup();

        for (String строка : Files.readAllLines(файл, StandardCharsets.UTF_8)) {
            if (!строка.isEmpty() && !строка.startsWith("#")) {
                String[] ч = строка.split(" ");

                try {
                    int тик;
                    switch (ч[0]) {
                        case "поход":
                            з.номер = Integer.parseInt(ч[1]);
                            continue;
                        case "сид":
                            з.сид = Long.parseLong(ч[1]);
                            continue;
                        case "цель":
                            з.цель = new BlockPos(Integer.parseInt(ч[1]), Integer.parseInt(ч[2]), Integer.parseInt(ч[3]));
                            continue;
                        case "т":
                            тик = Integer.parseInt(ч[1]);
                            if (з.первый < 0) {
                                з.первый = тик;
                            }
                            break;
                        case "б":
                            з.блоки
                                .add(
                                    new Replay.Блок(
                                        Integer.parseInt(ч[1]),
                                        new BlockPos(Integer.parseInt(ч[2]), Integer.parseInt(ч[3]), Integer.parseInt(ч[4])),
                                        BlockStateParser.parseForBlock(реестр, ч[5], false).blockState(),
                                        BlockStateParser.parseForBlock(реестр, ч[6], false).blockState()
                                    )
                                );
                            continue;
                        case "п":
                            List<BlockPos> куда = new ArrayList<>();
                            List<String> виды = new ArrayList<>();
                            if (!"-".equals(ч[3])) {
                                for (String ход : ч[3].split(";")) {
                                    String[] к = ход.split(",");
                                    куда.add(new BlockPos(Integer.parseInt(к[0]), Integer.parseInt(к[1]), Integer.parseInt(к[2])));
                                    виды.add(к[3]);
                                }
                            }

                            з.пути.put(Integer.parseInt(ч[1]), new Replay.Путь(куда, виды));
                            continue;
                        case "р":
                            з.руки.put(Integer.parseInt(ч[1]), ч[2]);
                            continue;
                        case "м":
                            з.взмахи.add(Integer.parseInt(ч[1]));
                            continue;
                        case "у":
                            з.удары.put(Integer.parseInt(ч[1]), ч[2]);
                            continue;
                        case "мб":
                            з.злые
                                .computeIfAbsent(Integer.parseInt(ч[1]), т -> new ArrayList<>())
                                .add(
                                    new Replay.Злой(
                                        Integer.parseInt(ч[2]),
                                        ч[3],
                                        Double.parseDouble(ч[4]),
                                        Double.parseDouble(ч[5]),
                                        Double.parseDouble(ч[6]),
                                        Float.parseFloat(ч[7]),
                                        Float.parseFloat(ч[8]),
                                        Float.parseFloat(ч[9]),
                                        "1".equals(ч[10]),
                                        ч[11]
                                    )
                                );
                            continue;
                        case "ты":
                            з.ты
                                .put(
                                    Integer.parseInt(ч[1]),
                                    new Replay.Игрок(
                                        Double.parseDouble(ч[2]), Double.parseDouble(ч[3]), Double.parseDouble(ч[4]), Float.parseFloat(ч[5]), "1".equals(ч[6])
                                    )
                                );
                            continue;
                        case "д":
                            з.дела.put(Integer.parseInt(ч[1]), ч.length > 2 ? ч[2].replace('_', ' ') : "");
                            continue;
                        case "с":
                            з.слова.put(Integer.parseInt(ч[1]), ч.length > 2 ? ч[2].replace('_', ' ') : "");
                            continue;
                        case "итог":
                            з.итог = ч[1].replace('_', ' ');
                            з.почему = ч[2].replace('_', ' ');
                        default:
                            continue;
                    }

                    while (!з.кадры.isEmpty() && з.первый + з.кадры.size() < тик) {
                        з.кадры.add(з.кадры.get(з.кадры.size() - 1));
                    }

                    з.кадры
                        .add(
                            new Replay.Кадр(
                                Double.parseDouble(ч[2]),
                                Double.parseDouble(ч[3]),
                                Double.parseDouble(ч[4]),
                                Float.parseFloat(ч[5]),
                                Float.parseFloat(ч[6]),
                                Float.parseFloat(ч[7]),
                                Float.parseFloat(ч[8]),
                                Float.parseFloat(ч[9]),
                                Integer.parseInt(ч[10]),
                                ч[11],
                                Integer.parseInt(ч[12])
                            )
                        );
                } catch (RuntimeException | CommandSyntaxException плохо) {
                    з.плохих++;
                }
            }
        }

        return з;
    }

    public static String начать(ServerLevel мир, int номер, ServerPlayer кто) {
        Path файл = ПАПКА.resolve("поход-" + номер + ".txt");
        if (!Files.exists(файл)) {
            return "Нет записи " + файл + ". Прогони походы на стенде.";
        }

        Replay.Запись з;
        try {
            з = прочитать(файл);
        } catch (IOException беда) {
            return "Запись не читается: " + беда.getMessage();
        }

        if (з.кадры.isEmpty()) {
            return "В записи нет ни одного кадра.";
        }

        стоп();
        идёт = new Replay.Показ(з, мир, кто == null ? null : кто.getUUID());
        StringBuilder ответ = new StringBuilder(
            String.format(
                Locale.ROOT, "Повтор похода %d: %s%s, %.0f с.", з.номер, з.итог, "-".equals(з.почему) ? "" : " (" + з.почему + ")", з.кадры.size() / 20.0
            )
        );
        Path мирФайл = ПАПКА.resolve("поход-" + номер + ".мир");
        if (Files.exists(мирФайл)) {
            try {
                int поменяли = 0;

                for (Replay.Клетка к : вокруг(мирФайл)) {
                    BlockState было = мир.getBlockState(к.где());
                    if (было != к.как()) {
                        идёт.стояло.add(new Replay.Клетка(к.где(), было));
                        мир.setBlock(к.где(), к.как(), 50);
                        поменяли++;
                    }
                }

                ответ.append(" Мир вокруг пути — как на стенде: поправлено блоков ").append(поменяли).append('.');
            } catch (IOException | RuntimeException | CommandSyntaxException беда) {
                ответ.append(" Мир вокруг пути не прочитался: ").append(беда.getMessage()).append('.');
            }
        } else {
            ответ.append(" Мира вокруг пути в записи нет — деревья и корни могут не совпасть.");
        }

        if (з.сид != Long.MIN_VALUE && мир.getSeed() != з.сид) {
            ответ.append(" ВНИМАНИЕ: у этого мира сид ").append(мир.getSeed()).append(", а у записи ").append(з.сид).append(" — рельеф не совпадёт.");
        }

        if (з.плохих > 0) {
            ответ.append(" Строк не прочитано: ").append(з.плохих).append('.');
        }

        if (кто != null) {
            Replay.Кадр к = з.кадры.get(0);
            кто.teleportTo(мир, к.x() - 4.0, к.y() + 3.0, к.z(), -90.0F, 25.0F);
        }

        return ответ.toString();
    }

    public static void стоп() {
        Replay.Показ п = идёт;
        if (п != null) {
            идёт = null;
            применитьДо(п, Integer.MIN_VALUE, false);

            for (int i = п.стояло.size() - 1; i >= 0; i--) {
                Replay.Клетка к = п.стояло.get(i);
                п.мир.setBlock(к.где(), к.как(), 50);
            }

            if (п.актёр != null && !п.актёр.isRemoved()) {
                п.актёр.discard();
            }

            п.куклы.values().forEach(Entity::discard);
            п.куклы.clear();
            if (п.ты != null) {
                п.ты.discard();
            }
        }
    }

    private static List<Replay.Клетка> вокруг(Path файл) throws IOException, CommandSyntaxException {
        RegistryLookup<Block> реестр = BuiltInRegistries.BLOCK.asLookup();
        List<BlockState> палитра = new ArrayList<>();
        List<Replay.Клетка> клетки = new ArrayList<>();

        String строка;
        try (BufferedReader чтение = new BufferedReader(new InputStreamReader(new GZIPInputStream(Files.newInputStream(файл)), StandardCharsets.UTF_8))) {
            while ((строка = чтение.readLine()) != null) {
                String[] ч = строка.split(" ");
                if ("з".equals(ч[0])) {
                    палитра.add(BlockStateParser.parseForBlock(реестр, ч[2], false).blockState());
                } else if ("в".equals(ч[0])) {
                    клетки.add(
                        new Replay.Клетка(
                            new BlockPos(Integer.parseInt(ч[1]), Integer.parseInt(ч[2]), Integer.parseInt(ч[3])), палитра.get(Integer.parseInt(ч[4]))
                        )
                    );
                }
            }
        }

        return клетки;
    }

    public static Entity актёр() {
        Replay.Показ п = идёт;
        return п == null ? null : п.актёр;
    }

    public static int тикПоказа() {
        Replay.Показ п = идёт;
        return п != null && п.актёр != null ? п.тик() : -1;
    }

    private static void тик(MinecraftServer сервер) {
        Replay.Показ п = идёт;
        if (п != null) {
            п.тики++;
            if (п.актёр == null || п.актёр.isRemoved()) {
                п.актёр = null;
                Replay.Кадр к = п.кадр();
                if (!п.мир.isPositionEntityTicking(BlockPos.containing(к.x(), к.y(), к.z()))) {
                    return;
                }

                завестиАктёра(п);
                применитьДо(п, п.тик(), false);
                п.показан = п.тик();
            }

            if (!п.пауза) {
                п.позиция = Math.min(п.всего(), п.позиция + п.скорость);
            }

            int сейчас = п.тик();
            применитьДо(п, сейчас, true);

            for (int т = п.показан + 1; т <= сейчас; т++) {
                if (п.запись.взмахи.contains(т)) {
                    п.актёр.swing(InteractionHand.MAIN_HAND);
                }

                String чем = п.запись.удары.get(т);
                if (чем != null) {
                    п.мир.broadcastDamageEvent(п.актёр, удар(п.актёр, чем));
                }

                String сказал = п.запись.слова.get(т);
                if (сказал != null) {
                    сказать(п, "Боря: «" + сказал + "»");
                }
            }

            п.показан = Math.max(п.показан, сейчас);
            рука(п, false);
            поставить(п);
            вокруг(п);
            boolean конец = п.позиция >= п.всего();
            if (конец && "погиб".equals(п.запись.итог) && !п.умер) {
                п.мир.broadcastEntityEvent(п.актёр, (byte)3);
                п.умер = true;
            }

            if (конец && !п.сказалКонец) {
                п.сказалКонец = true;
                сказать(
                    п,
                    "Конец записи: "
                        + п.запись.итог
                        + ("-".equals(п.запись.почему) ? "" : " (" + п.запись.почему + ")")
                        + ". Назад — /повтор беда или /повтор тик N, убрать — /повтор стоп."
                );
            }

            надписи(п);
        }
    }

    private static void завестиАктёра(Replay.Показ п) {
        WalkerEntity актёр = ModEntities.WALKER.create(п.мир);
        if (актёр != null) {
            актёр.addTag("mcfriend_povtor");
            актёр.setNoAi(true);
            актёр.setNoGravity(true);
            актёр.setInvulnerable(true);
            Replay.Кадр к = п.кадр();
            актёр.moveTo(к.x(), к.y(), к.z(), к.поворот(), к.наклон());
            актёр.setYHeadRot(к.голова());
            актёр.setYBodyRot(к.тело());
            п.актёр = актёр;
            п.умер = false;
            п.надпись = "";
            рука(п, true);
            п.мир.addFreshEntity(актёр);
        }
    }

    private static void поставить(Replay.Показ п) {
        List<Replay.Кадр> кадры = п.запись.кадры;
        int i = Mth.clamp((int)Math.floor(п.позиция), 0, кадры.size() - 1);
        int j = Math.min(i + 1, кадры.size() - 1);
        float доля = (float)(п.позиция - Math.floor(п.позиция));
        Replay.Кадр а = кадры.get(i);
        Replay.Кадр б = кадры.get(j);
        п.актёр.setPos(Mth.lerp(доля, а.x(), б.x()), Mth.lerp(доля, а.y(), б.y()), Mth.lerp(доля, а.z(), б.z()));
        п.актёр.setYRot(Mth.rotLerp(доля, а.поворот(), б.поворот()));
        п.актёр.setYBodyRot(Mth.rotLerp(доля, а.тело(), б.тело()));
        п.актёр.setYHeadRot(Mth.rotLerp(доля, а.голова(), б.голова()));
        п.актёр.setXRot(Mth.lerp(доля, а.наклон(), б.наклон()));
        п.актёр.setDeltaMovement(Vec3.ZERO);
    }

    private static void вокруг(Replay.Показ п) {
        Set<Integer> есть = new HashSet<>();

        for (Replay.Злой з : п.запись.злые.getOrDefault(п.тик(), List.of())) {
            Mob кукла = п.куклы.get(з.id());
            if (кукла == null || кукла.isRemoved()) {
                кукла = завестиКуклу(п, з);
            }

            if (кукла != null) {
                есть.add(з.id());
                кукла.setPos(з.x(), з.y(), з.z());
                кукла.setYRot(з.поворот());
                кукла.setYBodyRot(з.тело());
                кукла.setYHeadRot(з.голова());
                кукла.setDeltaMovement(Vec3.ZERO);
            }
        }

        п.куклы.entrySet().removeIf(е -> {
            if (есть.contains(е.getKey())) {
                return false;
            }

            е.getValue().discard();
            return true;
        });
        Replay.Игрок ты = п.запись.ты.get(п.тик());
        if (ты != null) {
            if (п.ты == null || п.ты.isRemoved()) {
                ArmorStand стойка = EntityType.ARMOR_STAND.create(п.мир);
                if (стойка == null) {
                    return;
                }

                стойка.addTag("mcfriend_povtor");
                стойка.setNoGravity(true);
                стойка.setInvulnerable(true);
                стойка.moveTo(ты.x(), ты.y(), ты.z(), ты.поворот(), 0.0F);
                п.ты = стойка;
                п.мир.addFreshEntity(стойка);
            }

            п.ты.setPos(ты.x(), ты.y(), ты.z());
            п.ты.setYRot(ты.поворот());
            п.ты.setCustomName(п.надписи ? Component.literal(ты.наблюдатель() ? "ТЫ (наблюдатель)" : "ТЫ") : null);
            п.ты.setCustomNameVisible(п.надписи);
        }
    }

    private static Mob завестиКуклу(Replay.Показ п, Replay.Злой з) {
        if (EntityType.byString(з.тип()).map(т -> т.create(п.мир)).orElse(null) instanceof Mob кукла) {
            кукла.addTag("mcfriend_povtor");
            кукла.setNoAi(true);
            кукла.setNoGravity(true);
            кукла.setInvulnerable(true);
            кукла.setSilent(true);
            кукла.setBaby(з.ребёнок());
            кукла.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(з.рука()))));
            кукла.moveTo(з.x(), з.y(), з.z(), з.поворот(), 0.0F);
            п.куклы.put(з.id(), кукла);
            п.мир.addFreshEntity(кукла);
            return кукла;
        } else {
            return null;
        }
    }

    private static void применитьДо(Replay.Показ п, int тик, boolean живьём) {
        List<Replay.Блок> блоки = п.запись.блоки;

        while (п.применено < блоки.size() && блоки.get(п.применено).тик() <= тик) {
            Replay.Блок б = блоки.get(п.применено++);
            п.мир.setBlock(б.где(), б.стало(), 50);
            if (живьём) {
                эффект(п.мир, б);
            }
        }

        while (п.применено > 0 && блоки.get(п.применено - 1).тик() > тик) {
            Replay.Блок б = блоки.get(--п.применено);
            п.мир.setBlock(б.где(), б.было(), 50);
        }
    }

    private static boolean пусто(BlockState блок) {
        return блок.isAir() || блок.getBlock() instanceof LiquidBlock;
    }

    private static void эффект(ServerLevel мир, Replay.Блок б) {
        if (!пусто(б.было()) && пусто(б.стало())) {
            мир.levelEvent(2001, б.где(), Block.getId(б.было()));
        } else if (пусто(б.было()) && !пусто(б.стало())) {
            SoundType звук = б.стало().getSoundType();
            мир.playSound((Player)null, б.где(), звук.getPlaceSound(), SoundSource.BLOCKS, (звук.getVolume() + 1.0F) / 2.0F, звук.getPitch() * 0.8F);
        }
    }

    private static void рука(Replay.Показ п, boolean всегда) {
        Entry<Integer, String> было = п.запись.руки.floorEntry(п.тик());
        String надо = было == null ? "minecraft:air" : было.getValue();
        String сейчас = BuiltInRegistries.ITEM.getKey(п.актёр.getMainHandItem().getItem()).toString();
        if (всегда || !сейчас.equals(надо)) {
            п.актёр.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(надо))));
        }
    }

    private static DamageSource удар(Entity кому, String чем) {
        DamageSources источники = кому.damageSources();

        return switch (чем) {
            case "drown" -> источники.drown();
            case "inWall" -> источники.inWall();
            case "lava" -> источники.lava();
            case "inFire" -> источники.inFire();
            case "onFire" -> источники.onFire();
            case "fall" -> источники.fall();
            default -> источники.generic();
        };
    }

    private static void перейти(Replay.Показ п, int тик) {
        п.позиция = Mth.clamp(тик - п.запись.первый, 0, п.всего());
        п.сказалКонец = false;
        if (п.умер && п.актёр != null) {
            п.актёр.discard();
            п.актёр = null;
        }

        if (п.актёр != null) {
            применитьДо(п, п.тик(), false);
            рука(п, true);
            поставить(п);
        }

        п.показан = п.тик();
    }

    private static void надписи(Replay.Показ п) {
        Replay.Кадр к = п.кадр();
        int пузыри = Mth.clamp((int)Math.ceil(к.воздух() / 30.0), 0, 10);
        Entry<Integer, String> дело = п.запись.дела.floorEntry(п.тик());
        String надпись = (дело == null ? "" : дело.getValue() + " · ") + ход(п, к) + " · воздух " + пузыри + "/10 · хп " + Math.round(к.хп());
        if (п.надписи) {
            if (!надпись.equals(п.надпись)) {
                п.актёр.setCustomName(Component.literal(надпись));
            }

            п.актёр.setCustomNameVisible(true);
            п.надпись = надпись;
        } else if (!п.надпись.isEmpty()) {
            п.актёр.setCustomName(null);
            п.актёр.setCustomNameVisible(false);
            п.надпись = "";
        }

        ServerPlayer кто = игрок(п);
        if (кто != null) {
            if (п.тики % 4L == 0L) {
                кто.displayClientMessage(
                    Component.literal(
                        String.format(
                            Locale.ROOT,
                            "повтор %d · %.1f с из %.1f · ×%s%s · %s",
                            п.запись.номер,
                            п.позиция / 20.0,
                            п.всего() / 20.0,
                            скорость(п.скорость),
                            п.пауза ? " · пауза" : "",
                            надпись
                        )
                    ),
                    true
                );
            }

            if (п.тики % 10L == 0L) {
                линия(п, кто, к);
            }
        }
    }

    private static void линия(Replay.Показ п, ServerPlayer кто, Replay.Кадр к) {
        Entry<Integer, Replay.Путь> e = п.запись.пути.floorEntry(п.тик());
        List<BlockPos> шаги = new ArrayList<>();
        List<Integer> виды = new ArrayList<>();
        int шаг = -1;
        if (п.надписи && e != null && !e.getValue().куда().isEmpty()) {
            Replay.Путь путь = e.getValue();
            шаги.add(п.актёр.blockPosition());
            шаги.addAll(путь.куда());

            for (String вид : путь.виды()) {
                int номер = 0;

                try {
                    номер = Move.Kind.valueOf(вид).ordinal();
                } catch (IllegalArgumentException var12) {
                }

                виды.add(номер);
            }

            шаг = Math.max(0, к.шаг());
        }

        ServerPlayNetworking.send(кто, new RouteReport(п.актёр.getId(), шаги, виды, шаг, п.надписи ? п.запись.цель : null, 3));
        if (п.надписи) {
            for (int h = 0; h < 4; h++) {
                п.мир
                    .sendParticles(
                        кто,
                        new DustParticleOptions(new Vector3f(0.6F, 0.3F, 1.0F), 2.0F),
                        true,
                        п.запись.цель.getX() + 0.5,
                        п.запись.цель.getY() + 0.5 + h,
                        п.запись.цель.getZ() + 0.5,
                        2,
                        0.1,
                        0.1,
                        0.1,
                        0.0
                    );
            }
        }
    }

    private static String ход(Replay.Показ п, Replay.Кадр к) {
        Entry<Integer, Replay.Путь> путь = п.запись.пути.floorEntry(п.тик());
        String ход = путь != null && к.шаг() < путь.getValue().виды().size() ? словом(путь.getValue().виды().get(к.шаг())) : "стоит";
        return к.флаги().contains("d") ? ход + " · думает" : ход;
    }

    private static String словом(String вид) {
        return switch (вид) {
            case "WALK" -> "шаг";
            case "DIAGONAL" -> "наискось";
            case "ASCEND" -> "вверх";
            case "DESCEND" -> "вниз";
            case "JUMP" -> "прыжок";
            case "DROP" -> "сход";
            case "DIG" -> "копает";
            case "DOOR" -> "дверь";
            case "SWIM" -> "плывёт";
            case "LADDER" -> "лестница";
            case "BRIDGE" -> "мост";
            case "PILLAR" -> "столб";
            default -> вид;
        };
    }

    private static String скорость(double скорость) {
        return скорость == Math.rint(скорость) ? String.valueOf((int)скорость) : String.format(Locale.ROOT, "%.2f", скорость).replaceAll("0+$", "");
    }

    private static ServerPlayer игрок(Replay.Показ п) {
        return п.кто == null ? null : п.мир.getServer().getPlayerList().getPlayer(п.кто);
    }

    private static void сказать(Replay.Показ п, String текст) {
        ServerPlayer кто = игрок(п);
        if (кто != null) {
            кто.sendSystemMessage(Component.literal(текст));
        }
    }

    public static void register() {
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            CommandRegistrationCallback.EVENT
                .register(
                    (dispatcher, registry, environment) -> dispatcher.register(
                        Commands.literal("повтор")
                            .requires(кто -> кто.hasPermission(2))
                            .executes(c -> список(c.getSource()))
                            .then(
                                Commands.argument("номер", IntegerArgumentType.integer(1))
                                    .executes(c -> пуск(c.getSource(), IntegerArgumentType.getInteger(c, "номер")))
                            )
                            .then(Commands.literal("пауза").executes(c -> сПоказом(c.getSource(), п -> {
                                п.пауза = !п.пауза;
                                return п.пауза ? "Пауза. Ещё раз /повтор пауза — дальше." : "Дальше.";
                            })))
                            .then(
                                Commands.literal("скорость")
                                    .then(Commands.argument("во_сколько", DoubleArgumentType.doubleArg(0.05, 4.0)).executes(c -> сПоказом(c.getSource(), п -> {
                                        п.скорость = DoubleArgumentType.getDouble(c, "во_сколько");
                                        return "Скорость ×" + скорость(п.скорость) + ".";
                                    })))
                            )
                            .then(Commands.literal("беда").executes(c -> сПоказом(c.getSource(), п -> {
                                перейти(п, п.запись.последний() - 400);
                                п.пауза = false;
                                return "За 20 секунд до конца записи.";
                            })))
                            .then(
                                Commands.literal("тик")
                                    .then(Commands.argument("n", IntegerArgumentType.integer(0)).executes(c -> сПоказом(c.getSource(), п -> {
                                        перейти(п, IntegerArgumentType.getInteger(c, "n"));
                                        return "Тик " + п.тик() + " из " + п.запись.последний() + ".";
                                    })))
                            )
                            .then(Commands.literal("надписи").executes(c -> сПоказом(c.getSource(), п -> {
                                п.надписи = !п.надписи;
                                return п.надписи ? "Надписи и путь включены." : "Надписи и путь выключены — можно снимать.";
                            })))
                            .then(Commands.literal("стоп").executes(c -> {
                                boolean был = идёт != null;
                                стоп();
                                c.getSource().sendSuccess(() -> Component.literal(был ? "Повтор убран, блоки вернул как было." : "Повтора нет."), false);
                                return 1;
                            }))
                    )
                );
            ServerTickEvents.END_SERVER_TICK.register(Replay::тик);
            ServerLifecycleEvents.SERVER_STOPPING.register(сервер -> стоп());
            ServerEntityEvents.ENTITY_LOAD
                .register(
                    (сущность, мир) -> {
                        Replay.Показ п = идёт;
                        if (сущность.getTags().contains("mcfriend_povtor")
                            && (п == null || п.актёр != сущность && п.ты != сущность && !п.куклы.containsValue(сущность))) {
                            сущность.discard();
                        }
                    }
                );
        }
    }

    private static int пуск(CommandSourceStack кто, int номер) {
        String ответ = начать(кто.getServer().overworld(), номер, кто.getPlayer());
        кто.sendSuccess(() -> Component.literal(ответ), false);
        return 1;
    }

    private static int сПоказом(CommandSourceStack кто, Function<Replay.Показ, String> что) {
        Replay.Показ п = идёт;
        if (п == null) {
            кто.sendFailure(Component.literal("Повтора нет. Начать: /повтор <номер>."));
            return 0;
        } else {
            String ответ = что.apply(п);
            кто.sendSuccess(() -> Component.literal(ответ), false);
            return 1;
        }
    }

    private static int список(CommandSourceStack кто) {
        TreeMap<Integer, String> всё = new TreeMap<>();

        try (DirectoryStream<Path> файлы = Files.newDirectoryStream(ПАПКА, "поход-*.txt")) {
            for (Path файл : файлы) {
                String имя = файл.getFileName().toString();
                int номер = Integer.parseInt(имя.substring("поход-".length(), имя.length() - ".txt".length()));
                String итог = "не дописан";

                for (String строка : Files.readAllLines(файл, StandardCharsets.UTF_8)) {
                    if (строка.startsWith("итог ")) {
                        String[] ч = строка.split(" ");
                        итог = ч[1].replace('_', ' ')
                            + ("-".equals(ч[2]) ? "" : " (" + ч[2].replace('_', ' ') + ")")
                            + String.format(Locale.ROOT, ", %.0f с", Integer.parseInt(ч[3]) / 20.0);
                    }
                }

                всё.put(номер, итог);
            }
        } catch (IOException | RuntimeException беда) {
            кто.sendFailure(Component.literal("Записи не читаются: " + ПАПКА + " — " + беда.getMessage()));
            return 0;
        }

        if (всё.isEmpty()) {
            кто.sendFailure(Component.literal("Записей нет в " + ПАПКА + ". Прогони походы на стенде."));
            return 0;
        }

        StringBuilder текст = new StringBuilder("Записи походов:");

        for (Entry<Integer, String> одна : всё.entrySet()) {
            текст.append("\n  ").append(одна.getKey()).append(" — ").append(одна.getValue());
        }

        текст.append("\nПоказать: /повтор <номер>.");
        кто.sendSuccess(() -> Component.literal(текст.toString()), false);
        return 1;
    }

    private record Блок(int тик, BlockPos где, BlockState было, BlockState стало) {
    }

    private static final class Запись {
        int номер;
        long сид = Long.MIN_VALUE;
        BlockPos цель = BlockPos.ZERO;
        String итог = "?";
        String почему = "-";
        int первый = -1;
        int плохих;
        final List<Replay.Кадр> кадры = new ArrayList<>();
        final List<Replay.Блок> блоки = new ArrayList<>();
        final TreeMap<Integer, Replay.Путь> пути = new TreeMap<>();
        final TreeMap<Integer, String> руки = new TreeMap<>();
        final Set<Integer> взмахи = new HashSet<>();
        final TreeMap<Integer, String> удары = new TreeMap<>();
        final Map<Integer, List<Replay.Злой>> злые = new HashMap<>();
        final Map<Integer, Replay.Игрок> ты = new HashMap<>();
        final TreeMap<Integer, String> дела = new TreeMap<>();
        final Map<Integer, String> слова = new HashMap<>();

        int последний() {
            return this.первый + this.кадры.size() - 1;
        }
    }

    private record Злой(int id, String тип, double x, double y, double z, float поворот, float тело, float голова, boolean ребёнок, String рука) {
    }

    private record Игрок(double x, double y, double z, float поворот, boolean наблюдатель) {
    }

    private record Кадр(double x, double y, double z, float поворот, float тело, float голова, float наклон, float хп, int воздух, String флаги, int шаг) {
    }

    private record Клетка(BlockPos где, BlockState как) {
    }

    private static final class Показ {
        final Replay.Запись запись;
        final ServerLevel мир;
        final UUID кто;
        WalkerEntity актёр;
        final Map<Integer, Mob> куклы = new HashMap<>();
        ArmorStand ты;
        double позиция;
        int применено;
        final List<Replay.Клетка> стояло = new ArrayList<>();
        int показан;
        double скорость = 1.0;
        boolean пауза;
        boolean надписи = true;
        boolean умер;
        boolean сказалКонец;
        String надпись = "";
        long тики;

        Показ(Replay.Запись запись, ServerLevel мир, UUID кто) {
            this.запись = запись;
            this.мир = мир;
            this.кто = кто;
            this.показан = запись.первый;
        }

        int тик() {
            return this.запись.первый + (int)Math.floor(this.позиция);
        }

        int всего() {
            return this.запись.кадры.size() - 1;
        }

        Replay.Кадр кадр() {
            return this.запись.кадры.get(Mth.clamp((int)Math.floor(this.позиция), 0, this.всего()));
        }
    }

    private record Путь(List<BlockPos> куда, List<String> виды) {
    }
}
