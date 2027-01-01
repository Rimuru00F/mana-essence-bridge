package com.frostfirebloom.manaessencebridge;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particles.BasicParticleType;
import net.minecraft.particles.ParticleType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ResonanceParticles {
    private ResonanceParticles() {}

    static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ManaEssenceBridge.MODID);
    // The same event opens the rings in hand, even on minimal particle settings.
    public static final RegistryObject<BasicParticleType> RELEASE =
            PARTICLES.register("resonance_release", () -> new BasicParticleType(true));

    static void release(World world, BlockPos pos, PlayerEntity player, EssenceTier removed) {
        if (world instanceof ServerWorld) {
            // Count zero passes the three offsets directly to the factory. Split the
            // entity ID into two exact 16-bit values for the packet's float fields.
            int id = player.getEntityId();
            ((ServerWorld) world).spawnParticle(RELEASE.get(), pos.getX() + .5, pos.getY() + .45,
                    pos.getZ() + .5, 0, removed.getLevel(), id >>> 16, id & 0xFFFF, 1);
        }
    }
}
