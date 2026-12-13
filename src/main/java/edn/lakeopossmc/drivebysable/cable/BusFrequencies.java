package edn.lakeopossmc.drivebysable.cable;

import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import net.createmod.catnip.data.WorldAttached;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

// --- BUSES SHARING CHANNELS OVER A FREQUENCY --- //
// * Server side only
// * Every bus on a frequency hears the strongest value the others put on each channel
public final class BusFrequencies {

    public static final int REFRESH_INTERVAL = 20;

    public record Key(Frequency first, Frequency last) {
    }

    private static final WorldAttached<Map<Key, Set<BlockPos>>> GROUPS = new WorldAttached<>(level -> new HashMap<>());

    private BusFrequencies() {
    }

    @Nullable
    public static Key keyOf(final ItemStack first, final ItemStack last) {
        if (first.isEmpty() && last.isEmpty()) {
            return null;
        }
        return new Key(Frequency.of(first), Frequency.of(last));
    }

    //#region // --- MEMBERSHIP --- //
    public static void updateRegistration(final Level level, final BlockPos pos, final FrequencyLinkedBus bus) {
        if (level.isClientSide()) {
            return;
        }
        final BusLinkFrequency frequency = bus.linkFrequency();
        final Key key = frequency.activeKey();
        final Key old = frequency.registered();
        if (Objects.equals(key, old)) {
            return;
        }

        move(level, pos, old, key);
        frequency.setRegistered(key);
        refreshGroup(level, old);
        if (key == null) {
            frequency.setPartners(List.of());
            silence(bus);
        } else {
            refreshGroup(level, key);
        }
    }

    public static void leave(final Level level, final BlockPos pos, final FrequencyLinkedBus bus, final boolean notify) {
        if (level.isClientSide()) {
            return;
        }
        final BusLinkFrequency frequency = bus.linkFrequency();
        final Key old = frequency.registered();
        if (old == null) {
            return;
        }
        move(level, pos, old, null);
        frequency.setRegistered(null);
        frequency.setPartners(List.of());
        if (notify) {
            refreshGroup(level, old);
        }
    }

    private static void move(final LevelAccessor level, final BlockPos pos, @Nullable final Key from, @Nullable final Key to) {
        final Map<Key, Set<BlockPos>> groups = GROUPS.get(level);
        if (from != null) {
            final Set<BlockPos> members = groups.get(from);
            if (members != null) {
                members.remove(pos);
                if (members.isEmpty()) {
                    groups.remove(from);
                }
            }
        }
        if (to != null) {
            groups.computeIfAbsent(to, ignored -> new LinkedHashSet<>()).add(pos.immutable());
        }
    }

    private static Set<BlockPos> members(final LevelAccessor level, @Nullable final Key key) {
        if (key == null) {
            return Set.of();
        }
        final Set<BlockPos> members = GROUPS.get(level).get(key);
        return members == null ? Set.of() : members;
    }
    //#endregion

    //#region // --- SHARING --- //
    public static void ownChanged(final Level level, final BlockPos pos, @Nullable final Key key, final int channel) {
        if (key == null || level.isClientSide()) {
            return;
        }
        final Set<BlockPos> members = members(level, key);
        if (members.size() < 2) {
            return;
        }
        for (final BlockPos member : List.copyOf(members)) {
            if (member.equals(pos)) {
                continue;
            }
            final FrequencyLinkedBus bus = loaded(level, member);
            if (bus == null || !bus.linkFrequency().partners().contains(pos)) {
                continue;
            }
            bus.applyLinked(channel, gather(level, bus, channel));
        }
    }

    public static void refreshGroup(final Level level, @Nullable final Key key) {
        if (key == null || level.isClientSide()) {
            return;
        }
        for (final BlockPos member : List.copyOf(members(level, key))) {
            final FrequencyLinkedBus bus = loaded(level, member);
            if (bus != null) {
                pull(level, member, bus);
            }
        }
    }

    // * Range is rechecked here
    public static void pull(final Level level, final BlockPos pos, final FrequencyLinkedBus bus) {
        final BusLinkFrequency frequency = bus.linkFrequency();
        final List<BlockPos> partners = new ArrayList<>();
        for (final BlockPos member : members(level, frequency.registered())) {
            if (!member.equals(pos) && !CableNetworkManager.checkRange(level, pos, member).blocked()) {
                partners.add(member);
            }
        }
        frequency.setPartners(partners);

        for (int channel = 1; channel <= frequency.channels(); channel++) {
            bus.applyLinked(channel, gather(level, bus, channel));
        }
    }

    private static int gather(final Level level, final FrequencyLinkedBus bus, final int channel) {
        int strongest = 0;
        for (final BlockPos partner : bus.linkFrequency().partners()) {
            final FrequencyLinkedBus other = loaded(level, partner);
            if (other == null || channel > other.linkFrequency().channels()) {
                continue;
            }
            strongest = Math.max(strongest, other.ownChannel(channel));
            if (strongest >= 15) {
                break;
            }
        }
        return strongest;
    }

    private static void silence(final FrequencyLinkedBus bus) {
        for (int channel = 1; channel <= bus.linkFrequency().channels(); channel++) {
            bus.applyLinked(channel, 0);
        }
    }

    @Nullable
    private static FrequencyLinkedBus loaded(final Level level, final BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return null;
        }
        final BlockEntity be = level.getBlockEntity(pos);
        return be instanceof final FrequencyLinkedBus bus && !be.isRemoved() ? bus : null;
    }
    //#endregion
}
