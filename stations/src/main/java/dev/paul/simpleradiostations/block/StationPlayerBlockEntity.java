package dev.paul.simpleradiostations.block;
import dev.paul.simpleradiostations.SimpleRadioStations;
import dev.paul.simpleradiostations.radio.*;
import dev.paul.simpleradiorepeaters.radio.*;

import com.codinglitch.simpleradio.central.Socket;
import com.codinglitch.simpleradio.central.WorldlyPosition;
import com.codinglitch.simpleradio.radio.RadioSpeaker;
import com.codinglitch.simpleradio.routers.Router;
import dev.paul.simpleradiorepeaters.radio.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.UUID;

/** A mounted record deck; local mute never changes the saved programme clock or RF output. */
public final class StationPlayerBlockEntity extends BlockEntity implements Socket {
    private ItemStack disc = ItemStack.EMPTY;
    private String sound = "";
    private ProgrammeClock clock = new ProgrammeClock(0, 0);
    private UUID programme, stationId;
    private boolean muted;
    private RadioSpeaker clientSpeaker;
    public StationPlayerBlockEntity(BlockPos pos, BlockState state) { super(SimpleRadioStations.STATION_PLAYER_ENTITY, pos, state); }
    public ItemStack disc() { return disc; }
    public String sound() { return sound; }
    public ProgrammeClock clock() { return clock; }
    public UUID programme() { return programme; }
    public boolean muted() { return muted; }
    public void bind(UUID id) { if (!id.equals(stationId)) { stationId = id; changed(); } }
    public boolean insert(ItemStack held, boolean creative) {
        StationPlatform.Disc song = StationPlatform.disc(held, level);
        if (!disc.isEmpty() || song == null) return false;
        disc = held.copyWithCount(1); if (!creative) held.shrink(1);
        start(song); return true;
    }
    private void start(StationPlatform.Disc song) {
        sound = song.sound();
        clock = new ProgrammeClock(level.getServer().overworld().getGameTime(), song.ticks());
        programme = UUID.randomUUID(); changed();
    }
    public void restart() {
        StationPlatform.Disc song = StationPlatform.disc(disc, level); if (song != null) start(song);
    }
    public void toggleMute() { muted = !muted; changed(); }
    public ItemStack eject() {
        ItemStack result = disc; disc = ItemStack.EMPTY; sound = "";
        clock = new ProgrammeClock(0, 0); programme = null; changed(); return result;
    }
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(worldPosition.below()) instanceof RadioStationBlockEntity station) station.changed();
        }
    }
    @Override public Router getRouter() { return clientSpeaker; }
    @Override public boolean canConnect() { return false; }
    public static void tick(Level level, BlockPos pos, BlockState state, StationPlayerBlockEntity player) {
        if (level.isClientSide && player.stationId != null && !player.muted && player.programme != null
                && player.clock.playing(level.getGameTime()) && player.clientSpeaker == null) {
            player.clientSpeaker = new StationLocalSpeaker(WorldlyPosition.of(pos.getCenter().toVector3f(), level), player.stationId);
            player.clientSpeaker.range = 16;
        }
    }
    @Override public void setRemoved() {
        if (clientSpeaker != null) RadioRouters.unregister(clientSpeaker, true);
        clientSpeaker = null;
        super.setRemoved();
    }
    @Override public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries); resetLocalSpeaker(tag);
        disc = StationPlatform.readStack(tag, "Disc", registries); sound = tag.getString("Sound");
        clock = new ProgrammeClock(tag.getLong("Started"), tag.getInt("Duration"));
        programme = tag.hasUUID("Programme") ? tag.getUUID("Programme") : null;
        stationId = tag.hasUUID("StationId") ? tag.getUUID("StationId") : null; muted = tag.getBoolean("Muted");
    }
    private void resetLocalSpeaker(CompoundTag tag) {
        UUID nextStation = tag.hasUUID("StationId") ? tag.getUUID("StationId") : null;
        UUID nextProgramme = tag.hasUUID("Programme") ? tag.getUUID("Programme") : null;
        if (clientSpeaker != null && (!java.util.Objects.equals(stationId, nextStation)
                || !java.util.Objects.equals(programme, nextProgramme) || muted != tag.getBoolean("Muted"))) {
            RadioRouters.unregister(clientSpeaker, true); clientSpeaker = null;
        }
    }
    @Override protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries); StationPlatform.writeStack(tag, "Disc", disc, registries);
        tag.putString("Sound", sound); tag.putLong("Started", clock.startTick()); tag.putInt("Duration", clock.durationTicks());
        if (programme != null) tag.putUUID("Programme", programme);
        if (stationId != null) tag.putUUID("StationId", stationId);
        tag.putBoolean("Muted", muted);
    }
}
