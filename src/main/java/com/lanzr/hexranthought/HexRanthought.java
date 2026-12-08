package com.lanzr.hexranthought;

import at.petrak.hexcasting.api.casting.ActionRegistryEntry;
import at.petrak.hexcasting.api.casting.math.HexDir;
import at.petrak.hexcasting.api.casting.math.HexPattern;
import at.petrak.hexcasting.common.lib.hex.HexActions;
import com.lanzr.hexranthought.blocks.AmethystGeneratorBlock;
import com.lanzr.hexranthought.blocks.AmethystGeneratorBlockEntity;
import com.lanzr.hexranthought.casting.SwapEntitiesAction;
import com.lanzr.hexranthought.casting.EchoPoseAction;
import com.lanzr.hexranthought.casting.SwapEffectsAction;
import com.lanzr.hexranthought.casting.SwapBlocksAction;
import com.lanzr.hexranthought.casting.KillPhantomAction;
import com.lanzr.hexranthought.casting.ThaumicShockAction;
import com.lanzr.hexranthought.casting.SparkAction;
import com.lanzr.hexranthought.casting.SpatialBladeAction;
import com.lanzr.hexranthought.casting.ProjectileCastingAction;
import com.lanzr.hexranthought.entities.LightningRodArrow;
import com.lanzr.hexranthought.items.EchoArtifactItem;
import com.lanzr.hexranthought.items.KatanaItem;
import com.lanzr.hexranthought.network.ArcNetwork;
import com.lanzr.hexranthought.network.KatanaNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.network.chat.Component;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;

@Mod(HexRanthought.ID)
public final class HexRanthought {
    public static final String ID = "hex_ranthought";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<AmethystGeneratorBlock> AMETHYST_GENERATOR = BLOCKS.register("amethyst_generator",
            () -> new AmethystGeneratorBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK)
                    .requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> AMETHYST_GENERATOR_ITEM = ITEMS.register("amethyst_generator",
            () -> new BlockItem(AMETHYST_GENERATOR.get(), new Item.Properties()));
    public static final RegistryObject<EchoArtifactItem> ECHO_ARTIFACT = ITEMS.register("echo_artifact",
            () -> new EchoArtifactItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<KatanaItem> KATANA = ITEMS.register("katana", KatanaItem::new);
    public static final RegistryObject<BlockEntityType<AmethystGeneratorBlockEntity>> AMETHYST_GENERATOR_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("amethyst_generator", () -> BlockEntityType.Builder.of(
                    AmethystGeneratorBlockEntity::new, AMETHYST_GENERATOR.get()).build(null));
    public static final RegistryObject<EntityType<LightningRodArrow>> LIGHTNING_ROD_ARROW =
            ENTITIES.register("lightning_rod_arrow", () -> EntityType.Builder.<LightningRodArrow>of(
                    LightningRodArrow::new, MobCategory.MISC).sized(0.5f, 0.5f)
                    .clientTrackingRange(4).updateInterval(20).build(ID + ":lightning_rod_arrow"));
    public static final RegistryObject<SoundEvent> THAUMIC_SHOCK_SOUND = SOUNDS.register("thaumic_shock",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ID, "thaumic_shock")));
    public static final RegistryObject<MobEffect> CHARGED = EFFECTS.register("charged",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x64D8FF) {});
    private static final RegistryObject<CreativeModeTab> TAB = TABS.register("general",
            () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.hex_ranthought.general"))
                    .icon(() -> AMETHYST_GENERATOR_ITEM.get().getDefaultInstance())
                    .displayItems((params, out) -> {
                        out.accept(AMETHYST_GENERATOR_ITEM.get());
                        out.accept(ECHO_ARTIFACT.get());
                        out.accept(KATANA.get());
                    }).build());

    public HexRanthought() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        SOUNDS.register(bus);
        EFFECTS.register(bus);
        TABS.register(bus);
        bus.addListener(this::registerActions);
        ArcNetwork.init();
        KatanaNetwork.init();
    }

    private void registerActions(RegisterEvent event) {
        if (!event.getRegistryKey().equals(HexActions.REGISTRY.key())) return;
        action(event, "swap_entities", "dwdeawdqawa", HexDir.EAST, new SwapEntitiesAction());
        action(event, "swap_effects", "waqdwaedw", HexDir.EAST, new SwapEffectsAction());
        // NBT: start_dir 0; angles [1, 1, 1, 1, 1, 4, 0, 2, 5, 5, 5, 5, 5].
        action(event, "swap_blocks", "eeeeeawdqqqqq", HexDir.NORTH_EAST, new SwapBlocksAction());
        action(event, "phantom_chicken", "qedaeawadeqaqedawaeqdq", HexDir.NORTH_EAST,
                new KillPhantomAction());
        action(event, "thaumic_shock", "adawqadewdad", HexDir.NORTH_EAST,
                new ThaumicShockAction());
        // NBT: start_dir 0; angles [2, 2, 0, 4, 2].
        action(event, "spark", "ddwad", HexDir.NORTH_EAST, new SparkAction());
        action(event, "projectile_cast", "weqaqewdwqade", HexDir.EAST,
                new ProjectileCastingAction());
        action(event, "echo_compass", "aqqqqwwaa", HexDir.NORTH_EAST,
                new EchoPoseAction(EchoPoseAction.Source.EYE_POSITION));
        action(event, "echo_sighting", "aqqqqwwwa", HexDir.NORTH_EAST,
                new EchoPoseAction(EchoPoseAction.Source.LOOK_DIRECTION));
        // NBT: start_dir 0; angles [0, 1, 5, 5, 5, 5, 5, 4, 0, 0, 0].
        action(event, "spatial_blade", "weqqqqqawww", HexDir.NORTH_EAST,
                new SpatialBladeAction());
    }

    private static void action(RegisterEvent event, String name, String angles, HexDir dir,
                               at.petrak.hexcasting.api.casting.castables.Action action) {
        event.register(HexActions.REGISTRY.key(), new ResourceLocation(ID, name),
                () -> new ActionRegistryEntry(HexPattern.fromAngles(angles, dir), action));
    }
}
