package com.frostfirebloom.manaessencebridge;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import vazkii.botania.api.subtile.TileEntityGeneratingFlower;
import vazkii.botania.api.subtile.RadiusDescriptor;

/**
 * Пчелоцвет: пчёлы опыляют его как обычный цветок (он в теге
 * minecraft:flowers, вместе с парящим вариантом), и за каждое опыление
 * цветок даёт 400 маны.
 *
 * Опыление засчитывается, когда пчела, выбравшая этот цветок, набрала нектар;
 * метка на пчеле не даёт засчитать один нектар дважды и снимается, когда
 * пчела сдаст его в улей. Чтобы рой из десятков пчёл не превратил цветок
 * в мощный генератор, после опыления он 40 секунд отдыхает: пчёлы его
 * по-прежнему опыляют, но маны не прибавится. В среднем - 10 маны в секунду.
 */
public class BumblebloomBlockEntity extends TileEntityGeneratingFlower implements FlowerStatus {

    private static final int COLOR = 0xF0C030;
    private static final String POLLINATED = ManaEssenceBridge.MODID + ":pollinated";
    private static final String TAG_COOLDOWN = "cooldown";

    private int cooldown;

    public BumblebloomBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.BUMBLEBLOOM_BE.get(), pos, state);
        // парящий вариант: Botania после загрузки отмечает только свои парящие блоки
        setFloating(FloatingManaFlowerBlock.isFloating(state));
    }

    @Override
    public void tickFlower() {
        super.tickFlower();
        Level level = getLevel();
        if (level != null && level.isClientSide) {
            if (ticksExisted % 5 == 0) {
                visitor = !level.getEntitiesOfClass(Bee.class, new AABB(getBlockPos()).inflate(2), Bee::isAlive).isEmpty();
            }
            previousOpening = opening;
            opening = visitor ? Math.min(10, opening + 1) : Math.max(0, opening - 1);
            if (bloomAge < BLOOM_TICKS) bloomAge++;
            if (cooldown > 0) cooldown--;
        }
        if (!(level instanceof ServerLevel)) {
            return;
        }
        if (cooldown > 0) {
            cooldown--;
        }
        if (ticksExisted % 5 != 0) {
            return;
        }
        BlockPos self = getBlockPos();
        for (Bee bee : level.getEntitiesOfClass(Bee.class, new AABB(self).inflate(2))) {
            CompoundTag data = bee.getPersistentData();
            if (!bee.hasNectar()) {
                data.remove(POLLINATED);
                continue;
            }
            if (data.contains(POLLINATED, Tag.TAG_BYTE) || !self.equals(bee.getSavedFlowerPos())) {
                continue;
            }
            data.putBoolean(POLLINATED, true);
            if (cooldown > 0 || getMana() + BridgeConfig.bumblebloomMana() > maxMana()) {
                continue;
            }
            addMana(BridgeConfig.bumblebloomMana());
            cooldown = BridgeConfig.bumblebloomCooldownSeconds() * 20;
            recoveryTicks = cooldown;
            sendBloom = true;
            try {
                sync();
            } finally {
                sendBloom = false;
            }
            setChanged();
            ((ServerLevel) level).sendParticles(ParticleTypes.FALLING_NECTAR,
                    self.getX() + 0.5, self.getY() + 0.6, self.getZ() + 0.5, 8, 0.25, 0.2, 0.25, 0.0);
        }
    }

    @Override
    public void writeToPacketNBT(CompoundTag tag) {
        super.writeToPacketNBT(tag);
        tag.putInt(TAG_COOLDOWN, cooldown);
        tag.putInt(TAG_RECOVERY, recoveryTicks);
        if (sendBloom) tag.putBoolean("bloomFlash", true);
    }

    @Override
    public void readFromPacketNBT(CompoundTag tag) {
        super.readFromPacketNBT(tag);
        cooldown = tag.getInt(TAG_COOLDOWN);
        recoveryTicks = tag.contains(TAG_RECOVERY) ? tag.getInt(TAG_RECOVERY) : BridgeConfig.bumblebloomCooldownSeconds() * 20;
        if (tag.getBoolean("bloomFlash")) bloomAge = 0;
    }

    /** Буфер маны под настройки конфига. */
    private static int maxMana() {
        return Math.max(1000, BridgeConfig.bumblebloomMana() * 2);
    }

    /** Состояние для Jade и TOP. */
    @Override
    public java.util.List<net.minecraft.network.chat.Component> statusLines() {
        return java.util.Collections.singletonList(cooldown > 0
                ? new TranslatableComponent("status.manaessencebridge.resting", (cooldown + 19) / 20)
                : new TranslatableComponent("status.manaessencebridge.wait_bees"));
    }

    @Override
    public int getMaxMana() {
        return maxMana();
    }

    @Override
    public int getColor() {
        return COLOR;
    }

    @Override
    public RadiusDescriptor getRadius() {
        return RadiusDescriptor.Rectangle.square(getEffectivePos(), 2);
    }

    private static final String TAG_RECOVERY = "nectarRecovery";
    public static final int BLOOM_TICKS = 30;
    private int recoveryTicks;
    private boolean sendBloom;
    private int bloomAge = BLOOM_TICKS;
    private boolean visitor;
    private int opening;
    private int previousOpening;
    public float opening(float partial) {
        return (previousOpening + (opening - previousOpening) * partial) / 10F;
    }

    public float bloomAge(float partial) {
        return bloomAge + partial;
    }

    public float nectarLevel(float partial) {
        if (cooldown <= 0 || recoveryTicks <= 0) return 1;
        float refill = 1 - (cooldown - partial) / recoveryTicks;
        return Math.max(refill, 1 - bloomAge(partial) / 7);
    }
}
