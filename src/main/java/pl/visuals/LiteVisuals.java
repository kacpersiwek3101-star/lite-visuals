package pl.visuals;

import java.util.ArrayDeque;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class LiteVisuals implements ClientModInitializer {
    private Entity target;
    private long hitTime;
    private boolean wasAttacking;
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();

    @Override
    public void onInitializeClient() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && entity instanceof Player) {
                target = entity;
                hitTime = System.currentTimeMillis();
            }
            return InteractionResult.PASS;
        });

        // czerwony hitbox przez 0,5 s po uderzeniu gracza
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (target == null) return;
            if (mc.level == null || target.isRemoved() || target.isInvisible()
                    || System.currentTimeMillis() - hitTime > 500) {
                target = null;
                return;
            }
            try (var ignored = mc.collectPerTickGizmos()) {
                Gizmos.cuboid(target.getBoundingBox(), GizmoStyle.stroke(0xFFFF0000));
            }
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("litevisuals", "hud"),
                (graphics, delta) -> hud(graphics));
    }

    private void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;

        long now = System.currentTimeMillis();
        boolean attacking = mc.options.keyAttack.isDown();
        if (attacking && !wasAttacking) clicks.add(now);
        wasAttacking = attacking;
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();

        g.drawString(mc.font, "FPS " + mc.getFps() + "  CPS " + clicks.size(), 4, 4, 0xFFFFFFFF, true);
        g.drawString(mc.font, "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY()
                + " " + mc.player.getBlockZ(), 4, 15, 0xFFFFFFFF, true);

        key(g, mc, mc.options.keyUp, "W", 26, 28);
        key(g, mc, mc.options.keyLeft, "A", 4, 50);
        key(g, mc, mc.options.keyDown, "S", 26, 50);
        key(g, mc, mc.options.keyRight, "D", 48, 50);
    }

    private void key(GuiGraphics g, Minecraft mc, KeyMapping k, String label, int x, int y) {
        g.fill(x, y, x + 20, y + 20, k.isDown() ? 0xC0FFFFFF : 0x80000000);
        g.drawString(mc.font, label, x + 7, y + 6, k.isDown() ? 0xFF000000 : 0xFFFFFFFF, false);
    }
}
