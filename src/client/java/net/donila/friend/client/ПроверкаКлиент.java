package net.donila.friend.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import java.io.IOException;
import java.util.function.Function;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Проверка;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess;

@Environment(EnvType.CLIENT)
public final class ПроверкаКлиент {
    private static KeyMapping клавиша;
    private static int вошёлТиков = -1;
    private static final int ДАТЬ_ПРОГРУЗИТЬСЯ = 40;
    private static boolean удалитьУход;
    private static int удалитьЧерез;

    private ПроверкаКлиент() {
    }

    public static void register() {
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            клавиша = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.mcfriend.check", Type.KEYSYM, 79, "category.mcfriend"));
            ClientTickEvents.END_CLIENT_TICK.register(ПроверкаКлиент::тик);
            ScreenEvents.AFTER_INIT.register((игра, экран, ширина, высота) -> {
                if (экран instanceof TitleScreen) {
                    ScreenKeyboardEvents.afterKeyPress(экран).register((э, код, скан, моды) -> {
                        if (клавиша.matches(код, скан) && игра.screen == э) {
                            if (Screen.hasControlDown() && Screen.hasShiftDown()) {
                                открытьУход(игра);
                            } else {
                                открыть(игра);
                            }
                        }
                    });
                }
            });
        }
    }

    private static void тик(Minecraft игра) {
        IntegratedServer идёт = игра.getSingleplayerServer();
        if (идёт != null && Проверка.мусорный(идёт)) {
            удалитьУход = true;
        }

        if (удалитьУход && идёт == null && игра.screen instanceof TitleScreen && --удалитьЧерез <= 0) {
            удалитьЧерез = 20;
            удалитьУход = !удалитьМирУхода(игра);
        }

        while (клавиша.consumeClick()) {
            if (игра.screen == null && игра.player != null) {
                поставить(игра, Screen.hasShiftDown());
            }
        }

        if (вошёлТиков >= 0 && игра.player != null && игра.screen == null && ++вошёлТиков >= 40) {
            вошёлТиков = -1;
            поставить(игра, false);
        }
    }

    private static void поставить(Minecraft игра, boolean дальше) {
        IntegratedServer сервер = игра.getSingleplayerServer();
        if (сервер != null) {
            сервер.execute(() -> Проверка.клавиша(сервер, дальше));
        }
    }

    private static void открытьУход(Minecraft игра) {
        if (удалитьМирУхода(игра)) {
            вошёлТиков = 0;
            LevelSettings настройки = new LevelSettings(
                "Боря: проверка ухода", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT
            );
            Function<RegistryAccess, WorldDimensions> измерения = WorldPresets::createNormalWorldDimensions;
            игра.createWorldOpenFlows()
                .createFreshLevel("borya-uhod-proverka", настройки, new WorldOptions(20261031L, true, false), измерения, new TitleScreen());
        }
    }

    private static boolean удалитьМирУхода(Minecraft игра) {
        if (!игра.getLevelSource().levelExists("borya-uhod-proverka")) {
            return true;
        }

        try (LevelStorageAccess доступ = игра.getLevelSource().createAccess("borya-uhod-proverka")) {
            доступ.deleteLevel();
            McFriend.LOGGER.info("ПРОВЕРКА | мусорный мир «{}» удалён", "Боря: проверка ухода");
            return true;
        } catch (IOException | RuntimeException беда) {
            McFriend.LOGGER.warn("ПРОВЕРКА | мусорный мир «{}» не удалил: {}", "Боря: проверка ухода", беда.toString());
            return false;
        }
    }

    private static void открыть(Minecraft игра) {
        вошёлТиков = 0;
        if (игра.getLevelSource().levelExists("Проверка")) {
            игра.createWorldOpenFlows().openWorld("Проверка", () -> игра.setScreen(new TitleScreen()));
        } else {
            LevelSettings настройки = new LevelSettings(
                "Проверка", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT
            );
            Function<RegistryAccess, WorldDimensions> измерения = WorldPresets::createNormalWorldDimensions;
            игра.createWorldOpenFlows().createFreshLevel("Проверка", настройки, new WorldOptions(20261031L, true, false), измерения, new TitleScreen());
        }
    }
}
