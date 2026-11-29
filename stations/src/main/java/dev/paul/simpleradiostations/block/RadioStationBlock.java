package dev.paul.simpleradiostations.block;
import dev.paul.simpleradiostations.SimpleRadioStations;
import dev.paul.simpleradiostations.radio.*;
import dev.paul.simpleradiorepeaters.radio.*;
import dev.paul.simpleradiorepeaters.block.BankConnection;
import dev.paul.simpleradiorepeaters.block.ChannelBankBlockEntity;

import com.codinglitch.simpleradio.central.*;
import com.codinglitch.simpleradio.routers.Transmitter;
import dev.paul.simpleradiorepeaters.SimpleRadioRepeaters;
import dev.paul.simpleradiorepeaters.radio.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import java.util.UUID;

public final class RadioStationBlock extends BaseEntityBlock implements Routing, Transmitting {
    private static final com.mojang.serialization.MapCodec<RadioStationBlock> CODEC = simpleCodec(RadioStationBlock::new);
    @Override protected com.mojang.serialization.MapCodec<? extends RadioStationBlock> codec() { return CODEC; }
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty MODE = IntegerProperty.create("mode", 0, 2);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public RadioStationBlock(Properties properties) {
        super(properties); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MODE, 0).setValue(ACTIVE, false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, MODE, ACTIVE); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
    @Override public BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new RadioStationBlockEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, SimpleRadioStations.RADIO_STATION_ENTITY, RadioStationBlockEntity::tick);
    }
    @Override public Transmitter getOrCreateTransmitter(WorldlyPosition location, Frequency frequency, UUID id, BlockState state) {
        if (location.level.hasChunkAt(location.blockPos()) && location.level.getBlockEntity(location.blockPos()) instanceof RadioStationBlockEntity station) return station.transmitter;
        return null;
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        return BankConnection.itemResult(use(state, level, pos, player, hand, hit));
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return use(state, level, pos, player, InteractionHand.MAIN_HAND, hit);
    }
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof RadioStationBlockEntity station)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty()) {
            boolean card = held.is(SimpleRadioRepeaters.CARD);
            if (!card && level.isClientSide && !RelayCatalysts.clientReady()) return InteractionResult.CONSUME;
            if (!card && !(level.isClientSide ? RelayCatalysts.acceptsClient(held) : RelayCatalysts.accepts(held))) return InteractionResult.PASS;
            if (level.isClientSide) return InteractionResult.SUCCESS;
            return station.insert(held, player.getAbilities().instabuild) ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        var local = BankConnection.localHit(pos, state.getValue(FACING), hit.getLocation());
        double x = local.x * 16, y = local.y * 16;
        if ((hit.getDirection() == state.getValue(FACING) && x >= 5 && x <= 11 && y >= 9 && y <= 13)
                || (hit.getDirection() == Direction.UP && x >= 5 && x <= 11)) {
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(MODE, (station.mode() + 1) % 3), Block.UPDATE_CLIENTS);
                station.changed();
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (hit.getDirection() == state.getValue(FACING) && y <= 7 && (x <= 5 || x >= 11)) {
            if (!level.isClientSide) ChannelBankBlockEntity.give(player, station.extract(x >= 11));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }
    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos neighbour, boolean moved) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RadioStationBlockEntity station) {
            if ((block == com.codinglitch.simpleradio.core.registry.SimpleRadioBlocks.MICROPHONE
                    || block == com.codinglitch.simpleradio.core.registry.SimpleRadioBlocks.SPEAKER)
                    && !neighbour.equals(station.corePos()) && level.getBlockState(neighbour).is(block)) return;
            station.markDirty();
        }
    }
    @Override public void onRemove(BlockState old, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!old.is(next.getBlock())) {
            if (level.getBlockEntity(pos) instanceof RadioStationBlockEntity station) {
                Block.popResource(level, pos, station.catalyst().copy()); Block.popResource(level, pos, station.card().copy());
            }
            if (level instanceof ServerLevel server && StationManager.get(server.getServer()) != null) StationManager.get(server.getServer()).remove(server, pos);
        }
        super.onRemove(old, level, pos, next, moved);
    }
}
