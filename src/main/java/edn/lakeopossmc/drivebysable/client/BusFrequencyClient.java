package edn.lakeopossmc.drivebysable.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBox;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxRenderer;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.infrastructure.config.AllConfigs;
import edn.lakeopossmc.drivebysable.DriveBySableMod;
import edn.lakeopossmc.drivebysable.blocks.BusFrequencySlot;
import edn.lakeopossmc.drivebysable.cable.FrequencyLinkedBus;
import net.createmod.catnip.data.Pair;
import net.createmod.catnip.math.VecHelper;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.List;

// --- HOVER BOXES AND ITEMS FOR THE BUS FREQUENCY SLOTS --- //
@EventBusSubscriber(modid = DriveBySableMod.MOD_ID, value = Dist.CLIENT)
public final class BusFrequencyClient {

    private static final String OUTLINE_KEY = "drivebysable:busFrequency";

    private BusFrequencyClient() {
    }

    @SubscribeEvent
    public static void onClientTick(final ClientTickEvent.Post event) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.hitResult instanceof final BlockHitResult result)
                || result.getType() != HitResult.Type.BLOCK) {
            return;
        }

        final BlockPos pos = result.getBlockPos();
        if (!(minecraft.level.getBlockEntity(pos) instanceof final FrequencyLinkedBus bus)) {
            return;
        }
        final BlockState state = minecraft.level.getBlockState(pos);
        if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return;
        }

        final Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        final boolean back;
        if (result.getDirection() == facing) {
            back = false;
        } else if (result.getDirection() == facing.getOpposite()) {
            back = true;
        } else {
            return;
        }

        final Vec3 local = result.getLocation().subtract(Vec3.atLowerCornerOf(pos));
        for (int index = 0; index < BusFrequencySlot.ALL.size(); index++) {
            final BusFrequencySlot slot = BusFrequencySlot.ALL.get(index);
            if (index >= 2 != back) {
                continue;
            }

            final Component label = CreateLang.translateDirect(slot.isFirst()
                    ? "logistics.firstFrequency"
                    : "logistics.secondFrequency");
            final boolean hit = slot.testHit(minecraft.level, pos, state, local);
            final boolean empty = bus.linkFrequency().stack(slot.isFirst()).isEmpty();

            final ValueBox box = new ValueBox(label, new AABB(Vec3.ZERO, Vec3.ZERO).inflate(.25F), pos).passive(!hit);
            if (!empty) {
                box.wideOutline();
            }
            Outliner.getInstance()
                    .showOutline(Pair.of(OUTLINE_KEY + index, pos), box.transform(slot))
                    .highlightFace(result.getDirection());

            if (!hit) {
                continue;
            }
            final List<MutableComponent> tip = new ArrayList<>();
            tip.add(label.copy());
            tip.add(CreateLang.translateDirect(empty
                    ? "logistics.filter.click_to_set"
                    : "logistics.filter.click_to_replace"));
            CreateClient.VALUE_SETTINGS_HANDLER.showHoverTip(tip);
        }
    }

    // * The same pair is drawn on both faces
    public static void renderItems(final BlockEntity be, final PoseStack ms, final MultiBufferSource buffer,
                                   final int light, final int overlay) {
        if (be == null || be.isRemoved() || !(be instanceof final FrequencyLinkedBus bus)) {
            return;
        }
        final Entity camera = Minecraft.getInstance().cameraEntity;
        final float max = AllConfigs.client().filterItemRenderDistance.getF();
        if (camera != null && camera.position().distanceToSqr(VecHelper.getCenterOf(be.getBlockPos())) > max * max) {
            return;
        }

        for (final BusFrequencySlot slot : BusFrequencySlot.ALL) {
            final ItemStack stack = bus.linkFrequency().stack(slot.isFirst());
            if (stack.isEmpty()) {
                continue;
            }
            ms.pushPose();
            slot.transform(be.getLevel(), be.getBlockPos(), be.getBlockState(), ms);
            ValueBoxRenderer.renderItemIntoValueBox(stack, ms, buffer, light, overlay);
            ms.popPose();
        }
    }
}
