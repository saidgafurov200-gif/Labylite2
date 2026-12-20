package ru.labylite;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.lwjgl.glfw.GLFW;
import ru.labylite.ui.HudEditorScreen;
import ru.labylite.ui.LabyInventoryScreen;
import ru.labylite.ui.QuickPanelScreen;
import ru.labylite.ui.WaypointsScreen;
import ru.labylite.ui.LabyTitleScreen;
import ru.labylite.ui.SettingsScreen;
import ru.labylite.widgets.Widgets;

public class LabyLiteClient implements ClientModInitializer {
    private static KeyMapping wpKey, quickKey, menuKey, editorKey, fullbrightKey, hudKey, zoomKey, peekKey;
    public static final KeyMapping[] bindKeys = new KeyMapping[8];
    private long lastBind;
    private boolean sprintForced, nvAdded, zooming, peeking, wasDead;
    private CameraType savedCam = CameraType.FIRST_PERSON;
    private int savedFov = 70;
    private float curFov = 70f;

    @Override
    public void onInitializeClient() {
        Config.load();
        Widgets.init();
        Updater.check();
        DiscordRpc.start();

        wpKey = reg("key.labylite.waypoints", GLFW.GLFW_KEY_J);
        quickKey = reg("key.labylite.quick", GLFW.GLFW_KEY_K);
        menuKey = reg("key.labylite.menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        editorKey = reg("key.labylite.editor", GLFW.GLFW_KEY_UNKNOWN);
        fullbrightKey = reg("key.labylite.fullbright", GLFW.GLFW_KEY_UNKNOWN);
        hudKey = reg("key.labylite.hud", GLFW.GLFW_KEY_UNKNOWN);
        zoomKey = reg("key.labylite.zoom", GLFW.GLFW_KEY_C);
        peekKey = reg("key.labylite.peek", GLFW.GLFW_KEY_V);
        for (int i = 0; i < bindKeys.length; i++) {
            // бинд 1 по умолчанию на X, остальные без клавиши (назначаются в Управлении)
            bindKeys[i] = reg("key.labylite.bind" + (i + 1), i == 0 ? GLFW.GLFW_KEY_X : GLFW.GLFW_KEY_UNKNOWN);
        }

        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("labylite", "hud"),
                (graphics, delta) -> HudRenderer.render(graphics));

        // счётчик комбо: считаем только удары в клиентском мире (не на встроенном сервере)
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world == Minecraft.getInstance().level) Stats.hit();
            return InteractionResult.PASS;
        });

        // метки: "200 20 200" в чате не уходит на сервер, а ставит метку; /wp x y z - то же командой
        ClientSendMessageEvents.ALLOW_CHAT.register(msg -> !Waypoints.handleChat(msg));
        ClientSendMessageEvents.ALLOW_COMMAND.register(cmd -> !(Waypoints.handleCommand(cmd) || Friends.handleCommand(cmd)));

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private static KeyMapping reg(String name, int key) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping(name, InputConstants.Type.KEYSYM, key, KeyMapping.Category.MISC));
    }

    private int tickN;

    private void tick(Minecraft mc) {
        Stats.tick(mc);
        Waypoints.tick(mc);
        TabPing.tick(mc);
        if (tickN++ % 40 == 0) DiscordRpc.refresh(mc);

        // инвентарь с твоей моделью (тянешь мышкой - крутишься)
        if (Config.I.invModel && mc.player != null && mc.gui.screen() != null
                && mc.gui.screen().getClass() == InventoryScreen.class && PlayerPreview.available()) {
            mc.gui.setScreen(new LabyInventoryScreen(mc.player));
        }

        // сообщение о смерти с координатами (только для тебя, в чат)
        boolean dead = mc.player != null && mc.player.isDeadOrDying();
        if (dead && !wasDead && Config.I.deathNotify) {
            Compat.chat("Вы умерли: " + (int) mc.player.getX() + " "
                    + (int) mc.player.getY() + " " + (int) mc.player.getZ());
        }
        if (dead && !wasDead) {
            Stats.deaths++;
            if (Config.I.deathWp) Waypoints.addDeath(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        }
        wasDead = dead;
        Stats.walk(mc);

        // запоминаем последний сервер для кнопки быстрого входа
        var cur = mc.getCurrentServer();
        if (cur != null && cur.ip != null && !cur.ip.equals(Config.I.lastIp)) {
            Config.I.lastName = cur.name == null ? cur.ip : cur.name;
            Config.I.lastIp = cur.ip;
            Config.save();
        }

        while (wpKey.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(new WaypointsScreen(null));
        while (quickKey.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(new QuickPanelScreen(null));
        while (menuKey.consumeClick()) mc.gui.setScreen(new SettingsScreen(mc.gui.screen()));
        while (editorKey.consumeClick()) mc.gui.setScreen(new HudEditorScreen(mc.gui.screen()));
        while (fullbrightKey.consumeClick()) { Config.I.fullbright = !Config.I.fullbright; Config.save(); }
        while (hudKey.consumeClick()) { Config.I.hud = !Config.I.hud; Config.save(); }

        // новое главное меню
        if (Config.I.customMenu && mc.gui.screen() != null && mc.gui.screen().getClass() == TitleScreen.class) {
            mc.gui.setScreen(new LabyTitleScreen());
        }

        // бинды: одно нажатие = одна команда/сообщение, не чаще раза в 0,7 с
        for (int i = 0; i < bindKeys.length; i++) {
            boolean pressed = false;
            while (bindKeys[i].consumeClick()) pressed = true;
            long now = System.currentTimeMillis();
            if (pressed && mc.player != null && now - lastBind > 700 && Config.I.bindCmds != null && i < Config.I.bindCmds.length) {
                String cmd = Config.I.bindCmds[i];
                if (cmd == null || cmd.isBlank()) continue;
                cmd = cmd.trim();
                lastBind = now;
                if (cmd.startsWith("/")) mc.player.connection.sendCommand(cmd.substring(1));
                else mc.player.connection.sendChat(cmd);
            }
        }

        // постоянный FOV: обнуляем штатную настройку "Эффекты поля зрения"
        var fovFx = mc.options.fovEffectScale();
        if (Config.I.constFov) {
            double curFx = fovFx.get();
            if (curFx != 0.0) {
                Config.I.savedFovFx = curFx;
                Config.save();
                fovFx.set(0.0);
            }
        } else if (Config.I.savedFovFx >= 0) {
            fovFx.set(Config.I.savedFovFx);
            Config.I.savedFovFx = -1;
            Config.save();
        }

        // взгляд со стороны: пока держишь клавишу - вид как на F5, отпустил - вернулось
        if (peekKey.isDown() && mc.gui.screen() == null && mc.player != null) {
            if (!peeking) { savedCam = mc.options.getCameraType(); peeking = true; }
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (peeking) {
            mc.options.setCameraType(savedCam);
            peeking = false;
        }

        // без тряски камеры при уроне: используем штатную настройку "Наклон при уроне"
        var tilt = mc.options.damageTiltStrength();
        if (Config.I.noHurtShake) {
            double curTilt = tilt.get();
            if (curTilt != 0.0) {
                Config.I.savedTilt = curTilt;
                Config.save();
                tilt.set(0.0);
            }
        } else if (Config.I.savedTilt >= 0) {
            tilt.set(Config.I.savedTilt);
            Config.I.savedTilt = -1;
            Config.save();
        }

        // зум: на время удержания клавиши ставим минимальный FOV, потом возвращаем
        if (Config.I.zoom && zoomKey.isDown() && mc.gui.screen() == null) {
            if (!zooming) { savedFov = mc.options.fov().get(); curFov = savedFov; zooming = true; }
            curFov += (30f - curFov) * 0.45f; // плавное приближение
            mc.options.fov().set(Math.max(30, Math.round(curFov)));
        } else if (zooming) {
            curFov += (savedFov - curFov) * 0.45f; // плавное возвращение
            if (Math.abs(savedFov - curFov) < 1.5f) {
                mc.options.fov().set(savedFov);
                zooming = false;
            } else {
                mc.options.fov().set(Math.round(curFov));
            }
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
        if (Config.I.fullbright && !Config.I.safeMode) {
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
