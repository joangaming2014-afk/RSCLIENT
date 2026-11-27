package dev.rsclient.module;

import dev.rsclient.setting.BoolSetting;
import dev.rsclient.setting.ModeSetting;
import dev.rsclient.setting.NumSetting;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Hand;

public final class Modules {
    private Modules() {}

    public static class Sprint extends Module {
        public final ModeSetting mode = add(new ModeSetting("Mode", "Forward", "Forward", "Omni"));
        public final BoolSetting hungerCheck = add(new BoolSetting("Respect hunger", true));

        public Sprint() { super("Sprint", "Sprints automatically.", Category.MOVEMENT); }

        @Override public void onTick() {
            if (mc.player == null) return;
            if (hungerCheck.get() && mc.player.getHungerManager().getFoodLevel() <= 6) return;
            if (mc.player.isSneaking() || mc.player.horizontalCollision) return;
            boolean moving = mode.get().equals("Omni")
                    ? (mc.player.forwardSpeed != 0 || mc.player.sidewaysSpeed != 0)
                    : mc.player.forwardSpeed > 0;
            if (moving) mc.player.setSprinting(true);
        }
    }

    public static class Flight extends Module {
        public final NumSetting speed = add(new NumSetting("Speed", 2.0, 0.5, 10, 0.5));

        public Flight() { super("Flight", "Creative-style flight (servers may block it).", Category.MOVEMENT); }

        @Override public void onTick() {
            if (mc.player == null) return;
            mc.player.getAbilities().allowFlying = true;
            mc.player.getAbilities().setFlySpeed(speed.asFloat() * 0.05f);
        }

        @Override public void onDisable() {
            if (mc.player == null) return;
            if (!mc.player.isCreative() && !mc.player.isSpectator()) {
                mc.player.getAbilities().allowFlying = false;
                mc.player.getAbilities().flying = false;
            }
            mc.player.getAbilities().setFlySpeed(0.05f);
        }
    }

    public static class Step extends Module {
        public final NumSetting height = add(new NumSetting("Height", 1.0, 0.6, 2.5, 0.1));

        public Step() { super("Step", "Walk up blocks without jumping.", Category.MOVEMENT); }

        @Override public void onTick() {
            if (mc.player == null) return;
            EntityAttributeInstance a = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (a != null) a.setBaseValue(height.get());
        }

        @Override public void onDisable() {
            if (mc.player == null) return;
            EntityAttributeInstance a = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (a != null) a.setBaseValue(0.6);
        }
    }

    public static class AutoWalk extends Module {
        public AutoWalk() { super("AutoWalk", "Holds the forward key.", Category.MOVEMENT); }

        @Override public void onTick() { mc.options.forwardKey.setPressed(true); }

        @Override public void onDisable() { mc.options.forwardKey.setPressed(false); }
    }

    public static class Fullbright extends Module {
        public Fullbright() { super("Fullbright", "See in the dark (client-side night vision).", Category.RENDER); }

        @Override public void onTick() {
            if (mc.player == null) return;
            StatusEffectInstance cur = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 400 * 2) {
                mc.player.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.NIGHT_VISION, 1200, 0, false, false, false));
            }
        }

        @Override public void onDisable() {
            if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    public static class AntiAfk extends Module {
        public final NumSetting delay = add(new NumSetting("Delay (sec)", 20, 5, 120, 5));
        public final BoolSetting jump = add(new BoolSetting("Jump", true));
        public final BoolSetting swing = add(new BoolSetting("Swing arm", true));
        private int timer;

        public AntiAfk() { super("AntiAFK", "Stops idle kicks.", Category.MISC); }

        @Override public void onTick() {
            if (mc.player == null) return;
            if (++timer < delay.asInt() * 20) return;
            timer = 0;
            if (jump.get() && mc.player.isOnGround()) mc.player.jump();
            if (swing.get()) mc.player.swingHand(Hand.MAIN_HAND);
        }
    }

    public static class AutoRespawn extends Module {
        public AutoRespawn() { super("AutoRespawn", "Respawns instantly.", Category.MISC); }

        @Override public void onTick() {
            if (mc.player != null && mc.currentScreen instanceof DeathScreen) {
                mc.player.requestRespawn();
                mc.setScreen(null);
            }
        }
    }
}
