package com.chroniclesofsteel.block;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.client.ClientScreenOpener;
import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ItemChronicleData;
import com.chroniclesofsteel.data.ModDataComponents;
import com.chroniclesofsteel.data.SealedSoulData;
import com.chroniclesofsteel.event.ChronicleUpdater;
import com.chroniclesofsteel.item.ChroniclerTomeItem;
import com.chroniclesofsteel.item.MemoryShardItem;
import com.chroniclesofsteel.item.SmithingStampItem;
import com.chroniclesofsteel.registry.ModBlockEntities;
import com.chroniclesofsteel.registry.ModItems;
import com.chroniclesofsteel.ritual.MasterMarkService;
import com.chroniclesofsteel.ritual.RedemptionRitualService;
import com.chroniclesofsteel.ritual.TomeExportService;
import com.chroniclesofsteel.trait.BrokenRelicService;
import com.mojang.serialization.MapCodec;
import dev.elifian.chaoslib.common.api.particle.ChaosBreakParticleProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ChroniclerPedestalBlock extends BaseEntityBlock implements ChaosBreakParticleProvider {
    public static final IntegerProperty AURA_LIGHT = IntegerProperty.create("aura_light", 0, 12);
    public static final MapCodec<ChroniclerPedestalBlock> CODEC = simpleCodec(ChroniclerPedestalBlock::new);
    private static final ResourceLocation BREAK_PARTICLE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "textures/block/chronicler_pedestal_side.png");

    private static final VoxelShape SHAPE = Shapes.or(
            box(1, 0, 1, 15, 2, 15),
            box(2.5, 2, 2.5, 13.5, 4, 13.5),
            box(3.5, 4, 3.5, 12.5, 11, 12.5),
            box(1, 11, 1, 15, 16, 15)
    );

    public ChroniclerPedestalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(AURA_LIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AURA_LIGHT);
    }

    @Override
    public ResourceLocation getBreakParticleTexture(BlockState state, BlockGetter level, BlockPos pos) {
        return BREAK_PARTICLE_TEXTURE;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChroniclerPedestalBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return createTickerHelper(type, ModBlockEntities.CHRONICLER_PEDESTAL.get(), ChroniclerPedestalBlockEntity::clientTick);
        }
        return null;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof ChroniclerPedestalBlockEntity pedestal && !pedestal.getDisplayedItem().isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, pedestal.getDisplayedItem());
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        if (!(level.getBlockEntity(pos) instanceof ChroniclerPedestalBlockEntity pedestal)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        ItemStack pedestalItem = pedestal.getDisplayedItem();
        if (stack.getItem() instanceof MemoryShardItem) {
            if (pedestalItem.isEmpty()) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (stack.has(ModDataComponents.SEALED_SOUL.get()) && !ChronicleEligibility.isEligible(pedestalItem)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (level instanceof ServerLevel serverLevel) {
                handleSoulTransfer(serverLevel, pos, player, hand, stack, pedestal, pedestalItem);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!pedestalItem.isEmpty()) {
            if (stack.getItem() instanceof SmithingStampItem) {
                if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                    if (MasterMarkService.applyStamp(serverLevel, pos, serverPlayer, stack, pedestalItem, pedestal::setDisplayedItem)) {
                        pedestal.triggerRitualBurst(serverLevel);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            if (stack.getItem() instanceof ChroniclerTomeItem) {
                if (!pedestalItem.has(ModDataComponents.CHRONICLE.get())) {
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
                if (!level.isClientSide()) {
                    ItemStack book = TomeExportService.exportItemToBook(pedestalItem, player.getGameProfile().getName());
                    if (!book.isEmpty()) {
                        if (!player.isCreative()) {
                            stack.shrink(1);
                        }
                        player.getInventory().placeItemBackInInventory(book);
                        level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0f, 1.0f);
                        level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.7f, 1.2f);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
            if (hand == InteractionHand.MAIN_HAND && RedemptionRitualService.canTriggerWithHands(stack, player.getOffhandItem())) {
                ItemChronicleData data = pedestalItem.get(ModDataComponents.CHRONICLE.get());
                if (RedemptionRitualService.hasCursedTraits(data)) {
                    if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                        if (RedemptionRitualService.performRedemption(
                                serverLevel,
                                pos,
                                serverPlayer,
                                stack,
                                player.getOffhandItem(),
                                pedestalItem,
                                pedestal::setDisplayedItem
                        )) {
                            pedestal.triggerRitualBurst(serverLevel);
                        }
                    }
                    return ItemInteractionResult.sidedSuccess(level.isClientSide());
                }
            }
            if (BrokenRelicService.isBroken(pedestalItem) && isPedestalRepairCatalyst(pedestalItem, stack)) {
                if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                    performPedestalRepair(serverLevel, pos, serverPlayer, stack, pedestal, pedestalItem);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        if (pedestalItem.isEmpty() && ChronicleEligibility.isEligible(stack)) {
            if (!level.isClientSide()) {
                ItemStack placed = player.isCreative() ? stack.copyWithCount(1) : stack.split(1);
                pedestal.setDisplayedItem(placed);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit
    ) {
        if (!(level.getBlockEntity(pos) instanceof ChroniclerPedestalBlockEntity pedestal) || pedestal.getDisplayedItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                ItemStack returned = pedestal.getDisplayedItem().copy();
                pedestal.setDisplayedItem(ItemStack.EMPTY);
                player.getInventory().placeItemBackInInventory(returned);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (level.isClientSide()) {
            ClientScreenOpener.openPedestalChronicle(pedestal.getDisplayedItem(), pos);
        }
        return InteractionResult.SUCCESS;
    }

    private static void handleSoulTransfer(
            ServerLevel level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            ItemStack shardStack,
            ChroniclerPedestalBlockEntity pedestal,
            ItemStack pedestalItem
    ) {
        long day = ChronicleUpdater.currentDay(level);
        String dimId = ChronicleUpdater.dimensionId(level);
        SealedSoulData sealed = shardStack.get(ModDataComponents.SEALED_SOUL.get());

        if (sealed != null) {
            ItemChronicleData infused = sealed.chronicle().withTransferredSoul(pedestalItem, sealed.sourceItemName(), day, dimId);
            ItemStack updatedPedestalItem = pedestalItem.copy();
            updatedPedestalItem.set(ModDataComponents.CHRONICLE.get(), infused);
            pedestal.setDisplayedItem(updatedPedestalItem);
            if (!player.isCreative()) {
                shardStack.shrink(1);
            }
            spawnTransferBurst(level, pos);
            pedestal.triggerRitualBurst(level);
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7f, 1.1f);
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8f, 1.2f);
            player.displayClientMessage(
                    Component.translatable("chronicle.message.soul_transfer_success", Component.literal(sealed.sourceItemName()), pedestalItem.getHoverName()),
                    true
            );
            return;
        }

        int cost = ModCommonConfig.soulTransferXpLevelCost();
        if (!player.isCreative() && player.experienceLevel < cost) {
            player.displayClientMessage(Component.translatable("chronicle.message.soul_transfer_no_xp", cost), true);
            return;
        }

        ItemChronicleData sourceData = pedestalItem.get(ModDataComponents.CHRONICLE.get());
        if (sourceData == null) {
            sourceData = ItemChronicleData.create(player.getGameProfile().getName(), day, dimId);
        }
        String sourceName = pedestalItem.getHoverName().getString();
        ItemStack offhand = player.getOffhandItem();

        if (hand == InteractionHand.MAIN_HAND && !offhand.isEmpty() && ChronicleEligibility.isEligible(offhand)) {
            if (!offhand.has(ModDataComponents.CHRONICLE.get())) {
                offhand.set(ModDataComponents.CHRONICLE.get(), ItemChronicleData.create(player.getGameProfile().getName(), day, dimId));
            }
            ItemChronicleData transferred = sourceData.withTransferredSoul(offhand, sourceName, day, dimId);
            offhand.set(ModDataComponents.CHRONICLE.get(), transferred);
            pedestal.setDisplayedItem(ItemStack.EMPTY);
            if (!player.isCreative()) {
                shardStack.shrink(1);
                if (cost > 0) {
                    player.giveExperienceLevels(-cost);
                }
            }
            spawnTransferBurst(level, pos);
            pedestal.triggerRitualBurst(level);
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7f, 1.1f);
            level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 0.9f, 1.2f);
            player.displayClientMessage(
                    Component.translatable("chronicle.message.soul_transfer_success", pedestalItem.getHoverName(), offhand.getHoverName()),
                    true
            );
            return;
        }

        if (!player.isCreative() && cost > 0) {
            player.giveExperienceLevels(-cost);
        }
        SealedSoulData newSealed = new SealedSoulData(sourceData, sourceName);
        if (shardStack.getCount() == 1) {
            shardStack.set(ModDataComponents.SEALED_SOUL.get(), newSealed);
        } else {
            shardStack.shrink(1);
            ItemStack sealedShard = new ItemStack(ModItems.MEMORY_SHARD.get());
            sealedShard.set(ModDataComponents.SEALED_SOUL.get(), newSealed);
            player.getInventory().placeItemBackInInventory(sealedShard);
        }
        pedestal.setDisplayedItem(ItemStack.EMPTY);
        spawnTransferBurst(level, pos);
        pedestal.triggerRitualBurst(level);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7f, 1.1f);
        level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 0.9f, 1.2f);
        player.displayClientMessage(
                Component.translatable("chronicle.message.soul_sealed", pedestalItem.getHoverName()),
                true
        );
    }

    private static boolean isPedestalRepairCatalyst(ItemStack relic, ItemStack catalyst) {
        if (catalyst.isEmpty()) {
            return false;
        }
        return relic.getItem().isValidRepairItem(relic, catalyst)
                || catalyst.is(Items.AMETHYST_SHARD)
                || catalyst.is(Items.GOLD_INGOT);
    }

    private static void performPedestalRepair(
            ServerLevel level,
            BlockPos pos,
            ServerPlayer player,
            ItemStack catalyst,
            ChroniclerPedestalBlockEntity pedestal,
            ItemStack pedestalItem
    ) {
        ItemStack repaired = pedestalItem.copy();
        int maxDamage = repaired.getMaxDamage();
        int restore = Math.max(1, (int) Math.round(maxDamage * ModCommonConfig.pedestalRepairPercent()));
        repaired.setDamageValue(Math.max(0, repaired.getDamageValue() - restore));
        BrokenRelicService.restoreIfRepaired(repaired, player, level);
        ItemChronicleData data = repaired.get(ModDataComponents.CHRONICLE.get());
        if (data != null) {
            repaired.set(ModDataComponents.CHRONICLE.get(), data.withRepair());
        }
        pedestal.setDisplayedItem(repaired);
        if (!player.isCreative()) {
            catalyst.shrink(1);
        }
        pedestal.triggerRitualBurst(level);
        level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5, 24, 0.3, 0.3, 0.3, 0.4);
        level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5, 12, 0.25, 0.25, 0.25, 0.05);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.75f, 1.15f);
    }

    private static void spawnTransferBurst(ServerLevel level, BlockPos pos) {
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 1.15;
        double cz = pos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, cx, cy, cz, 20, 0.25, 0.25, 0.25, 0.04);
        level.sendParticles(ParticleTypes.ENCHANT, cx, cy, cz, 30, 0.35, 0.35, 0.35, 0.5);
    }
}
