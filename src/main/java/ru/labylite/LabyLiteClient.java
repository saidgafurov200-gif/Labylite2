package ru.labylite;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.lwjgl.glfw.GLFW;
import ru.labylite.ui.HudEditorScreen;
import ru.labylite.ui.LabyTitleScreen;
import ru.labylite.ui.SettingsScreen;
import ru.labylite.widgets.Widgets;

public class LabyLiteClient implements ClientModInitializer {
    private static KeyMapping menuKey, editorKey, fullbrightKey, hudKey, zoomKey;
    private boolean sprintForced, nvAdded, zooming;
    private int savedFov = 70;

    @Override
    public void onInitializeClient() {
        Config.load();
        Widgets.init();

        menuKey = reg("key.labylite.menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        editorKey = reg("key.labylite.editor", GLFW.GLFW_KEY_UNKNOWN);
        fullbrightKey = reg("key.labylite.fullbright", GLFW.GLFW_KEY_UNKNOWN);
        hudKey = reg("key.labylite.hud", GLFW.GLFW_KEY_UNKNOWN);
        zoomKey = reg("key.labylite.zoom", GLFW.GLFW_KEY_C);

        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("labylite", "hud"),
                (graphics, delta) -> HudRenderer.render(graphics));

        // счётчик комбо: считаем только удары в клиентском мире (не на встроенном сервере)
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world == Minecraft.getInstance().level) Stats.hit();
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private static KeyMapping reg(String name, int key) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping(name, InputConstants.Type.KEYSYM, key, KeyMapping.Category.MISC));
    }

    private void tick(Minecraft mc) {
        Stats.tick(mc);

        // запоминаем последний сервер для кнопки быстрого входа
        var cur = mc.getCurrentServer();
        if (cur != null && cur.ip != null && !cur.ip.equals(Config.I.lastIp)) {
            Config.I.lastName = cur.name == null ? cur.ip : cur.name;
            Config.I.lastIp = cur.ip;
            Config.save();
        }

        while (menuKey.consumeClick()) mc.gui.setScreen(new SettingsScreen(mc.gui.screen()));
        while (editorKey.consumeClick()) mc.gui.setScreen(new HudEditorScreen(mc.gui.screen()));
        while (fullbrightKey.consumeClick()) { Config.I.fullbright = !Config.I.fullbright; Config.save(); }
        while (hudKey.consumeClick()) { Config.I.hud = !Config.I.hud; Config.save(); }

        // новое главное меню
        if (Config.I.customMenu && mc.gui.screen() != null && mc.gui.screen().getClass() == TitleScreen.class) {
            mc.gui.setScreen(new LabyTitleScreen());
        }

        // зум: на время удержания клавиши ставим минимальный FOV, потом возвращаем
        if (Config.I.zoom && zoomKey.isDown() && mc.gui.screen() == null) {
            if (!zooming) { savedFov = mc.options.fov().get(); zooming = true; }
            mc.options.fov().set(30);
        } else if (zooming) {
            mc.options.fov().set(savedFov);
            zooming = false;
        }

        if (mc.player == null) { sprintForced = false; nvAdded = false; return; }

        // авто-спринт: зажимаем клавишу спринта пока идём вперёд
        if (Config.I.toggleSprint) {
            if (mc.options.keyUp.isDown()) {
                mc.options.keySprint.setDown(true);
                sprintForced = true;
            } else if (sprintForced) {
                mc.options.keySprint.setDown(false);
                sprintForced = false;
            }
        } else if (sprintForced) {
            mc.options.keySprint.setDown(false);
            sprintForced = false;
        }

        // фуллбрайт через клиентский эффект ночного зрения
        if (Config.I.fullbright) {
            if (!mc.player.hasEffect(MobEffects.NIGHT_VISION)) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100000, 0, false, false, false));
                nvAdded = true;
            }
        } else if (nvAdded) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
            nvAdded = false;
        }
    }
}
