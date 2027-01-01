package edn.lakeopossmc.drivebysable.mixin.compat.tracks;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import edn.lakeopossmc.drivebysable.compat.CableRedstoneCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// --- LET SABLE TRACK POWER READ CABLES TOO --- //
// * Pseudo since the mod may not be loaded
@Pseudo
@Mixin(targets = "dev.qwxon.tracks.content.blocks.sable_track.SableTrackBlockEntity", remap = false, priority = 900)
public abstract class MixinSableTrackBlockEntity {

    @Unique
    private static final String DRIVEBYSABLE$GET_SIGNAL =
            "Lnet/minecraft/world/level/Level;getSignal(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)I";

    // * Brake physics, server side
    @ModifyExpressionValue(
            method = "sable$physicsTick(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Ldev/ryanhcode/sable/api/physics/handle/RigidBodyHandle;D)V",
            at = @At(value = "INVOKE", target = DRIVEBYSABLE$GET_SIGNAL),
            remap = false,
            require = 0,
            expect = 0
    )
    private int drivebysable$addCableToTrackPhysicsSignal(final int original) {
        return drivebysable$widenFromAbove(original);
    }

    // * Visual brake signal
    @ModifyExpressionValue(
            method = "tick()V",
            at = @At(value = "INVOKE", target = DRIVEBYSABLE$GET_SIGNAL),
            remap = false,
            require = 0,
            expect = 0
    )
    private int drivebysable$addCableToTrackVisualSignal(final int original) {
        return drivebysable$widenFromAbove(original);
    }

    // * Rebuilds getSignal(pos.above(), DOWN)
    @Unique
    private int drivebysable$widenFromAbove(final int original) {
        final BlockEntity self = (BlockEntity) (Object) this;
        final Level level = self.getLevel();
        if (level == null) {
            return original;
        }

        final BlockPos queriedPos = self.getBlockPos().above();
        final int signal = Math.max(
                original,
                CableRedstoneCompat.cableSignalForReversedQuery(level, queriedPos, Direction.DOWN)
        );
        return Math.max(
                signal,
                CableRedstoneCompat.controllerWireForReversedQuery(level, queriedPos, Direction.DOWN)
        );
    }
}
