package com.yppowers.system;

import com.yppowers.config.YPConfig;
import com.yppowers.network.YPNetworking;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;

/**
 * Dual-path visual and sound effects engine for YP Powers 3.0:
 * 1. Sends per-player forced vanilla/effect particles ({@code force=true, important=false}) matching {@code /particle ... force}.
 * 2. Broadcasts geometric {@link YPNetworking.VfxEventPayload} cues to spawn our 8 custom {@code yppowers:*} sprites
 *    with distance-scaled camera shake and FOV punch on nearby clients.
 */
public final class VfxSystem {
    private VfxSystem() {}

    private static double scaleFactor() {
        return Math.max(0.0, YPConfig.get().general.vfxParticleScale);
    }

    private static int scaled(int count) {
        double scale = scaleFactor();
        if (scale <= 0.0 || count <= 0) return 0;
        return Math.max(1, (int) Math.round(count * scale));
    }

    /** Spawns forced particles matching vanilla /particle ... force so Sodium Extra / Minimal settings still display them. */
    public static void spawn(ServerWorld world, ParticleEffect particle,
                             double x, double y, double z, int count,
                             double dx, double dy, double dz, double speed) {
        if (world == null || particle == null || count <= 0 || scaleFactor() <= 0.0) return;
        for (ServerPlayerEntity p : world.getPlayers()) {
            world.spawnParticles(p, particle, true, false, x, y, z, count, dx, dy, dz, speed);
        }
    }

    /** Broadcasts a custom shape + camera-impulse cue using one of the 8 custom yppowers:* sprites. */
    public static void emit(ServerWorld world, String effectId, String shape,
                            Vec3d pos, Vec3d target, float radius, float intensity) {
        if (world == null || pos == null || scaleFactor() <= 0.0) return;
        Vec3d t = target != null ? target : pos;
        float scaledIntensity = (float) (intensity * scaleFactor());
        YPNetworking.broadcastVfxEvent(world, effectId, shape, pos.x, pos.y, pos.z, t.x, t.y, t.z, radius, scaledIntensity);
    }

    public static void ring(ServerWorld world, ParticleEffect particle, Vec3d center, double radius, int points, double speed) {
        int n = scaled(points);
        if (world == null || n <= 0) return;
        for (int i = 0; i < n; i++) {
            double angle = (Math.PI * 2.0 * i) / n;
            double x = center.x + Math.cos(angle) * radius;
            double z = center.z + Math.sin(angle) * radius;
            spawn(world, particle, x, center.y, z, 1, 0.0, 0.0, 0.0, speed);
        }
    }

    public static void shockwave(ServerWorld world, ParticleEffect outer, ParticleEffect inner, Vec3d center, double radius, int points) {
        shockwave(world, inferEffectId(outer), outer, inner, center, radius, points);
    }

    public static void shockwave(ServerWorld world, String customEffectId, ParticleEffect outer, ParticleEffect inner,
                                 Vec3d center, double radius, int points) {
        ring(world, outer, center, radius, points, 0.04);
        if (inner != null) {
            ring(world, inner, center.add(0, 0.25, 0), radius * 0.65, Math.max(8, points / 2), 0.02);
        }
        emit(world, customEffectId, "SHOCKWAVE", center, center, (float) radius, 0.9f);
    }

    public static void telegraph(ServerWorld world, String effectId, Vec3d center, double radius) {
        emit(world, effectId, "TELEGRAPH", center, center, (float) radius, 0.35f);
    }

    public static void dome(ServerWorld world, String effectId, Vec3d center, double radius) {
        emit(world, effectId, "DOME", center, center, (float) radius, 0.45f);
    }

    public static void vortex(ServerWorld world, String effectId, Vec3d center, double radius, float intensity) {
        emit(world, effectId, "VORTEX", center, center, (float) radius, intensity);
    }

    public static void risingHelix(ServerWorld world, ParticleEffect particle, Vec3d base, double radius, double height, int steps) {
        risingHelix(world, inferEffectId(particle), particle, base, radius, height, steps);
    }

