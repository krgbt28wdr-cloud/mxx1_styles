package io.mxx1.styles;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Kill- und Mace-Animationen (rein clientseitig, nur du siehst sie). */
public final class Effects {
    private Effects() {}

    public static final String[] KILL = {"Aus", "Seelenfeuer", "Blitzfunken", "Feuerwerk", "Farbring"};
    public static final String[] MACE = {"Aus", "Schockwelle", "Krater", "Windstoß", "Funkenregen"};

    private static final Random RNG = new Random();
    private static final List<Delayed> TASKS = new ArrayList<>();
    private static LivingEntity target;
    private static int ticks;

    private static final class Delayed {
        int t;
        final Runnable r;
        Delayed(int t, Runnable r) { this.t = t; this.r = r; }
    }

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity living) {
                target = living;
                ticks = 40;
                if (player.getMainHandStack().isOf(Items.MACE) && player.fallDistance > 1.5) {
                    maceAt(entity.getX(), entity.getY(), entity.getZ());
                }
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            for (Iterator<Delayed> it = TASKS.iterator(); it.hasNext(); ) {
                Delayed d = it.next();
                if (--d.t <= 0) {
                    it.remove();
                    d.r.run();
                }
            }
            if (target != null) {
                if (target.isDead() || target.isRemoved()) {
                    killAt(target.getX(), target.getY() + target.getHeight() / 2.0, target.getZ());
                    target = null;
                } else if (--ticks <= 0) {
                    target = null;
                }
            }
        });
    }

    private static double r(double s) {
        return (RNG.nextDouble() - 0.5) * 2 * s;
    }

    private static void spawn(ParticleEffect e, double x, double y, double z, double vx, double vy, double vz) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        mc.particleManager.addParticle(e, x, y, z, vx, vy, vz);
    }

    private static ParticleEffect dust(float scale) {
        return new DustParticleEffect(Config.get().effectColor & 0xFFFFFF, scale);
    }

    private static void later(int ticks, Runnable r) {
        TASKS.add(new Delayed(Math.max(1, ticks), r));
    }

    private static void ring(double x, double y, double z, double radius, int points, float scale) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            spawn(dust(scale), x + Math.cos(a) * radius, y + 0.1, z + Math.sin(a) * radius, 0, 0.02, 0);
        }
    }

    /** Schließt das Menü, zeigt dich von vorn (3rd Person), spielt den Effekt an dir ab und öffnet das Menü wieder. */
    public static void testOnPlayer(boolean mace) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        Perspective old = mc.options.getPerspective();
        mc.setScreen(null);
        mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
        later(15, () -> {
            if (mc.player == null) return;
            if (mace) maceAt(mc.player.getX(), mc.player.getY(), mc.player.getZ());
            else killAt(mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ());
        });
        later(80, () -> {
            mc.options.setPerspective(old);
            mc.setScreen(new MenuScreen(null));
        });
    }

    public static void killAt(double x, double y, double z) {
        switch (Config.get().killEffect) {
            case 1 -> {
                for (int i = 0; i < 45; i++) {
                    spawn(ParticleTypes.SOUL_FIRE_FLAME, x + r(0.4), y + r(0.5), z + r(0.4),
                        r(0.05), 0.05 + RNG.nextDouble() * 0.15, r(0.05));
                }
            }
            case 2 -> {
                for (int i = 0; i < 70; i++) {
                    spawn(ParticleTypes.ELECTRIC_SPARK, x, y, z, r(0.6), r(0.6) + 0.1, r(0.6));
                }
            }
            case 3 -> {
                for (int i = 0; i < 60; i++) {
                    spawn(ParticleTypes.FIREWORK, x, y, z, r(0.35), r(0.35), r(0.35));
                }
            }
            case 4 -> {
                for (int t = 0; t < 10; t++) {
                    final double radius = 0.4 + 0.3 * t;
                    later(t, () -> ring(x, y - 0.5, z, radius, 28, 1.2f));
                }
                for (int i = 0; i < 25; i++) {
                    spawn(dust(1.0f), x + r(0.3), y + RNG.nextDouble() * 0.5, z + r(0.3), 0, 0.12 + RNG.nextDouble() * 0.1, 0);
                }
            }
            default -> { }
        }
    }

    public static void maceAt(double x, double y, double z) {
        switch (Config.get().maceEffect) {
            case 1 -> {
                spawn(ParticleTypes.EXPLOSION, x, y + 0.2, z, 0, 0, 0);
                for (int t = 0; t < 14; t++) {
                    final double radius = 0.6 + 0.45 * t;
                    later(t, () -> ring(x, y, z, radius, 40, 1.6f));
                }
            }
            case 2 -> {
                for (int i = 0; i < 3; i++) {
                    spawn(ParticleTypes.EXPLOSION, x + r(0.6), y + 0.2, z + r(0.6), 0, 0, 0);
                }
                for (int i = 0; i < 40; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2;
                    spawn(ParticleTypes.POOF, x, y + 0.1, z, Math.cos(a) * 0.25, 0.05, Math.sin(a) * 0.25);
                }
                ring(x, y, z, 1.5, 30, 1.4f);
            }
            case 3 -> {
                for (int i = 0; i < 40; i++) {
                    double a = Math.PI * 2 * i / 40.0;
                    spawn(ParticleTypes.CLOUD, x, y + 0.2, z, Math.cos(a) * 0.45, 0.02, Math.sin(a) * 0.45);
                }
            }
            case 4 -> {
                for (int i = 0; i < 60; i++) {
                    spawn(ParticleTypes.ELECTRIC_SPARK, x, y + 0.1, z, r(0.3), 0.4 + RNG.nextDouble() * 0.5, r(0.3));
                }
                for (int i = 0; i < 20; i++) {
                    spawn(dust(1.2f), x + r(0.4), y + 0.1, z + r(0.4), r(0.1), 0.3 + RNG.nextDouble() * 0.3, r(0.1));
                }
            }
            default -> { }
        }
    }
}
