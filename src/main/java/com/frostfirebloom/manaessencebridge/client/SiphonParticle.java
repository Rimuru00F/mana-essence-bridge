package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.SiphonParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.IParticleRenderType;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.particle.SpriteTexturedParticle;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particles.RedstoneParticleData;
import net.minecraftforge.client.event.ParticleFactoryRegisterEvent;

public final class SiphonParticle extends SpriteTexturedParticle {
    private enum Kind { FLASH, IN, OUT, TRANSFER }

    private final Kind kind;
    private final double x, y, z, dx, dy, dz;

    public static void register(ParticleFactoryRegisterEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ParticleManager manager = mc.particles;
        manager.registerFactory(SiphonParticles.TRANSFER.get(), (data, world, x, y, z, dx, dy, dz) -> {
            SiphonParticle item = new SiphonParticle(world, Kind.TRANSFER, x, y, z, dx, dy, dz);
            item.setSprite(mc.getItemRenderer().getItemModelWithOverrides(
                    data.getItemStack(), world, null).getParticleTexture());
            return item;
        });
        manager.registerFactory(SiphonParticles.SWITCH.get(), sprites -> (data, world, x, y, z, vx, vy, vz) -> {
            boolean on = vy > 0;
            for (int i = 0; i <= 16; i++) {
                double angle = i * Math.PI / 8;
                Kind kind = i == 16 ? Kind.FLASH : on ? Kind.IN : Kind.OUT;
                SiphonParticle spark = new SiphonParticle(world, kind, x, y, z,
                        Math.cos(angle), .18 + (i % 3) * .19, Math.sin(angle));
                spark.selectSpriteRandomly(sprites);
                spark.setColor(on ? .2F : 1F, on ? 1F : .12F, on ? .5F : .08F);
                if (kind == Kind.FLASH) return spark;
                manager.addEffect(spark);
            }
            return null;
        });
    }

    private SiphonParticle(ClientWorld world, Kind kind, double x, double y, double z,
                           double dx, double dy, double dz) {
        super(world, x, y, z);
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        canCollide = false;
        maxAge = kind == Kind.FLASH ? 8 : 15;
        moveAlongPath(0);
        rememberPosition();
    }

    private void rememberPosition() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
    }

    private void moveAlongPath(double t) {
        if (kind == Kind.TRANSFER) {
            double arc = Math.sin(Math.PI * t);
            // Vertical neighbours need a sideways curve to clear the solid blocks.
            double bend = Math.abs(dy) * .94 * arc;
            setPosition(x + dx * (1 - t) + bend, y + dy * (1 - t)
                    + (1 - Math.abs(dy)) * (.53 * (1 - t) + .54 * arc), z + dz * (1 - t));
            particleScale = (float) (.16 * Math.min(1, (1 - t) * 4));
        } else if (kind == Kind.FLASH) {
            particleScale = (float) (.31 + t * .5);
            setAlphaF((float) (1 - t));
        } else {
            double radius = kind == Kind.IN ? 1 - t : t;
            setPosition(x + dx * radius, y + dy * radius - .12, z + dz * radius);
            particleScale = .115F;
            setAlphaF((float) Math.min(1, (1 - t) * 3));
        }
    }

    @Override
    public void tick() {
        rememberPosition();
        if (++age >= maxAge) {
            setExpired();
            return;
        }
        moveAlongPath((double) age / maxAge);
        if (kind == Kind.TRANSFER && age % 3 == 0) {
            world.addParticle(new RedstoneParticleData(.12F, .95F, 1F, .45F), posX, posY, posZ, 0, 0, 0);
        }
    }

    @Override
    public IParticleRenderType getRenderType() {
        return kind == Kind.TRANSFER ? IParticleRenderType.TERRAIN_SHEET : IParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getBrightnessForRender(float partialTick) {
        return 0xF000F0;
    }
}
