package com.yppowers.client.vfx;

import com.yppowers.vfx.VfxParticles;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.math.Vec3d;

/**
 * Dual-path client-side VFX renderer & camera-impulse controller.
 * Renders geometric particle shapes from our 8 custom Minimal-safe sprites using explicit force=true
 * and manages decaying camera shake & FOV punch.
 */
@Environment(EnvType.CLIENT)
public final class ClientVfxSystem {
    private static float cameraShake = 0.0f;
    private static float fovPunch = 0.0f;

    private ClientVfxSystem() {}

    public static void registerParticles() {
        registerSprite(VfxParticles.FROST_SHARD, 0.55f, 0.90f, 1.00f);
        registerSprite(VfxParticles.FOXFIRE_WISP, 0.35f, 0.82f, 1.00f);
        registerSprite(VfxParticles.RUNE, 0.85f, 0.55f, 1.00f);
        registerSprite(VfxParticles.WEB_STRAND, 0.95f, 0.95f, 0.98f);
        registerSprite(VfxParticles.SOUL_WISP, 0.45f, 0.95f, 0.85f);
        registerSprite(VfxParticles.SPARK, 1.00f, 0.88f, 0.35f);
        registerSprite(VfxParticles.TOXIC_BUBBLE, 0.45f, 1.00f, 0.30f);
        registerSprite(VfxParticles.DUST_RING, 0.95f, 0.80f, 0.45f);
    }

    private static void registerSprite(SimpleParticleType type, float r, float g, float b) {
        ParticleFactoryRegistry.getInstance().register(type, sprites ->
                (parameters, world, x, y, z, vx, vy, vz, random) ->
                        new VfxSpriteParticle(world, x, y, z, vx, vy, vz, sprites, random, r, g, b));
    }

