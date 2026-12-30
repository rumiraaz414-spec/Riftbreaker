package com.riftbreaker;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Particle effects and a small tick scheduler used to animate them. */
public final class Fx {
    private Fx() {}

    private static final class Task {
        int delay;
        final Runnable run;
        Task(int delay, Runnable run) { this.delay = delay; this.run = run; }
    }

    private static final List<Task> TASKS = new ArrayList<>();

    public static final DustParticleOptions ORANGE = new DustParticleOptions(new Vector3f(1.0F, 0.55F, 0.1F), 1.3F);
    public static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.2F, 1.0F, 0.45F), 1.3F);
    public static final DustParticleOptions PURPLE = new DustParticleOptions(new Vector3f(0.65F, 0.2F, 1.0F), 1.3F);
    public static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.1F, 0.1F), 2.0F);

    public static void later(int ticks, Runnable run) {
        TASKS.add(new Task(ticks, run));
    }

    public static void tick() {
        List<Runnable> due = new ArrayList<>();
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext();) {
            Task t = it.next();
            if (--t.delay <= 0) {
                due.add(t.run);
                it.remove();
            }
        }
        due.forEach(Runnable::run);
    }

    public static void clear() {
        TASKS.clear();
    }

    public static void burst(ServerLevel level, ParticleOptions p, Vec3 at, int count, double spread) {
        level.sendParticles(p, at.x, at.y, at.z, count, spread, spread, spread, 0.02);
    }

    public static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, BlockPos.containing(at), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** A doorway that draws itself in a circle, then shimmers. */
    public static void portal(ServerLevel level, Vec3 feet, float yaw, ParticleOptions color) {
        double rad = Math.toRadians(yaw);
        double rx = Math.cos(rad);
        double rz = Math.sin(rad);
        Vec3 center = feet.add(-rz * 1.6, 1.3, rx * 1.6);
        for (int t = 0; t < 30; t++) {
            final int step = t;
            later(t + 1, () -> {
                int points = Math.min(40, (step + 1) * 3);
                for (int i = 0; i < points; i++) {
                    double a = i * Math.PI * 2 / 40 + step * 0.15;
                    level.sendParticles(color, center.x + rx * Math.cos(a) * 1.2, center.y + Math.sin(a) * 1.4,
                            center.z + rz * Math.cos(a) * 1.2, 1, 0, 0, 0, 0);
                }
                burst(level, ParticleTypes.END_ROD, center, 3, 0.35);
            });
        }
    }

    /** An expanding ring along the ground. */
    public static void shockwave(ServerLevel level, Vec3 center, ParticleOptions p, int radius) {
        for (int r = 1; r <= radius; r++) {
            final int ring = r;
            later(r, () -> {
                int n = ring * 10;
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n;
                    level.sendParticles(p, center.x + Math.cos(a) * ring, center.y + 0.4,
                            center.z + Math.sin(a) * ring, 1, 0, 0.2, 0, 0);
                }
            });
        }
    }

    public static void title(ServerPlayer player, String title, String subtitle) {
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(subtitle)));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(title)));
    }
}
