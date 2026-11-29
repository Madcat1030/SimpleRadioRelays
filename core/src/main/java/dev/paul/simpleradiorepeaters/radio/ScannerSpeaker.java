package dev.paul.simpleradiorepeaters.radio;

import com.codinglitch.simpleradio.radio.RadioSpeaker;
import net.minecraft.world.entity.player.Player;
import java.util.UUID;

/** A named class is required by Simple Radio's client/server router type handshake. */
public final class ScannerSpeaker extends RadioSpeaker {
    private final UUID scanner;
    public ScannerSpeaker(Player player, UUID id, UUID scanner) { super(player, id); this.scanner = scanner; }
    @Override public boolean validate() { return valid && !owner.isRemoved() && ScannerSessions.held(owner, scanner); }
}
