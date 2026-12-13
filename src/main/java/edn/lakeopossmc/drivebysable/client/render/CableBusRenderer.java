package edn.lakeopossmc.drivebysable.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import edn.lakeopossmc.drivebysable.blocks.MultiChannelCableBusBlockEntity;
import edn.lakeopossmc.drivebysable.client.BusFrequencyClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

// --- DRAWS THE FREQUENCY ITEMS ON A CABLE BUS --- //
public class CableBusRenderer extends SafeBlockEntityRenderer<MultiChannelCableBusBlockEntity> {

    public CableBusRenderer(final BlockEntityRendererProvider.Context context) {
        super();
    }

    @Override
    protected void renderSafe(
            final MultiChannelCableBusBlockEntity bus,
            final float partialTicks,
            final PoseStack poseStack,
            final MultiBufferSource buffers,
            final int light,
            final int overlay
    ) {
        BusFrequencyClient.renderItems(bus, poseStack, buffers, light, overlay);
    }
}
