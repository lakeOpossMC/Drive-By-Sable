package edn.lakeopossmc.drivebysable.compat.computercraft;

import dan200.computercraft.api.lua.IArguments;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.MethodResult;
import edn.lakeopossmc.drivebysable.cable.BusLinkFrequency;
import edn.lakeopossmc.drivebysable.cable.FrequencyLinkedBus;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

// --- FREQUENCY LINK METHODS SHARED BY BOTH BUS PERIPHERALS --- //
final class BusFrequencyLua {

    static final String[] METHODS = {
            "setFrequency",
            "getFrequency",
            "clearFrequency",
            "setFrequencyEnabled",
            "isFrequencyEnabled",
            "getFrequencyStatus"
    };

    private BusFrequencyLua() {
    }

    static String[] append(final String[] methods) {
        final String[] all = new String[methods.length + METHODS.length];
        System.arraycopy(methods, 0, all, 0, methods.length);
        System.arraycopy(METHODS, 0, all, methods.length, METHODS.length);
        return all;
    }

    static MethodResult call(final FrequencyLinkedBus owner, final ILuaContext context, final int index,
                             final IArguments arguments) throws LuaException {
        return switch (index) {
            case 0 -> {
                final ItemStack first = readItem(arguments, 0);
                final ItemStack last = readItem(arguments, 1);
                yield context.executeMainThreadTask(() -> {
                    owner.setLinkFrequencies(first, last);
                    return new Object[]{true};
                });
            }
            case 1 -> context.executeMainThreadTask(() -> new Object[]{
                    itemId(owner.linkFrequency().stack(true)),
                    itemId(owner.linkFrequency().stack(false))
            });
            case 2 -> context.executeMainThreadTask(() -> {
                owner.setLinkFrequencies(ItemStack.EMPTY, ItemStack.EMPTY);
                return new Object[]{true};
            });
            case 3 -> {
                final boolean enabled = arguments.getBoolean(0);
                yield context.executeMainThreadTask(() -> {
                    owner.setLinkEnabled(enabled);
                    return new Object[]{owner.linkFrequency().isActive()};
                });
            }
            case 4 -> context.executeMainThreadTask(() -> new Object[]{owner.linkFrequency().isEnabled()});
            case 5 -> context.executeMainThreadTask(() -> new Object[]{status(owner.linkFrequency())});
            default -> throw new LuaException("Unknown frequency method index: " + index);
        };
    }

    private static Map<String, Object> status(final BusLinkFrequency frequency) {
        final Map<String, Object> status = new LinkedHashMap<>();
        status.put("first", itemId(frequency.stack(true)));
        status.put("second", itemId(frequency.stack(false)));
        status.put("enabled", frequency.isEnabled());
        status.put("powered", frequency.isPowered());
        status.put("active", frequency.isActive() && frequency.key() != null);
        status.put("partners", frequency.registered() == null ? 0 : frequency.partners().size());
        return status;
    }

    @Nullable
    private static String itemId(final ItemStack stack) {
        return stack.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    // * Nil leaves that slot empty
    private static ItemStack readItem(final IArguments arguments, final int index) throws LuaException {
        final String type = arguments.getType(index);
        final String id;
        if ("nil".equals(type)) {
            return ItemStack.EMPTY;
        } else if ("string".equals(type)) {
            id = arguments.getString(index);
        } else if ("table".equals(type) && arguments.getTable(index).get("name") instanceof final String name) {
            id = name;
        } else {
            throw new LuaException("Expected an item id, an item table or nil for argument " + (index + 1));
        }

        final ResourceLocation location = ResourceLocation.tryParse(id);
        final Optional<Item> item = location == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(location);
        if (item.isEmpty()) {
            throw new LuaException("Unknown item: " + id);
        }
        return new ItemStack(item.get());
    }
}
