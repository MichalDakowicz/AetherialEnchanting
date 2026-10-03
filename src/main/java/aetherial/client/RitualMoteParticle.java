package aetherial.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.RandomSource;

/** Overlapping fades give ribbons continuous light without long-lived dust obscuring the item. */
public final class RitualMoteParticle extends SingleQuadParticle {
    private final float size;

    private RitualMoteParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
                               ColorParticleOption color, SpriteSet sprites, RandomSource random, boolean glyph) {
        super(level, x, y, z, sprites.get(random));
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.hasPhysics = false;
        this.friction = .96F;
        this.lifetime = glyph ? 22 : 9;
        this.size = glyph ? .14F : .065F;
        this.quadSize = this.size;
        this.setColor(color.getRed(), color.getGreen(), color.getBlue());
        this.alpha = 0;
        this.roll = glyph ? random.nextFloat() * .3F - .15F : 0;
        this.oRoll = this.roll;
    }

    @Override
    public void tick() {
        super.tick();
        float p = (float) this.age / this.lifetime;
        this.alpha = Math.min(1, this.age / 2.0F) * (1 - p) * .9F;
        this.quadSize = this.size * (.7F + .3F * (1 - p));
    }

    @Override
    public Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    @Override
    public int getLightCoords(float partialTick) {
        return 0xF000F0;
    }

    public record Provider(SpriteSet sprites, boolean glyph) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption options, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz, RandomSource random) {
            return new RitualMoteParticle(level, x, y, z, vx, vy, vz, options, this.sprites, random, this.glyph);
        }
    }
}
