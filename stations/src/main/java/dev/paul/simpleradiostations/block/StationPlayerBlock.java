package dev.paul.simpleradiostations.block;
import dev.paul.simpleradiostations.SimpleRadioStations;
import dev.paul.simpleradiostations.radio.*;
import dev.paul.simpleradiorepeaters.block.BankConnection;
import dev.paul.simpleradiorepeaters.block.ChannelBankBlockEntity;

import dev.paul.simpleradiostations.radio.StationPlatform;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class StationPlayerBlock extends BaseEntityBlock {
    private static final com.mojang.serialization.MapCodec<StationPlayerBlock> CODEC = simpleCodec(StationPlayerBlock::new);
    @Override protected com.mojang.serialization.MapCodec<? extends StationPlayerBlock> codec() { return CODEC; }
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public StationPlayerBlock(Properties properties) { super(properties); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    @Override public BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
    @Override public BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Block.box(0, 0, 0, 16, 5, 16); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new StationPlayerBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? createTickerHelper(type, SimpleRadioStations.STATION_PLAYER_ENTITY, StationPlayerBlockEntity::tick) : null;
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        return BankConnection.itemResult(use(state, level, pos, player, hand, hit));
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return use(state, level, pos, player, InteractionHand.MAIN_HAND, hit);
    }
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof StationPlayerBlockEntity deck)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty()) {
            if (StationPlatform.disc(held, level) == null) return InteractionResult.PASS;
            if (!level.isClientSide) deck.insert(held, player.getAbilities().instabuild);
        } else if (!level.isClientSide) {
            var local = BankConnection.localHit(pos, state.getValue(FACING), hit.getLocation());
            if (player.isShiftKeyDown() || (hit.getDirection() == state.getValue(FACING) && local.x * 16 < 5))
                ChannelBankBlockEntity.give(player, deck.eject());
            else if (hit.getDirection() == state.getValue(FACING) && local.x * 16 > 11) deck.toggleMute();
            else deck.restart();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void onRemove(BlockState old, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!old.is(next.getBlock()) && level.getBlockEntity(pos) instanceof StationPlayerBlockEntity deck)
            Block.popResource(level, pos, deck.eject());
        super.onRemove(old, level, pos, next, moved);
    }
}
