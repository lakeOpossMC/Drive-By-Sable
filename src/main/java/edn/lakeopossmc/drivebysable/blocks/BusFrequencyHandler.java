package edn.lakeopossmc.drivebysable.blocks;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.utility.RaycastHelper;
import edn.lakeopossmc.drivebysable.CableItems;
import edn.lakeopossmc.drivebysable.DriveBySableMod;
import edn.lakeopossmc.drivebysable.cable.FrequencyLinkedBus;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.LogicalSide;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import javax.annotation.Nullable;

// --- CLICKING AN ITEM INTO A BUS FREQUENCY SLOT --- //
@EventBusSubscriber(modid = DriveBySableMod.MOD_ID)
public final class BusFrequencyHandler {

    private BusFrequencyHandler() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(final PlayerInteractEvent.RightClickBlock event) {
        final Level level = event.getLevel();
        final Player player = event.getEntity();
        if (player == null || player.isShiftKeyDown() || player.isSpectator()) {
            return;
        }

        final BlockPos pos = event.getPos();
        if (!(level.getBlockEntity(pos) instanceof final FrequencyLinkedBus bus)) {
            return;
        }

        final ItemStack held = player.getItemInHand(event.getHand());
        if (AllItems.LINKED_CONTROLLER.isIn(held) || AllItems.WRENCH.isIn(held) || AllBlocks.CLIPBOARD.isIn(held)
                || held.is(CableItems.CABLE.get()) || held.is(CableItems.CABLE_CUTTER.get())) {
            return;
        }

        final BlockHitResult ray = RaycastHelper.rayTraceRange(level, player, 10);
        if (ray == null) {
            return;
        }

        final BusFrequencySlot slot = slotAt(level, pos, level.getBlockState(pos), ray.getLocation());
        if (slot == null) {
            return;
        }
        if (event.getSide() != LogicalSide.CLIENT) {
            bus.setLinkFrequency(slot.isFirst(), held);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .25F, .1F);
    }

    @Nullable
    public static BusFrequencySlot slotAt(final Level level, final BlockPos pos, final BlockState state, final Vec3 hit) {
        final Vec3 local = hit.subtract(Vec3.atLowerCornerOf(pos));
        for (final BusFrequencySlot slot : BusFrequencySlot.ALL) {
            if (slot.testHit(level, pos, state, local)) {
                return slot;
            }
        }
        return null;
    }
}
