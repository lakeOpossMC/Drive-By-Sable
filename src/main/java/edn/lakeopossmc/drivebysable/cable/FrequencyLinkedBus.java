package edn.lakeopossmc.drivebysable.cable;

import net.minecraft.world.item.ItemStack;

// --- CHANNELS CAN BE SHARED OVER A FREQUENCY --- //
public interface FrequencyLinkedBus {

    BusLinkFrequency linkFrequency();

    int ownChannel(int channel);

    void applyLinked(int channel, int value);

    void linkChanged();

    //#region // --- SERVER SIDE CHANGES --- //
    default void setLinkFrequency(final boolean first, final ItemStack stack) {
        linkFrequency().set(first, stack);
        linkChanged();
    }

    default void setLinkFrequencies(final ItemStack first, final ItemStack last) {
        linkFrequency().set(true, first);
        linkFrequency().set(false, last);
        linkChanged();
    }

    default void setLinkEnabled(final boolean enabled) {
        if (linkFrequency().setEnabled(enabled)) {
            linkChanged();
        }
    }

    default void setLinkPowered(final boolean powered) {
        if (linkFrequency().setPowered(powered)) {
            linkChanged();
        }
    }
    //#endregion
}
