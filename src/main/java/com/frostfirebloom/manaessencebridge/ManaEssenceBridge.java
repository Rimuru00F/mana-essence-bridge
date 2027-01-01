package com.frostfirebloom.manaessencebridge;

import com.frostfirebloom.manaessencebridge.client.ClientHudHandler;
import com.frostfirebloom.manaessencebridge.compat.TopIntegration;
import com.frostfirebloom.manaessencebridge.client.ClientTooltipHandler;
import com.frostfirebloom.manaessencebridge.client.FlowerRenderLayers;
import com.frostfirebloom.manaessencebridge.client.CondenserRenderer;
import com.frostfirebloom.manaessencebridge.client.LedgerRenderer;
import com.frostfirebloom.manaessencebridge.client.ExpanderRenderer;
import com.frostfirebloom.manaessencebridge.client.BoltbloomRenderer;
import com.frostfirebloom.manaessencebridge.client.ReaperbloomRenderer;
import com.frostfirebloom.manaessencebridge.client.EssentideRenderer;
import com.frostfirebloom.manaessencebridge.client.MysticarnationRenderer;
import com.frostfirebloom.manaessencebridge.client.WardeniaRenderer;
import com.frostfirebloom.manaessencebridge.client.MelodiaRenderer;
import com.frostfirebloom.manaessencebridge.client.BrookbellRenderer;
import com.frostfirebloom.manaessencebridge.client.BumblebloomRenderer;
import com.frostfirebloom.manaessencebridge.client.SiphonParticle;
import com.frostfirebloom.manaessencebridge.client.SiphonRenderer;
import com.frostfirebloom.manaessencebridge.client.ResonanceParticle;
import com.frostfirebloom.manaessencebridge.client.ResonanceRenderer;
import com.frostfirebloom.manaessencebridge.client.CatalystRenderer;
import com.frostfirebloom.manaessencebridge.client.CondensationLensRenderer;
import com.frostfirebloom.manaessencebridge.client.PoolGlowHandler;
import com.frostfirebloom.manaessencebridge.client.SeasonalPoolRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Frostfire Bloom - Mana Essence Bridge
 *
 * Аддон, который добавляет двусторонний конвертер между маной Botania
 * и эссенциями Mystical Agriculture всех пяти тиров.
 *
 * Логика намеренно НЕ использует Mixin (учитывая опыт крашей в сборке
 * из-за конфликтов миксинов Create/Rubidium/Cold Sweat) - вся интеграция
 * идёт через официальный публичный API Botania (IManaPool, ISparkAttachable)
 * и обычные forge-события, без правки байткода сторонних модов.
 */
@Mod(ManaEssenceBridge.MODID)
public class ManaEssenceBridge {

