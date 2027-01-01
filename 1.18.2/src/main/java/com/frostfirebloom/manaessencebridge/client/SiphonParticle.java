package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.SiphonParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraftforge.client.event.ParticleFactoryRegisterEvent;

public final class SiphonParticle extends TextureSheetParticle {
    private enum Kind { FLASH, IN, OUT, TRANSFER }

    private final Kind kind;
    private final double startX, startY, startZ, dx, dy, dz;

    public static void register(ParticleFactoryRegisterEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ParticleEngine manager = mc.particleEngine;
        mc.particleEngine.register(SiphonParticles.TRANSFER.get(), (data, world, x, y, z, dx, dy, dz) -> {
            SiphonParticle item = new SiphonParticle(world, Kind.TRANSFER, x, y, z, dx, dy, dz);
            item.setSprite(mc.getItemRenderer().getModel(
                    data.getItem(), world, null, 0).getParticleIcon());
            return item;
        });
        mc.particleEngine.register(SiphonParticles.SWITCH.get(), sprites -> (data, world, x, y, z, vx, vy, vz) -> {
            boolean on = vy > 0;
            for (int i = 0; i <= 16; i++) {
                double angle = i * Math.PI / 8;
                Kind kind = i == 16 ? Kind.FLASH : on ? Kind.IN : Kind.OUT;
                SiphonParticle spark = new SiphonParticle(world, kind, x, y, z,
                        Math.cos(angle), .18 + (i % 3) * .19, Math.sin(angle));
                spark.pickSprite(sprites);
                spark.setColor(on ? .2F : 1F, on ? 1F : .12F, on ? .5F : .08F);
                if (kind == Kind.FLASH) return spark;
                manager.add(spark);
            }
            return null;
        });
    }

    private SiphonParticle(ClientLevel world, Kind kind, double x, double y, double z,
                           double dx, double dy, double dz) {
        super(world, x, y, z);
        this.kind = kind;
        this.startX = x;
        this.startY = y;
        this.startZ = z;
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        hasPhysics = false;
        lifetime = kind == Kind.FLASH ? 8 : 15;
        moveAlongPath(0);
        rememberPosition();
    }

    private void rememberPosition() {
        xo = x;
        yo = y;
        zo = z;
    }

    private void moveAlongPath(double t) {
        if (kind == Kind.TRANSFER) {
            double arc = Math.sin(Math.PI * t);
            // Vertical neighbours need a sideways curve to clear the solid blocks.
            double bend = Math.abs(dy) * .94 * arc;
            setPos(startX + dx * (1 - t) + bend, startY + dy * (1 - t)
                    + (1 - Math.abs(dy)) * (.53 * (1 - t) + .54 * arc), startZ + dz * (1 - t));
            quadSize = (float) (.16 * Math.min(1, (1 - t) * 4));
        } else if (kind == Kind.FLASH) {
            quadSize = (float) (.31 + t * .5);
            setAlpha((float) (1 - t));
        } else {
            double radius = kind == Kind.IN ? 1 - t : t;
            setPos(startX + dx * radius, startY + dy * radius - .12, startZ + dz * radius);
            quadSize = .115F;
            setAlpha((float) Math.min(1, (1 - t) * 3));
        }
    }

    @Override
    public void tick() {
        rememberPosition();
        if (++age >= lifetime) {
            remove();
            return;
        }
        moveAlongPath((double) age / lifetime);
        if (kind == Kind.TRANSFER && age % 3 == 0) {
            level.addParticle(new DustParticleOptions(new com.mojang.math.Vector3f(.12F, .95F, 1F), .45F), x, y, z, 0, 0, 0);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return kind == Kind.TRANSFER ? ParticleRenderType.TERRAIN_SHEET : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }
}
