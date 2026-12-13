package edn.lakeopossmc.drivebysable.cable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;

// --- THE TWO FREQUENCY ITEMS OF A BUS --- //
// * The red and blue slots on both faces show the same pair
public final class BusLinkFrequency {

    private static final String FIRST_KEY = "LinkFrequencyFirst";
    private static final String LAST_KEY = "LinkFrequencyLast";
    private static final String ENABLED_KEY = "LinkEnabled";

    private ItemStack first = ItemStack.EMPTY;
    private ItemStack last = ItemStack.EMPTY;

    private boolean enabled = true;

    private boolean powered;

    private final byte[] linked;

    @Nullable
    private BusFrequencies.Key registered;

    private List<BlockPos> partners = List.of();
    private int refreshCooldown;

    public BusLinkFrequency(final int channels) {
        this.linked = new byte[channels];
    }

    public ItemStack stack(final boolean first) {
        return first ? this.first : this.last;
    }

    public void set(final boolean first, final ItemStack stack) {
        final ItemStack copy = stack.copyWithCount(1);
        if (first) {
            this.first = copy;
        } else {
            this.last = copy;
        }
    }

    @Nullable
    public BusFrequencies.Key key() {
        return BusFrequencies.keyOf(this.first, this.last);
    }

    @Nullable
    public BusFrequencies.Key activeKey() {
        return isActive() ? key() : null;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public boolean isPowered() {
        return this.powered;
    }

    public boolean isActive() {
        return this.enabled && !this.powered;
    }

    // * True when it actually changed
    public boolean setEnabled(final boolean enabled) {
        if (this.enabled == enabled) {
            return false;
        }
        this.enabled = enabled;
        return true;
    }

    public boolean setPowered(final boolean powered) {
        if (this.powered == powered) {
            return false;
        }
        this.powered = powered;
        return true;
    }

    @Nullable
    public BusFrequencies.Key registered() {
        return this.registered;
    }

    void setRegistered(@Nullable final BusFrequencies.Key key) {
        this.registered = key;
    }

    public List<BlockPos> partners() {
        return this.partners;
    }

    void setPartners(final List<BlockPos> partners) {
        this.partners = List.copyOf(partners);
    }

    public int channels() {
        return this.linked.length;
    }

    public synchronized int linked(final int channel) {
        return Byte.toUnsignedInt(this.linked[channel - 1]);
    }

    // * True when the value actually moved
    public synchronized boolean setLinked(final int channel, final int value) {
        final byte clamped = (byte) Math.max(0, Math.min(15, value));
        if (this.linked[channel - 1] == clamped) {
            return false;
        }
        this.linked[channel - 1] = clamped;
        return true;
    }

    public synchronized void clearLinked() {
        Arrays.fill(this.linked, (byte) 0);
    }

    // * Range and loading are checked again on this beat
    public boolean refreshDue(final int interval) {
        if (--this.refreshCooldown > 0) {
            return false;
        }
        this.refreshCooldown = interval;
        return true;
    }

    public void write(final CompoundTag tag, final HolderLookup.Provider registries) {
        tag.put(FIRST_KEY, this.first.saveOptional(registries));
        tag.put(LAST_KEY, this.last.saveOptional(registries));
        tag.putBoolean(ENABLED_KEY, this.enabled);
    }

    public void read(final CompoundTag tag, final HolderLookup.Provider registries) {
        this.first = ItemStack.parseOptional(registries, tag.getCompound(FIRST_KEY));
        this.last = ItemStack.parseOptional(registries, tag.getCompound(LAST_KEY));
        this.enabled = !tag.contains(ENABLED_KEY) || tag.getBoolean(ENABLED_KEY);
    }
}
