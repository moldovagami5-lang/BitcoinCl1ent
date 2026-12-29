package com.example.spcheat;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

import java.net.InetSocketAddress;
import java.util.UUID;

public final class SpCheat implements ClientModInitializer {
    private static volatile UUID localId;
    private boolean guiWasDown;
    private boolean clientFly;
    private boolean flyApplied; // server thread only

    @Override
    public void onInitializeClient() {
        Config.load();
        ClientTickEvents.END_CLIENT_TICK.register(this::clientTick);
        // Only fires for the integrated server, so nothing here touches remote servers.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            UUID id = localId;
            if (id == null) return;
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null && !server.isPublished()) serverTick(p);
        });
    }

    static void toggle(Module m) {
        m.enabled = !m.enabled;
        Config.save();
    }

    private void clientTick(Minecraft mc) {
        if (mc.player == null || mc.level == null || !mc.hasSingleplayerServer() || mc.getSingleplayerServer().isPublished()) {
            localId = null;
            if (mc.player != null && mc.level != null && !mc.hasSingleplayerServer()) homeServerTick(mc);
            return;
        }
        localId = mc.player.getUUID();

        handleKeys(mc);
        if (Module.AUTO_TOOL.enabled) autoTool(mc);
    }

    // Anticheat testing: only for a server on this computer or the home network.
    private void homeServerTick(Minecraft mc) {
        var connection = mc.getConnection();
        if (connection == null
                || !(connection.getConnection().getRemoteAddress() instanceof InetSocketAddress address)
                || address.getAddress() == null
                || !(address.getAddress().isLoopbackAddress() || address.getAddress().isSiteLocalAddress())) return;

        handleKeys(mc);
        var player = mc.player;
        var abilities = player.getAbilities();
        if (Module.FLY.enabled) {
            abilities.mayfly = true;
            clientFly = true;
        } else if (clientFly) {
            if (!player.isCreative() && !player.isSpectator()) {
                abilities.mayfly = false;
                abilities.flying = false;
            }
            clientFly = false;
        }
        if (Module.SPEED.enabled && player.onGround() && mc.options.keyUp.isDown()) {
            var v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * 1.4, v.y, v.z * 1.4);
        }
    }

    private void handleKeys(Minecraft mc) {
        boolean guiDown = InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
        if (guiDown && !guiWasDown && mc.screen == null) mc.setScreen(new ClickGui());
        guiWasDown = guiDown;

        for (Module m : Module.values()) {
            boolean down = InputConstants.isKeyDown(mc.getWindow(), m.key);
            if (down && !m.wasDown && mc.screen == null) {
                toggle(m);
                mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal(m.text()), true);
            }
            m.wasDown = down;
        }
    }

    private void autoTool(Minecraft mc) {
        if (!mc.options.keyAttack.isDown() || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) return;
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        var inv = mc.player.getInventory();
        int best = inv.getSelectedSlot();
        float speed = inv.getItem(best).getDestroySpeed(state);
        for (int i = 0; i < 9; i++) {
            float s = inv.getItem(i).getDestroySpeed(state);
            if (s > speed) {
                best = i;
                speed = s;
            }
        }
        inv.setSelectedSlot(best);
    }

    private void serverTick(ServerPlayer p) {
        var abilities = p.getAbilities();
        boolean vanillaFlight = p.isCreative() || p.isSpectator();
        if (Module.FLY.enabled && !abilities.mayfly) {
            abilities.mayfly = true;
            p.onUpdateAbilities();
            flyApplied = true;
        } else if (!Module.FLY.enabled && flyApplied) {
            if (!vanillaFlight) {
                abilities.mayfly = false;
                abilities.flying = false;
                p.onUpdateAbilities();
            }
            flyApplied = false;
        }

        if (Module.NOFALL.enabled || Module.FLY.enabled) p.resetFallDistance();

        // Short effects refreshed every tick; they expire on their own after toggling off.
        if (Module.SPEED.enabled) {
            p.addEffect(new MobEffectInstance(MobEffects.SPEED, 20, 2, false, false));
        }
        if (Module.FULLBRIGHT.enabled) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, false, false));
        }
        if (Module.MOB_ESP.enabled) {
            for (Mob mob : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48))) {
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20, 0, false, false));
            }
        }
    }
}
