package edn.lakeopossmc.drivebysable.blocks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.List;

// --- BUS FREQUENCY SLOTS --- //
public class BusFrequencySlot extends ValueBoxTransform.Dual {

    private static final double FRONT_X = 11;
    private static final double BACK_X = 5;
    private static final double FIRST_Y = 11;
    private static final double SECOND_Y = 5;
    private static final double FRONT_DEPTH = 0.5 - 0.01;
    private static final double BACK_DEPTH = 16 - 0.5 + 0.01;

    public static final List<BusFrequencySlot> ALL = List.of(
            new BusFrequencySlot(true, false),
            new BusFrequencySlot(false, false),
            new BusFrequencySlot(true, true),
            new BusFrequencySlot(false, true)
    );

    private final boolean back;

    public BusFrequencySlot(final boolean first, final boolean back) {
        super(first);
        this.back = back;
    }

    @Override
    public Vec3 getLocalOffset(final LevelAccessor level, final BlockPos pos, final BlockState state) {
        if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return null;
        }
        final double x = (back ? BACK_X : FRONT_X) / 16.0;
        final double y = (isFirst() ? FIRST_Y : SECOND_Y) / 16.0;
        final double z = (back ? BACK_DEPTH : FRONT_DEPTH) / 16.0;
        return rotateModelPoint(state.getValue(BlockStateProperties.HORIZONTAL_FACING), x, y, z);
    }

    @Override
    public void rotate(final LevelAccessor level, final BlockPos pos, final BlockState state, final PoseStack ms) {
        if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return;
        }
        final Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        final Direction side = back ? facing.getOpposite() : facing;
        TransformStack.of(ms).rotateYDegrees(AngleHelper.horizontalAngle(side) + 180);
    }

    @Override
    public float getScale() {
        return .4975F;
    }

    private static Vec3 rotateModelPoint(final Direction facing, final double x, final double y, final double z) {
        return switch (facing) {
            case EAST -> new Vec3(1 - z, y, x);
            case SOUTH -> new Vec3(1 - x, y, 1 - z);
            case WEST -> new Vec3(z, y, 1 - x);
            default -> new Vec3(x, y, z);
        };
    }
}