    public static final String MODID = "manaessencebridge";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public ManaEssenceBridge() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // Конфиг с балансом - правится в config/manaessencebridge-common.toml
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, BridgeConfig.COMMON_SPEC);

        // Регистрация предметов
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.BLOCK_ENTITIES.register(modEventBus);
        modEventBus.addListener(this::enqueueImc);
        modEventBus.addListener(ManaFertilizerItem::onCommonSetup);
        ModItems.ITEMS.register(modEventBus);
        ModEffects.EFFECTS.register(modEventBus);
        LanternSpirit.TYPES.register(modEventBus);
        SiphonParticles.PARTICLES.register(modEventBus);
        ResonanceParticles.PARTICLES.register(modEventBus);

        // Регистрация обработчика способности (капабилити) для маны-пулов
        modEventBus.addListener(ModCapabilities::onCommonSetup);

        // Сетевой канал: досылаем клиенту тир пула для HUD
        ModNetwork.register();

        // Обработчики игровых событий
        MinecraftForge.EVENT_BUS.register(new CatalystInteractionHandler());
        MinecraftForge.EVENT_BUS.register(new CapabilityAttachHandler());
        MinecraftForge.EVENT_BUS.register(new ChunkSyncHandler());
        MinecraftForge.EVENT_BUS.register(new GateSyncHandler());
        MinecraftForge.EVENT_BUS.register(new PoolDropHandler());
        MinecraftForge.EVENT_BUS.register(new PoolAutoPull());
        MinecraftForge.EVENT_BUS.register(new CakeDay());
        MinecraftForge.EVENT_BUS.register(new SnowGlobeEvents());
        MinecraftForge.EVENT_BUS.register(SoulLanternEvents.INSTANCE);
        MinecraftForge.EVENT_BUS.register(new SoulLanternRitual());
        MinecraftForge.EVENT_BUS.addListener(SnowGlobePassives::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(WardeniaBlockEntity::onTrample);
        MinecraftForge.EVENT_BUS.addListener(WardeniaBlockEntity::onExplosionStart);
        MinecraftForge.EVENT_BUS.addListener(WardeniaBlockEntity::onExplosionDetonate);
        // Пояс Стражении - после цветка: взрыв, погашенный цветком, сюда уже не дойдёт
        MinecraftForge.EVENT_BUS.addListener(WardeniaBeltItem::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(WardeniaBeltItem::onExplosionStart);
        MinecraftForge.EVENT_BUS.addListener(WardeniaBeltItem::onTrample);
        MinecraftForge.EVENT_BUS.addListener(MelodiaBlockEntity::onNote);
        MinecraftForge.EVENT_BUS.addListener(BoltbloomBlockEntity::onEntityJoin);
        MinecraftForge.EVENT_BUS.addListener(BirthdayCheerEffect::onManaDiscount);
        MinecraftForge.EVENT_BUS.addListener(BridgeCommand::register);
        MinecraftForge.EVENT_BUS.addListener(PoolLedger::onServerTick);
        MinecraftForge.EVENT_BUS.addListener(ExpanderCrystalBlockEntity::onChunkLoad);
        MinecraftForge.EVENT_BUS.addListener(PoolNetwork::onWorldTick);
        MinecraftForge.EVENT_BUS.addListener(PoolExchange::onAddReloadListeners);
        MinecraftForge.EVENT_BUS.addListener(PoolExchange::onDatapackSync);

        // The One Probe узнаёт о нас через IMC. Проверка ModList не только
        // ради вежливости: без неё класс интеграции подтянул бы за собой
        // классы TOP, которых в сборке может не быть.
        // Jade же находит свой плагин сама, по аннотации.
        if (ModList.get().isLoaded("theoneprobe")) {
            TopIntegration.register();
        }

        // HUD существует только на клиенте - на сервере класс даже не грузится
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> {
                    MinecraftForge.EVENT_BUS.register(new ClientHudHandler());
                    MinecraftForge.EVENT_BUS.register(new ClientTooltipHandler());
                    MinecraftForge.EVENT_BUS.register(new PoolGlowHandler());
                    MinecraftForge.EVENT_BUS.register(new SeasonalPoolRenderer());
                    modEventBus.addListener(SeasonalPoolRenderer::registerModels);
                    modEventBus.addListener(com.frostfirebloom.manaessencebridge.client.SoulLanternRenderer::registerModels);
                    modEventBus.addListener(com.frostfirebloom.manaessencebridge.client.SoulLanternRenderer::setup);
                    MinecraftForge.EVENT_BUS.addListener(com.frostfirebloom.manaessencebridge.client.SoulLanternRenderer::tick);
                    modEventBus.addListener(FlowerRenderLayers::onClientSetup);
                    modEventBus.addListener(CondenserRenderer::registerModels);
                    modEventBus.addListener(LedgerRenderer::registerModels);
                    modEventBus.addListener(ExpanderRenderer::registerModels);
                    modEventBus.addListener(BoltbloomRenderer::registerModels);
                    modEventBus.addListener(ReaperbloomRenderer::registerModels);
                    modEventBus.addListener(EssentideRenderer::registerModels);
                    modEventBus.addListener(MysticarnationRenderer::registerModels);
                    modEventBus.addListener(WardeniaRenderer::registerModels);
                    modEventBus.addListener(MelodiaRenderer::registerModels);
                    modEventBus.addListener(BrookbellRenderer::registerModels);
                    modEventBus.addListener(BumblebloomRenderer::registerModels);
                    modEventBus.addListener(SiphonRenderer::registerModels);
                    modEventBus.addListener(SiphonParticle::register);
                    modEventBus.addListener(ResonanceRenderer::registerModels);
                    modEventBus.addListener(CatalystRenderer::registerModels);
                    modEventBus.addListener(CondensationLensRenderer::registerModels);
                    modEventBus.addListener(ResonanceParticle::register);
                    MinecraftForge.EVENT_BUS.addListener(ExpanderRenderer::onClientTick);
                    MinecraftForge.EVENT_BUS.addListener(ExpanderRenderer::finishHalos);
                    MinecraftForge.EVENT_BUS.addListener(ExpanderRenderer::onUnload);
                });

        LOGGER.info("Mana Essence Bridge loaded - the bridge between Botania and Mystical Agriculture is ready");
    }

    /**
     * Carry On перехватывает Shift+ПКМ пустыми руками по любому блоку с
     * блок-сущностью и уносит блок - наш конденсатор этот клик просто не
     * получал. Просим Carry On его не трогать; если Carry On в сборке нет,
     * сообщение молча пропадёт. Пулы Botania у Carry On и так в чёрном списке.
     */
    private void enqueueImc(InterModEnqueueEvent event) {
        // слот пояса для Пояса Стражении (Botania тоже его заводит - повтор безвреден)
        InterModComms.sendTo(top.theillusivec4.curios.api.CuriosApi.MODID,
                top.theillusivec4.curios.api.SlotTypeMessage.REGISTER_TYPE,
                () -> top.theillusivec4.curios.api.SlotTypePreset.BELT.getMessageBuilder().build());
        InterModComms.sendTo(top.theillusivec4.curios.api.CuriosApi.MODID,
                top.theillusivec4.curios.api.SlotTypeMessage.REGISTER_TYPE,
                () -> top.theillusivec4.curios.api.SlotTypePreset.CHARM.getMessageBuilder().build());
        InterModComms.sendTo("carryon", "blacklistBlock",
                () -> ModBlocks.ESSENCE_CONDENSER.getId().toString());
    }
}