    public static void handleServerVfx(String effectId, String shape,
                                       double x, double y, double z,
                                       double tx, double ty, double tz,
                                       float radius, float intensity) {
        if (!Float.isFinite(intensity) || !Float.isFinite(radius)
                || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || !Double.isFinite(tx) || !Double.isFinite(ty) || !Double.isFinite(tz)) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        double dist = client.player.getEntityPos().distanceTo(new Vec3d(x, y, z));
        float falloff = (float) Math.max(0.0, 1.0 - dist / 64.0);
        if (falloff <= 0.01f) return;

        float safeInt = Math.min(2.0f, Math.max(0.05f, intensity) * falloff);
        String s = shape == null ? "BURST" : shape;

        boolean heavyShape = "SHOCKWAVE".equals(s) || "BURST".equals(s) || "PILLAR".equals(s);
        if (heavyShape) {
            cameraShake = Math.min(1.4f, Math.max(cameraShake, safeInt * 0.50f));
            fovPunch = Math.min(0.16f, Math.max(fovPunch, safeInt * 0.065f));
        }

        SimpleParticleType particle = switch (effectId == null ? "" : effectId) {
            case "frost" -> VfxParticles.FROST_SHARD;
            case "foxfire" -> VfxParticles.FOXFIRE_WISP;
            case "rune" -> VfxParticles.RUNE;
            case "web" -> VfxParticles.WEB_STRAND;
            case "soul" -> VfxParticles.SOUL_WISP;
            case "toxic" -> VfxParticles.TOXIC_BUBBLE;
            case "dust" -> VfxParticles.DUST_RING;
            default -> VfxParticles.SPARK;
        };

        float r = Math.max(0.5f, Math.min(24.0f, radius));
        switch (s) {
            case "SHOCKWAVE" -> {
                int pts = Math.max(16, Math.min(48, (int) (18 + r * 2.2f)));
                for (int i = 0; i < pts; i++) {
                    double ang = (Math.PI * 2.0 * i) / pts;
                    double px = x + Math.cos(ang) * Math.min(2.0, r * 0.35);
                    double pz = z + Math.sin(ang) * Math.min(2.0, r * 0.35);
                    double speed = Math.min(0.45, Math.max(0.08, r * 0.045));
                    client.world.addParticleClient(particle, true, false, px, y + 0.25, pz,
                            Math.cos(ang) * speed, 0.03, Math.sin(ang) * speed);
                }
            }
            case "TELEGRAPH" -> {
                int pts = Math.max(18, Math.min(44, (int) (16 + r * 2.0f)));
                for (int i = 0; i < pts; i++) {
                    double ang = (Math.PI * 2.0 * i) / pts;
                    client.world.addParticleClient(particle, true, false,
                            x + Math.cos(ang) * r, y + 0.15, z + Math.sin(ang) * r, 0.0, 0.04, 0.0);
                }
            }
            case "BEAM" -> {
                Vec3d from = new Vec3d(x, y, z);
                Vec3d to = new Vec3d(tx, ty, tz);
                int pts = Math.max(10, Math.min(36, (int) Math.ceil(from.distanceTo(to) * 1.4)));
                for (int i = 0; i <= pts; i++) {
                    Vec3d p = from.lerp(to, (double) i / pts);
                    client.world.addParticleClient(particle, true, false, p.x, p.y, p.z,
                            (client.world.random.nextDouble() - 0.5) * 0.04,
                            (client.world.random.nextDouble() - 0.5) * 0.04,
                            (client.world.random.nextDouble() - 0.5) * 0.04);
                }
            }
            case "HELIX" -> {
                double h = Math.max(1.5, Math.abs(ty - y));
                for (int i = 0; i < 22; i++) {
                    double t = i / 22.0;
                    double ang = t * Math.PI * 4.0;
                    client.world.addParticleClient(particle, true, false,
                            x + Math.cos(ang) * r, y + t * h, z + Math.sin(ang) * r, 0.0, 0.03, 0.0);
                }
            }
            case "PILLAR" -> {
                double h = Math.max(4.0, Math.abs(ty - y));
                for (int i = 0; i < 24; i++) {
                    double t = i / 24.0;
                    double ang = client.world.random.nextDouble() * Math.PI * 2.0;
                    double rad = client.world.random.nextDouble() * r;
                    client.world.addParticleClient(particle, true, false,
                            x + Math.cos(ang) * rad, y + t * h, z + Math.sin(ang) * rad, 0.0, 0.12, 0.0);
                }
            }
            case "DOME" -> {
                for (int i = 0; i < 28; i++) {
                    double theta = client.world.random.nextDouble() * Math.PI * 2.0;
                    double phi = Math.acos(1.0 - 2.0 * client.world.random.nextDouble());
                    double px = x + Math.sin(phi) * Math.cos(theta) * r;
                    double py = y + Math.abs(Math.cos(phi)) * r;
                    double pz = z + Math.sin(phi) * Math.sin(theta) * r;
                    client.world.addParticleClient(particle, true, false, px, py, pz, 0.0, 0.01, 0.0);
                }
            }
            case "VORTEX" -> {
                for (int i = 0; i < 24; i++) {
                    double ang = (Math.PI * 2.0 * i) / 24.0;
                    double px = x + Math.cos(ang) * r;
                    double pz = z + Math.sin(ang) * r;
                    client.world.addParticleClient(particle, true, false, px, y + 0.5, pz,
                            -Math.cos(ang) * 0.18, 0.04, -Math.sin(ang) * 0.18);
                }
            }
            default -> {
                int count = Math.max(8, Math.min(30, (int) (14 * safeInt)));
                for (int i = 0; i < count; i++) {
                    double ox = (client.world.random.nextDouble() - 0.5) * r * 0.9;
                    double oy = client.world.random.nextDouble() * Math.max(0.8, r * 0.6);
                    double oz = (client.world.random.nextDouble() - 0.5) * r * 0.9;
                    client.world.addParticleClient(particle, true, false, x + ox, y + oy, z + oz,
                            ox * 0.12, 0.07, oz * 0.12);
                }
            }
        }
    }

    public static void tick() {
        cameraShake *= 0.82f;
        if (cameraShake < 0.002f) cameraShake = 0.0f;
        fovPunch *= 0.80f;
        if (fovPunch < 0.001f) fovPunch = 0.0f;
    }

    public static float cameraShake() {
        return cameraShake;
    }

    public static float fovPunch() {
        return fovPunch;
    }

    public static void reset() {
        cameraShake = 0.0f;
        fovPunch = 0.0f;
    }
}
