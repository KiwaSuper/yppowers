package com.yppowers.client.vfx;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.particle.BillboardParticle;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.random.Random;

/** Clean billboard sprite particle for YP Powers' 8 custom VFX particle types. */
@Environment(EnvType.CLIENT)
final class VfxSpriteParticle extends BillboardParticle {
    VfxSpriteParticle(ClientWorld world, double x, double y, double z,
                      double vx, double vy, double vz,
                      SpriteProvider sprites, Random random,
                      float red, float green, float blue) {
        super(world, x, y, z, sprites.getSprite(random));
        this.velocityX = vx;
        this.velocityY = vy;
        this.velocityZ = vz;
        this.maxAge = 16 + random.nextInt(14);
        this.scale = 0.18f + random.nextFloat() * 0.16f;
        this.gravityStrength = 0.0f;
        this.velocityMultiplier = 0.94f;
        this.collidesWithWorld = false;
        this.zRotation = random.nextFloat() * (float) (Math.PI * 2.0);
        this.lastZRotation = this.zRotation;
        this.setColor(red, green, blue);
        this.setAlpha(0.95f);
    }

    @Override
    public void tick() {
        this.lastZRotation = this.zRotation;
        super.tick();
        if (this.isAlive()) {
            float progress = Math.min(1.0f, (float) this.age / Math.max(1, this.maxAge));
            this.alpha = 0.95f * (1.0f - progress);
            this.scale *= 0.985f;
        }
    }

    @Override
    public ParticleTextureSheet textureSheet() {
        return ParticleTextureSheet.SINGLE_QUADS;
    }

    @Override
    protected RenderType getRenderType() {
        return RenderType.PARTICLE_ATLAS_TRANSLUCENT;
    }
}
