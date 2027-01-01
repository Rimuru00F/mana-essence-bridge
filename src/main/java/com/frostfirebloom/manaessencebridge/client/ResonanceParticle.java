package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.EssenceTier;
import com.frostfirebloom.manaessencebridge.ModItems;
import com.frostfirebloom.manaessencebridge.ResonanceParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.IParticleRenderType;
import net.minecraft.client.particle.SpriteTexturedParticle;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.client.event.ParticleFactoryRegisterEvent;

public final class ResonanceParticle extends SpriteTexturedParticle {
    private final Vector3d start;
    private final Vector3d travel;

    public static void register(ParticleFactoryRegisterEvent event) {
        Minecraft mc = Minecraft.getInstance();
        mc.particles.registerFactory(ResonanceParticles.RELEASE.get(), (data, world, x, y, z, tier, hi, lo) -> {
            EssenceTier removed = EssenceTier.byLevel((int) tier);
            if (removed == null) return null;
            int owner = ((int) hi << 16) | (int) lo;
            if (mc.player != null && mc.player.getEntityId() == owner) {
                ResonanceRenderer.onRelease(world, removed);
            }
            return new ResonanceParticle(world, x, y, z, removed, owner);
        });
    }

    private ResonanceParticle(ClientWorld world, double x, double y, double z, EssenceTier tier, int owner) {
        super(world, x, y, z);
        start = new Vector3d(x, y, z);
        Entity player = world.getEntityByID(owner);
        travel = player == null ? new Vector3d(0, .5, 0)
                : player.getEyePosition(1).subtract(start).scale(.64);
        setSprite(Minecraft.getInstance().getItemRenderer().getItemModelWithOverrides(
                new ItemStack(ModItems.getCatalyst(tier).get()), world, null).getParticleTexture());
        maxAge = 24;
        canCollide = false;
        particleScale = .18F;
    }

    @Override
    public void tick() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (++age >= maxAge) {
            setExpired();
            return;
        }
        double t = age / (double) maxAge;
        Vector3d p = start.add(travel.scale(t * t * t));
        setPosition(p.x, p.y + .66 * Math.sin(Math.PI * t), p.z);
        particleScale = (float) (.19 * Math.min(1, (1 - t) * 2.2));
    }

    @Override
    public IParticleRenderType getRenderType() {
        return IParticleRenderType.TERRAIN_SHEET;
    }

    @Override
    protected int getBrightnessForRender(float partialTick) {
        return 0xF000F0;
    }
}
