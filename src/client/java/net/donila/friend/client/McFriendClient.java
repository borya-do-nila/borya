package net.donila.friend.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import net.donila.friend.client.okno.ОкноБориКлиент;
import net.donila.friend.client.skills.SkillsScreen;
import net.donila.friend.client.wheel.WheelScreen;
import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.ChiselMode;
import net.donila.friend.debug.HoldKeys;
import net.donila.friend.debug.PathReport;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.TraceMode;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.face.Peepers;
import net.donila.friend.home.BoryaBeds;
import net.donila.friend.home.HomeZones;
import net.donila.friend.home.PlacedMarks;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.ОкноШахты;
import net.donila.friend.task.ВерстакПоказ;
import net.donila.friend.wheel.WheelAsk;
import net.donila.friend.wheel.WheelShow;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;

@Environment(EnvType.CLIENT)
public class McFriendClient implements ClientModInitializer {
    private static KeyMapping toggleEyes;
    private static KeyMapping togglePaths;
    private static KeyMapping toggleRoute;
    private static KeyMapping togglePlaced;
    private static KeyMapping openSkills;
    private static KeyMapping openWheel;
    private static KeyMapping openMark;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.FRIEND, FriendRenderer::new);
        EntityRendererRegistry.register(ModEntities.WALKER, WalkerRenderer::new);
        EntityRendererRegistry.register(ModEntities.BORYA, BoryaRenderer::new);
        MenuScreens.register(BoryaBag.ТИП, BoryaBagScreen::new);
        EntityRendererRegistry.register(Peepers.PEEPER, PeeperRenderer::new);
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            toggleEyes = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mcfriend.toggle_eyes", Type.KEYSYM, 295, "category.mcfriend"));
            togglePaths = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mcfriend.toggle_paths", Type.KEYSYM, 296, "category.mcfriend"));
            toggleRoute = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mcfriend.toggle_route", Type.KEYSYM, 297, "category.mcfriend"));
            togglePlaced = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mcfriend.toggle_placed", Type.KEYSYM, 298, "category.mcfriend"));
        }

        openSkills = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mcfriend.skills", Type.KEYSYM, 75, "category.mcfriend"));
        SkillsScreen.клавиша = openSkills;
        openWheel = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mcfriend.wheel", Type.KEYSYM, 82, "category.mcfriend"));
        WheelScreen.клавиша = openWheel;
        ПроверкаКлиент.register();
        openMark = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mcfriend.mark", Type.KEYSYM, 66, "category.mcfriend"));
        ОкноБориКлиент.register();
        ClientPlayNetworking.registerGlobalReceiver(ОкноШахты.TYPE, (payload, context) -> context.client().execute(() -> SkillsScreen.шахтуСразу = true));
        ClientPlayNetworking.registerGlobalReceiver(WheelShow.TYPE, (payload, context) -> context.client().execute(() -> {
            if (context.client().screen == null) {
                context.client().setScreen(new WheelScreen(payload));
            }
        }));
        ClientPlayNetworking.registerGlobalReceiver(PathReport.TYPE, (payload, context) -> PathDebugRenderer.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(RouteReport.TYPE, (payload, context) -> RouteDebugRenderer.accept(payload));
        ClientPlayNetworking.registerGlobalReceiver(ChiselMode.TYPE, (payload, context) -> context.client().execute(() -> ChiselRenderer.showing(payload.on())));
        ClientPlayNetworking.registerGlobalReceiver(
            TraceMode.TYPE, (payload, context) -> context.client().execute(() -> Tracer.set(context.client(), payload.on()))
        );
        ClientPlayNetworking.registerGlobalReceiver(BoxReport.TYPE, (payload, context) -> context.client().execute(() -> BoxRenderer.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(PlacedMarks.TYPE, (payload, context) -> context.client().execute(() -> PlacedRenderer.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(BoryaBeds.TYPE, (payload, context) -> context.client().execute(() -> BedPawRenderer.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(
            ВерстакПоказ.TYPE, (payload, context) -> context.client().execute(() -> ВерстакПризрак.показ(payload.on(), payload.печка()))
        );
        ClientPlayNetworking.registerGlobalReceiver(HomeZones.TYPE, (payload, context) -> context.client().execute(() -> PlacedRenderer.accept(payload)));
        ClientPlayNetworking.registerGlobalReceiver(HoldKeys.TYPE, (payload, context) -> {
            Minecraft client = Minecraft.getInstance();
            client.options.keyUp.setDown(payload.forward());
            client.options.keySprint.setDown(payload.sprint());
            client.options.keyJump.setDown(payload.jump());
            if (client.player != null) {
                client.player.setSprinting(payload.sprint());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            PathDebugRenderer.forget();
            RouteDebugRenderer.forget();
            BoxRenderer.forget();
            PlacedRenderer.forget();
            BedPawRenderer.forget();
            ВерстакПризрак.forget();
            client.options.keyUp.setDown(false);
            client.options.keySprint.setDown(false);
            client.options.keyJump.setDown(false);
        });
        ClientTickEvents.END_CLIENT_TICK.register(Bubbles::слушать);
        ClientTickEvents.END_CLIENT_TICK.register(МирЗагруженКлиент::тик);
        КамераПовтора.init();
        HudRenderCallback.EVENT.register((холст, доля) -> BubbleHud.draw(холст));
        ClientTickEvents.END_CLIENT_TICK
            .register(
                client -> {
                    WalkerWatch.tick(client);
                    Tracer.tick(client);
                    boolean можно = SkillsScreen.можноОткрыть(client);

                    while (openSkills.consumeClick()) {
                        if (можно && client.screen == null) {
                            client.setScreen(new SkillsScreen());
                        }
                    }

                    if (client.screen == null && client.player != null) {
                        MineProgress.вИгре();
                    }

                    if (SkillsScreen.шахтуСразу && client.player != null) {
                        if (client.screen == null) {
                            client.setScreen(new SkillsScreen());
                        } else if (client.screen instanceof SkillsScreen главный) {
                            главный.шахтуЕслиМожно();
                        }
                    }

                    while (openMark.consumeClick()) {
                        if (client.screen == null && client.player != null) {
                            MarkScreen.открыть(client);
                        }
                    }

                    boolean колесоМожно = WheelScreen.можноОткрыть(client);

                    while (openWheel.consumeClick()) {
                        if (колесоМожно && client.screen == null && client.player != null) {
                            long смотрю = client.hitResult instanceof BlockHitResult блок && блок.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                                ? блок.getBlockPos().asLong()
                                : Long.MIN_VALUE;
                            ClientPlayNetworking.send(new WheelAsk(смотрю));
                        }
                    }

                    while (togglePlaced != null && togglePlaced.consumeClick()) {
                        int режим = PlacedRenderer.toggle();
                        if (client.player != null) {
                            client.player.displayClientMessage(Component.literal(switch (режим) {
                                case 1 -> "[дом] поставленное игроком";
                                case 2 -> "[дом] примерная зона";
                                default -> "[дом] скрыто";
                            }), true);
                        }
                    }

                    PlacedRenderer.tick(client);

                    while (toggleRoute != null && toggleRoute.consumeClick()) {
                        int mode = RouteDebugRenderer.cycle();
                        FaceLayer.lasers(mode != 0);
                        if (client.player != null) {
                            client.player.displayClientMessage(Component.literal(switch (mode) {
                                case 1 -> "[маршрут] плитки";
                                case 2 -> "[маршрут] плитки с номерами";
                                default -> "[маршрут] выключено";
                            }), true);
                        }
                    }

                    while (togglePaths != null && togglePaths.consumeClick()) {
                        PathDebugRenderer.toggle();
                        if (client.player != null) {
                            client.player
                                .displayClientMessage(
                                    Component.literal(PathDebugRenderer.isEnabled() ? "[маршруты] показ включён" : "[маршруты] показ выключен"), true
                                );
                        }
                    }

                    while (toggleEyes != null && toggleEyes.consumeClick()) {
                        EyesDebugRenderer.toggle();
                        if (client.player != null) {
                            client.player
                                .displayClientMessage(
                                    Component.literal(EyesDebugRenderer.isEnabled() ? "[глаза] показ фильтров включён" : "[глаза] показ фильтров выключен"),
                                    true
                                );
                        }
                    }
                }
            );
        WorldRenderEvents.AFTER_ENTITIES.register(FrameMeter::frame);
        WorldRenderEvents.AFTER_ENTITIES.register(ChiselRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(EyesDebugRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(PathDebugRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(BoxRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(RouteDebugRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(PlacedRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(BedPawRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(ВерстакПризрак::render);
    }
}
