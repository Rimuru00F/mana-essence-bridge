package com.frostfirebloom.manaessencebridge.client;

import com.frostfirebloom.manaessencebridge.EssenceTier;
import com.frostfirebloom.manaessencebridge.ModItems;
import com.frostfirebloom.manaessencebridge.ResonanceParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ParticleFactoryRegisterEvent;

public final class ResonanceParticle extends TextureSheetParticle {
    private final Vec3 start;
    private final Vec3 travel;

    public static void register(ParticleFactoryRegisterEvent event) {
        Minecraft mc = Minecraft.getInstance();
        mc.particleEngine.register(ResonanceParticles.RELEASE.get(), (data, world, x, y, z, tier, hi, lo) -> {
            EssenceTier removed = EssenceTier.byLevel((int) tier);
            if (removed == null) return null;
            int owner = ((int) hi << 16) | (int) lo;
            if (mc.player != null && mc.player.getId() == owner) {
                ResonanceRenderer.onRelease(world, removed);
            }
            return new ResonanceParticle(world, x, y, z, removed, owner);
        });
    }

    private ResonanceParticle(ClientLevel world, double x, double y, double z, EssenceTier tier, int owner) {
        super(world, x, y, z);
        start = new Vec3(x, y, z);
        Entity player = world.getEntity(owner);
        travel = player == null ? new Vec3(0, .5, 0)
                : player.getEyePosition(1).subtract(start).scale(.64);
        setSprite(Minecraft.getInstance().getItemRenderer().getModel(
                new ItemStack(ModItems.getCatalyst(tier).get()), world, null, 0).getParticleIcon());
        lifetime = 24;
        hasPhysics = false;
        quadSize = .18F;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (++age >= lifetime) {
            remove();
            return;
        }
        double t = age / (double) lifetime;
        Vec3 p = start.add(travel.scale(t * t * t));
        setPos(p.x, p.y + .66 * Math.sin(Math.PI * t), p.z);
        quadSize = (float) (.19 * Math.min(1, (1 - t) * 2.2));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.TERRAIN_SHEET;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }
}
