package com.radient.tensuraacadamia.ability.extra.cloning;

import com.radient.tensuraacadamia.TensuraAcadamia;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;


@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public final class CloningRegistry {


    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> QUIRK = DeferredHolder.create(Registries.DATA_COMPONENT_TYPE, id("quirk"));

    public static final DeferredHolder<FluidType, FluidType> INCUBATION_TYPE = DeferredHolder.create(NeoForgeRegistries.Keys.FLUID_TYPES, id("incubation_fluid"));
    public static final DeferredHolder<Fluid, BaseFlowingFluid> INCUBATION_FLUID = DeferredHolder.create(Registries.FLUID, id("incubation_fluid"));
    public static final DeferredHolder<Fluid, BaseFlowingFluid> FLOWING_INCUBATION_FLUID = DeferredHolder.create(Registries.FLUID, id("flowing_incubation_fluid"));
    public static final DeferredHolder<Block, LiquidBlock> INCUBATION_BLOCK = DeferredHolder.create(Registries.BLOCK, id("incubation_fluid"));
    public static final DeferredHolder<Item, BucketItem> INCUBATION_BUCKET = DeferredHolder.create(Registries.ITEM, id("incubation_fluid_bucket"));

    public static final DeferredHolder<Block, DnaSequencerBlock> DNA_SEQUENCER = DeferredHolder.create(Registries.BLOCK, id("dna_sequencer"));
    public static final DeferredHolder<Item, BlockItem> DNA_SEQUENCER_ITEM = DeferredHolder.create(Registries.ITEM, id("dna_sequencer"));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DnaSequencerBlockEntity>> DNA_SEQUENCER_ENTITY = DeferredHolder.create(Registries.BLOCK_ENTITY_TYPE, id("dna_sequencer"));
    public static final DeferredHolder<MenuType<?>, MenuType<DnaSequencerMenu>> DNA_SEQUENCER_MENU = DeferredHolder.create(Registries.MENU, id("dna_sequencer"));

    public static final DeferredHolder<Item, QuirkDnaItem> QUIRK_DNA = DeferredHolder.create(Registries.ITEM, id("quirk_dna"));
    public static final DeferredHolder<Item, ClonedQuirkItem> CLONED_QUIRK = DeferredHolder.create(Registries.ITEM, id("cloned_quirk"));

    private CloningRegistry() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, path);
    }

    private static BaseFlowingFluid.Properties fluid() {
        return new BaseFlowingFluid.Properties(INCUBATION_TYPE, INCUBATION_FLUID, FLOWING_INCUBATION_FLUID).bucket(INCUBATION_BUCKET).block(INCUBATION_BLOCK);
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.DATA_COMPONENT_TYPE, QUIRK.getId(), () -> DataComponentType.<ResourceLocation>builder()
                .persistent(ResourceLocation.CODEC)
                .networkSynchronized(ResourceLocation.STREAM_CODEC)
                .build());

        event.register(NeoForgeRegistries.Keys.FLUID_TYPES, INCUBATION_TYPE.getId(), IncubationFluidType::new);
        event.register(Registries.FLUID, INCUBATION_FLUID.getId(), () -> new BaseFlowingFluid.Source(fluid()));
        event.register(Registries.FLUID, FLOWING_INCUBATION_FLUID.getId(), () -> new BaseFlowingFluid.Flowing(fluid()));

        event.register(Registries.BLOCK, INCUBATION_BLOCK.getId(), () -> new LiquidBlock(INCUBATION_FLUID.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_GREEN)));
        event.register(Registries.BLOCK, DNA_SEQUENCER.getId(), () -> new DnaSequencerBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.5F, 6.0F)
                .sound(SoundType.METAL)));

        event.register(Registries.ITEM, INCUBATION_BUCKET.getId(), () -> new BucketItem(INCUBATION_FLUID.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
        event.register(Registries.ITEM, DNA_SEQUENCER_ITEM.getId(), () -> new BlockItem(DNA_SEQUENCER.get(), new Item.Properties()));
        event.register(Registries.ITEM, QUIRK_DNA.getId(), () -> new QuirkDnaItem(new Item.Properties()));
        event.register(Registries.ITEM, CLONED_QUIRK.getId(), () -> new ClonedQuirkItem(new Item.Properties().stacksTo(1)));

        event.register(Registries.BLOCK_ENTITY_TYPE, DNA_SEQUENCER_ENTITY.getId(), () -> BlockEntityType.Builder.of(DnaSequencerBlockEntity::new, DNA_SEQUENCER.get()).build(null));
        event.register(Registries.MENU, DNA_SEQUENCER_MENU.getId(), () -> IMenuTypeExtension.create(DnaSequencerMenu::new));
    }

    @SubscribeEvent
    public static void addToTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(DNA_SEQUENCER_ITEM.get());
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(INCUBATION_BUCKET.get());
        }
    }

}
