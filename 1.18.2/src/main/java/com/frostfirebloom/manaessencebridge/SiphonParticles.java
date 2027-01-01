package com.frostfirebloom.manaessencebridge;

import com.mojang.serialization.Codec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class SiphonParticles {
    private SiphonParticles() {}

    static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ManaEssenceBridge.MODID);
    public static final RegistryObject<SimpleParticleType> SWITCH =
            PARTICLES.register("siphon_switch", () -> new SimpleParticleType(false));
    public static final RegistryObject<ParticleType<ItemParticleOption>> TRANSFER =
            PARTICLES.register("siphon_transfer", () -> new ParticleType<ItemParticleOption>(
                    false, ItemParticleOption.DESERIALIZER) {
                @Override
                public Codec<ItemParticleOption> codec() {
                    return ItemParticleOption.codec(this);
                }
            });

    // With count zero the vanilla packet sends one particle with exact velocity.
    // Use that vector for the switch polarity or the adjacent inventory offset.
    static void switched(Level world, BlockPos pool, boolean enabled) {
        if (world instanceof ServerLevel) {
            ((ServerLevel) world).sendParticles(SWITCH.get(), pool.getX() + .5, pool.getY() + .65,
                    pool.getZ() + .5, 0, 0, enabled ? 1 : -1, 0, 1);
        }
    }

    static void transfer(Level world, BlockPos pool, Direction source, ItemStack taken) {
        if (world instanceof ServerLevel) {
            ItemParticleOption data = new ItemParticleOption(TRANSFER.get(), new ItemStack(taken.getItem()));
            ((ServerLevel) world).sendParticles(data, pool.getX() + .5, pool.getY() + .48,
                    pool.getZ() + .5, 0, source.getStepX(), source.getStepY(), source.getStepZ(), 1);
        }
    }
}
