package net.donila.friend;

import java.util.Comparator;
import net.donila.friend.debug.BoryaCommand;
import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.ChiselMode;
import net.donila.friend.debug.ChiselTest;
import net.donila.friend.debug.HoldKeys;
import net.donila.friend.debug.HomePlots;
import net.donila.friend.debug.JumpTest;
import net.donila.friend.debug.Panel;
import net.donila.friend.debug.PathReport;
import net.donila.friend.debug.PlayerTrace;
import net.donila.friend.debug.Replay;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.SkillsCommand;
import net.donila.friend.debug.SkillsPanel;
import net.donila.friend.debug.SpeedTest;
import net.donila.friend.debug.TickMeter;
import net.donila.friend.debug.TraceMode;
import net.donila.friend.debug.VillagerInBed;
import net.donila.friend.debug.WeatherPanel;
import net.donila.friend.debug.ЛогБеты;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.OwnLoading;
import net.donila.friend.entity.ЗлыеВокругБори;
import net.donila.friend.entity.Появление;
import net.donila.friend.face.Peepers;
import net.donila.friend.home.BoryaBedSync;
import net.donila.friend.home.BoryaBeds;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeZones;
import net.donila.friend.home.Placed;
import net.donila.friend.home.PlacedAsk;
import net.donila.friend.home.PlacedMarks;
import net.donila.friend.home.Presence;
import net.donila.friend.item.ModItems;
import net.donila.friend.mind.Settings;
import net.donila.friend.mind.Transcript;
import net.donila.friend.okno.ОкноБориСервер;
import net.donila.friend.place.Watch;
import net.donila.friend.place.ЦелитсяВБорю;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.skills.ОкноШахты;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Sounds;
import net.donila.friend.talk.Talk;
import net.donila.friend.talk.TalkCommand;
import net.donila.friend.talk.TalkPanel;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.ВерстакПоказ;
import net.donila.friend.task.ДелаетВещи;
import net.donila.friend.task.ДругойМир;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.Печка;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Постройки;
import net.donila.friend.task.Уход;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelAsk;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.donila.friend.wood.Chops;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class McFriend implements ModInitializer {
    public static final String MOD_ID = "mcfriend";
    public static final Logger LOGGER = LoggerFactory.getLogger("mcfriend");

    @Override
    public void onInitialize() {
        ModEntities.register();
        BoryaBag.register();
        Peepers.register();
        Sounds.register();
        WeatherPanel.register();
        SkillsPanel.register();
        OwnLoading.register();
        PlayerTrace.register();
        ЛогБеты.подключить();
        Chops.register();
        VillagerInBed.register();
        SkillsCommand.register();
        BoryaCommand.register();
        TalkPanel.start();
        Lines.load();
        PayloadTypeRegistry.playS2C().register(PathReport.TYPE, PathReport.CODEC);
        PayloadTypeRegistry.playS2C().register(RouteReport.TYPE, RouteReport.CODEC);
        PayloadTypeRegistry.playS2C().register(HoldKeys.TYPE, HoldKeys.CODEC);
        PayloadTypeRegistry.playS2C().register(ChiselMode.TYPE, ChiselMode.CODEC);
        PayloadTypeRegistry.playS2C().register(TraceMode.TYPE, TraceMode.CODEC);
        PayloadTypeRegistry.playS2C().register(BoxReport.TYPE, BoxReport.CODEC);
        PayloadTypeRegistry.playS2C().register(ВерстакПоказ.TYPE, ВерстакПоказ.CODEC);
        PayloadTypeRegistry.playC2S().register(PlacedAsk.TYPE, PlacedAsk.CODEC);
        PayloadTypeRegistry.playS2C().register(PlacedMarks.TYPE, PlacedMarks.CODEC);
        PayloadTypeRegistry.playS2C().register(HomeZones.TYPE, HomeZones.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(
            PlacedAsk.TYPE,
            (ask, context) -> context.server()
                .execute(
                    () -> {
                        ServerPlayer игрок = context.player();
                        int радиус = Math.max(8, Math.min(64, ask.radius()));
                        long[] клетки = Placed.of(игрок.serverLevel()).рядом(игрок.blockPosition(), радиус);
                        ServerPlayNetworking.send(игрок, new PlacedMarks(клетки));
                        BoryaEntity боря = игрок.serverLevel()
                            .getEntitiesOfClass(BoryaEntity.class, игрок.getBoundingBox().inflate(64.0))
                            .stream()
                            .min(Comparator.comparingDouble(игрок::distanceToSqr))
                            .orElse(null);
                        ServerPlayNetworking.send(
                            игрок,
                            HomeZones.из(HomeGuess.оценить(игрок.serverLevel(), игрок.blockPosition(), радиус, игрок), боря == null ? null : боря.дом().дом())
                        );
                    }
                )
        );
        ServerTickEvents.START_SERVER_TICK.register(server -> Placed.сброс());
        PayloadTypeRegistry.playC2S().register(WheelAsk.TYPE, WheelAsk.CODEC);
        PayloadTypeRegistry.playC2S().register(WheelPick.TYPE, WheelPick.CODEC);
        PayloadTypeRegistry.playS2C().register(WheelShow.TYPE, WheelShow.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(
            WheelAsk.TYPE, (просьба, context) -> context.server().execute(() -> Wheel.открыть(context.player(), просьба))
        );
        ServerPlayNetworking.registerGlobalReceiver(WheelPick.TYPE, (выбор, context) -> context.server().execute(() -> Wheel.выбрал(context.player(), выбор)));
        ОкноБориСервер.register();
        PayloadTypeRegistry.playS2C().register(BoryaBeds.TYPE, BoryaBeds.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(BoryaBedSync::тик);
        ServerPlayConnectionEvents.DISCONNECT.register((обработчик, сервер) -> BoryaBedSync.забыть(обработчик.getPlayer()));
        UseBlockCallback.EVENT.register((игрок, мир, рука, куда) -> {
            if (!мир.isClientSide && мир instanceof ServerLevel сервер) {
                BlockPos где = куда.getBlockPos();
                BlockState s = сервер.getBlockState(где);
                if (!(s.getBlock() instanceof BedBlock)) {
                    return InteractionResult.PASS;
                }

                BlockPos голова = s.getValue(BedBlock.PART) == BedPart.HEAD ? где : где.relative(s.getValue(BedBlock.FACING));

                for (BoryaEntity боря : сервер.getEntitiesOfClass(BoryaEntity.class, new AABB(голова).inflate(2.0))) {
                    if (Sleep.уступить(боря, голова, игрок)) {
                        return InteractionResult.SUCCESS;
                    }
                }

                return InteractionResult.PASS;
            } else {
                return InteractionResult.PASS;
            }
        });
        UseBlockCallback.EVENT.register(ДелаетВещи::щелчок);
        ServerTickEvents.END_SERVER_TICK.register(Presence::тик);
        ServerTickEvents.END_WORLD_TICK.register(ЗлыеВокругБори::тик);
        ServerTickEvents.START_SERVER_TICK.register(TickMeter::begin);
        TalkCommand.register();
        Fight.register();
        WorldSkills.register();
        Появление.register();
        Уход.register();
        Replay.register();
        HomePlots.register();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Talk.tick(server);
            SpeedTest.tickAll();
            JumpTest.tickAll();
            ModItems.Wand.watchTools(server);
            TickMeter.end(server);
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            ChiselTest.began(player, level, pos);
            return InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
            ChiselTest.broke(player, level, pos, state);
            Печка.сломал(level, player, pos, state);
        });
        ModItems.register();
        Watch.register();
        ЦелитсяВБорю.register();
        ПодЗемлёй.подключить();
        Постройки.подключить();
        ДругойМир.подключить();
        Кирка.подключить();
        PayloadTypeRegistry.playS2C().register(ОкноШахты.TYPE, ОкноШахты.CODEC);
        Transcript.init();
        LOGGER.info("Протокол разговоров: {}", Transcript.file());
        Panel.start(Settings.get().panelOpen);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("mcfriend", path);
    }
}
