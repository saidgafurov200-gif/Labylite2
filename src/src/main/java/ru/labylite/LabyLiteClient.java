package ru.labylite;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
    private static KeyMapping menuKey, editorKey, fullbrightKey, hudKey;
    private boolean sprintForced, nvAdded;

    @Override
    public void onInitializeClient() {
        Config.load();
        Widgets.init();

        menuKey = reg("key.labylite.menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        editorKey = reg("key.labylite.editor", GLFW.GLFW_KEY_UNKNOWN);
        fullbrightKey = reg("key.labylite.fullbright", GLFW.GLFW_KEY_UNKNOWN);
        hudKey = reg("key.labylite.hud", GLFW.GLFW_KEY_UNKNOWN);

        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("labylite", "hud"),
                (graphics, delta) -> HudRenderer.render(graphics));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private static KeyMapping reg(String name, int key) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping(name, InputConstants.Type.KEYSYM, key, KeyMapping.Category.MISC));
    }

    private void tick(Minecraft mc) {
        Stats.tick(mc);

        while (menuKey.consumeClick()) mc.gui.setScreen(new SettingsScreen(mc.gui.screen()));
        while (editorKey.consumeClick()) mc.gui.setScreen(new HudEditorScreen(mc.gui.screen()));
        while (fullbrightKey.consumeClick()) { Config.I.fullbright = !Config.I.fullbright; Config.save(); }
        while (hudKey.consumeClick()) { Config.I.hud = !Config.I.hud; Config.save(); }

        // новое главное меню
        if (Config.I.customMenu && mc.gui.screen() != null && mc.gui.screen().getClass() == TitleScreen.class) {
            mc.gui.setScreen(new LabyTitleScreen());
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