    public static void risingHelix(ServerWorld world, String customEffectId, ParticleEffect particle,
                                   Vec3d base, double radius, double height, int steps) {
        int n = scaled(steps);
        if (world == null || n <= 0) return;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            double angle = t * Math.PI * 4.0;
            double y = base.y + t * height;
            double x1 = base.x + Math.cos(angle) * radius;
            double z1 = base.z + Math.sin(angle) * radius;
            double x2 = base.x - Math.cos(angle) * radius;
            double z2 = base.z - Math.sin(angle) * radius;
            spawn(world, particle, x1, y, z1, 1, 0.0, 0.02, 0.0, 0.01);
            spawn(world, particle, x2, y, z2, 1, 0.0, 0.02, 0.0, 0.01);
        }
        emit(world, customEffectId, "HELIX", base, base.add(0, height, 0), (float) radius, 0.55f);
    }

    public static void lightPillar(ServerWorld world, ParticleEffect particle, Vec3d base, double height, int steps) {
        lightPillar(world, inferEffectId(particle), particle, base, height, steps);
    }

    public static void lightPillar(ServerWorld world, String customEffectId, ParticleEffect particle,
                                   Vec3d base, double height, int steps) {
        int n = scaled(steps);
        if (world == null || n <= 0) return;
        for (int i = 0; i < n; i++) {
            double y = base.y + (height * i) / n;
            spawn(world, particle, base.x, y, base.z, 2, 0.18, 0.08, 0.18, 0.01);
        }
        emit(world, customEffectId, "PILLAR", base, base.add(0, height, 0), 1.6f, 0.85f);
    }

    public static void beam(ServerWorld world, ParticleEffect particle, Vec3d from, Vec3d to, int points) {
        beam(world, inferEffectId(particle), particle, from, to, points);
    }

    public static void beam(ServerWorld world, String customEffectId, ParticleEffect particle,
                            Vec3d from, Vec3d to, int points) {
        int n = scaled(points);
        if (world == null || n <= 0) return;
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            Vec3d p = from.lerp(to, t);
            spawn(world, particle, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
        emit(world, customEffectId, "BEAM", from, to, 1.0f, 0.65f);
    }

    public static void burst(ServerWorld world, ParticleEffect particle, Vec3d center, int count, double spread, double speed) {
        burst(world, inferEffectId(particle), particle, center, count, spread, speed);
    }

    public static void burst(ServerWorld world, String customEffectId, ParticleEffect particle,
                             Vec3d center, int count, double spread, double speed) {
        int n = scaled(count);
        if (world == null || n <= 0) return;
        spawn(world, particle, center.x, center.y, center.z, n, spread, spread, spread, speed);
        if (n >= 10) {
            emit(world, customEffectId, "BURST", center, center, (float) Math.max(0.8, spread * 1.6), Math.min(1.2f, n / 24.0f));
        }
    }

    public static void flash(ServerWorld world, Vec3d center) {
        if (world == null || scaleFactor() <= 0.0) return;
        spawn(world, ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        emit(world, "spark", "BURST", center, center, 2.5f, 1.35f);
    }

    public static void playSound(ServerWorld world, Vec3d pos, SoundEvent sound, SoundCategory category, float volume, float pitch) {
        if (world == null || sound == null) return;
        world.playSound(null, pos.x, pos.y, pos.z, sound, category, volume, pitch);
    }

    public static String inferEffectId(ParticleEffect particle) {
        if (particle == null) return "spark";
        if (particle instanceof DustParticleEffect) return "toxic";
        ParticleType<?> type = particle.getType();
        if (type == ParticleTypes.SNOWFLAKE || type == ParticleTypes.ITEM_SNOWBALL
                || type == ParticleTypes.SPLASH || type == ParticleTypes.BUBBLE_POP) {
            return "frost";
        }
        if (type == ParticleTypes.SOUL_FIRE_FLAME) return "foxfire";
        if (type == ParticleTypes.SOUL || type == ParticleTypes.SCULK_SOUL) return "soul";
        if (type == ParticleTypes.SNEEZE || type == ParticleTypes.ITEM_SLIME || type == ParticleTypes.SMOKE || type == ParticleTypes.LARGE_SMOKE) {
            return "toxic";
        }
        if (type == ParticleTypes.PORTAL || type == ParticleTypes.REVERSE_PORTAL || type == ParticleTypes.ENCHANT || type == ParticleTypes.SONIC_BOOM) {
            return "rune";
        }
        if (type == ParticleTypes.CLOUD || type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER) {
            return "dust";
        }
        return "spark";
    }
}
