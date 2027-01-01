package com.frostfirebloom.manaessencebridge;

import net.minecraft.world.entity.player.Player;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ResonanceParticles {
    private ResonanceParticles() {}

    static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ManaEssenceBridge.MODID);
    // The same event opens the rings in hand, even on minimal particle settings.
    public static final RegistryObject<SimpleParticleType> RELEASE =
            PARTICLES.register("resonance_release", () -> new SimpleParticleType(true));

    static void release(Level world, BlockPos pos, Player player, EssenceTier removed) {
        if (world instanceof ServerLevel) {
            // Count zero passes the three offsets directly to the factory. Split the
            // entity ID into two exact 16-bit values for the packet's float fields.
            int id = player.getId();
            ((ServerLevel) world).sendParticles(RELEASE.get(), pos.getX() + .5, pos.getY() + .45,
                    pos.getZ() + .5, 0, removed.getLevel(), id >>> 16, id & 0xFFFF, 1);
        }
    }
}
