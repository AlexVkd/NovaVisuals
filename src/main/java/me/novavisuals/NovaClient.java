package me.novavisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;

public final class NovaClient implements ClientModInitializer {
    public static boolean zooming;
    public static float lastFov = 70f;
    private static float zoomLevel = 1;
    private static long zoomFrame = System.nanoTime();
    private static boolean sprintForced;

    /** Делитель угла обзора; вызывается из миксина каждый кадр. */
    public static float zoomDivisor() {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - zoomFrame) / 1_000_000_000f);
        zoomFrame = now;
        float target = zooming ? Modules.ZOOM.num("power") : 1;
        zoomLevel = Modules.ZOOM.flag("smooth") ? Anim.approach(zoomLevel, target, dt, 12) : target;
        return zoomLevel;
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        Team.register();
        Commands.register();

        HudElementRegistry.addLast(Identifier.of("novavisuals", "hud"),
                (context, ticks) -> Hud.render(context, ticks.getTickProgress(true)));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player && !player.isSpectator()) {
                Effects.onAttack(MinecraftClient.getInstance(), entity);
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(NovaClient::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            Team.reset();
            Effects.reset();
            WorldFx.clear();
            Notify.clear();
        });
    }

    private static void tick(MinecraftClient mc) {
        boolean inGame = mc.player != null && mc.world != null;
        zooming = false;
        for (Module m : Modules.ALL) {
            boolean down = inGame && Keys.isDown(mc, m.key);
            boolean pressed = down && !m.wasDown && mc.currentScreen == null;
            m.wasDown = down;
            if (m.type == Module.Type.HOLD) {
                if (m == Modules.ZOOM) zooming = down && mc.currentScreen == null;
            } else if (pressed) {
                press(mc, m);
            }
        }
        if (!inGame) return;

        if (Modules.AUTO_SPRINT.enabled && mc.currentScreen == null) {
            mc.options.sprintKey.setPressed(true);
            sprintForced = true;
        } else if (sprintForced) {
            mc.options.sprintKey.setPressed(false);
            sprintForced = false;
        }

        Effects.tick(mc);
        Team.tick(mc);
    }

    private static void press(MinecraftClient mc, Module m) {
        if (m == Modules.GUI) {
            mc.setScreen(new ClickGui());
        } else if (m == Modules.PING) {
            Team.placeMarker(mc, false);
        } else if (m == Modules.DANGER) {
            Team.placeMarker(mc, true);
        } else if (m == Modules.ADD_FRIEND) {
            Team.addLookedAt(mc);
        } else if (m.type == Module.Type.TOGGLE) {
            m.enabled = !m.enabled;
            Notify.push(m.name() + (m.enabled ? Lang.t(": вкл", ": on") : Lang.t(": выкл", ": off")),
                    m.enabled ? 0x5CFF8F : 0xFF5050);
            Config.save();
        }
    }
}
