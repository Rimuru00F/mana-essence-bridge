package com.frostfirebloom.manaessencebridge;

import com.mojang.serialization.Codec;
import net.minecraft.item.ItemStack;
import net.minecraft.particles.BasicParticleType;
import net.minecraft.particles.ItemParticleData;
import net.minecraft.particles.ParticleType;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class SiphonParticles {
    private SiphonParticles() {}

    static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ManaEssenceBridge.MODID);
    public static final RegistryObject<BasicParticleType> SWITCH =
            PARTICLES.register("siphon_switch", () -> new BasicParticleType(false));
    public static final RegistryObject<ParticleType<ItemParticleData>> TRANSFER =
            PARTICLES.register("siphon_transfer", () -> new ParticleType<ItemParticleData>(
                    false, ItemParticleData.DESERIALIZER) {
                @Override
                public Codec<ItemParticleData> func_230522_e_() {
                    return ItemParticleData.func_239809_a_(this);
                }
            });

    // With count zero the vanilla packet sends one particle with exact velocity.
    // Use that vector for the switch polarity or the adjacent inventory offset.
    static void switched(World world, BlockPos pool, boolean enabled) {
        if (world instanceof ServerWorld) {
            ((ServerWorld) world).spawnParticle(SWITCH.get(), pool.getX() + .5, pool.getY() + .65,
                    pool.getZ() + .5, 0, 0, enabled ? 1 : -1, 0, 1);
        }
    }

    static void transfer(World world, BlockPos pool, Direction source, ItemStack taken) {
        if (world instanceof ServerWorld) {
            ItemParticleData data = new ItemParticleData(TRANSFER.get(), new ItemStack(taken.getItem()));
            ((ServerWorld) world).spawnParticle(data, pool.getX() + .5, pool.getY() + .48,
                    pool.getZ() + .5, 0, source.getXOffset(), source.getYOffset(), source.getZOffset(), 1);
        }
    }
}
