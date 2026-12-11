package com.chroniclesofsteel.block;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.client.ClientScreenOpener;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.item.ChroniclerTomeItem;
import com.chroniclesofsteel.registry.ModBlockEntities;
import com.chroniclesofsteel.ritual.TomeExportService;
import com.mojang.serialization.MapCodec;
import dev.elifian.chaoslib.common.api.particle.ChaosBreakParticleProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ArmoryStandBlock extends BaseEntityBlock implements ChaosBreakParticleProvider {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty UNITY_LIT = BooleanProperty.create("unity_lit");
    public static final MapCodec<ArmoryStandBlock> CODEC = simpleCodec(ArmoryStandBlock::new);
    private static final ResourceLocation BREAK_PARTICLE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, "textures/block/armory_stand_base.png");

    private static final VoxelShape SHAPE_NS = Shapes.or(
            box(1, 0, 1, 15, 4, 15),
            box(5.5, 4, 5.5, 10.5, 24, 10.5),
            box(1, 16, 6, 15, 24, 10),
            box(5, 24, 5, 11, 32, 11)
    );

    private static final VoxelShape SHAPE_EW = Shapes.or(
            box(1, 0, 1, 15, 4, 15),
            box(5.5, 4, 5.5, 10.5, 24, 10.5),
            box(6, 16, 1, 10, 24, 15),
            box(5, 24, 5, 11, 32, 11)
    );

    public ArmoryStandBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(UNITY_LIT, false));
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
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UNITY_LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? SHAPE_EW : SHAPE_NS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArmoryStandBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return createTickerHelper(type, ModBlockEntities.ARMORY_STAND.get(), ArmoryStandBlockEntity::clientTick);
        }
        return null;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof ArmoryStandBlockEntity armory && !armory.isEmpty()) {
                Containers.dropContents(level, pos, armory.getItems());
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
        if (!(level.getBlockEntity(pos) instanceof ArmoryStandBlockEntity armory)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getItem() instanceof ChroniclerTomeItem) {
            if (armory.isEmpty()) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide()) {
                ItemStack book = TomeExportService.exportArmoryToBook(
                        armory.getItems(),
                        armory.hasForgedUnity(),
                        armory.getUnityMasterName().orElse(null),
                        armory.computeTotalLegacyScore(),
                        player.getGameProfile().getName()
                );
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
        if (ChronicleEligibility.isEligible(stack)) {
            if (level.isClientSide()) {
                int targetSlot = armory.resolveSlotFor(stack);
                return targetSlot >= 0 && armory.getItem(targetSlot).isEmpty()
                        ? ItemInteractionResult.SUCCESS
                        : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (armory.placeItem(stack.copyWithCount(1))) {
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 1.0f, 1.0f);
                return ItemInteractionResult.CONSUME;
            }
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
        if (!(level.getBlockEntity(pos) instanceof ArmoryStandBlockEntity armory) || armory.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                ItemStack removed = armory.removeLastItem();
                if (!removed.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(removed);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0f, 1.0f);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (level.isClientSide()) {
            ClientScreenOpener.openArmoryScreen(pos);
        }
        return InteractionResult.SUCCESS;
    }
}
