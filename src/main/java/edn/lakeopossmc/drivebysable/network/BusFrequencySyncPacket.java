package edn.lakeopossmc.drivebysable.network;

import edn.lakeopossmc.drivebysable.DriveBySableMod;
import edn.lakeopossmc.drivebysable.cable.FrequencyLinkedBus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

// --- TELLS CLIENTS WHAT SITS IN A BUS FREQUENCY SLOT --- //
public record BusFrequencySyncPacket(BlockPos busPos, ItemStack first, ItemStack last) implements CustomPacketPayload {

    public static final Type<BusFrequencySyncPacket> TYPE =
            new Type<>(DriveBySableMod.asResource("bus_frequency_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BusFrequencySyncPacket> STREAM_CODEC =
            StreamCodec.of(BusFrequencySyncPacket::write, BusFrequencySyncPacket::read);

    private static void write(final RegistryFriendlyByteBuf buffer, final BusFrequencySyncPacket packet) {
        buffer.writeBlockPos(packet.busPos());
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, packet.first());
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, packet.last());
    }

    private static BusFrequencySyncPacket read(final RegistryFriendlyByteBuf buffer) {
        return new BusFrequencySyncPacket(
                buffer.readBlockPos(),
                ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer),
                ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer)
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void send(final Level level, final BlockPos pos, final FrequencyLinkedBus bus) {
        if (level.isClientSide()) {
            return;
        }
        final BusFrequencySyncPacket payload = new BusFrequencySyncPacket(
                pos.immutable(), bus.linkFrequency().stack(true), bus.linkFrequency().stack(false));
        for (final Player player : level.players()) {
            if (player instanceof final ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, payload);
            }
        }
    }

    public static void handle(final BusFrequencySyncPacket packet, final IPayloadContext context) {
        if (context.player() == null) {
            return;
        }
        final Level level = context.player().level();
        if (!level.isLoaded(packet.busPos())) {
            return;
        }
        if (level.getBlockEntity(packet.busPos()) instanceof final FrequencyLinkedBus bus) {
            bus.linkFrequency().set(true, packet.first());
            bus.linkFrequency().set(false, packet.last());
        }
    }
}
