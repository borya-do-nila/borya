package net.donila.friend.mixin;

import net.donila.friend.home.Placed;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class ChunkBlockChange {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void mcfriend$сменился(BlockPos pos, BlockState state, boolean moved, CallbackInfoReturnable<BlockState> cir) {
        BlockState было = cir.getReturnValue();
        if (было != null && было.getBlock() != state.getBlock() && ((LevelChunk)(Object)this).getLevel() instanceof ServerLevel server) {
            Placed.сменился(server, pos, было, state);
        }
    }
}
