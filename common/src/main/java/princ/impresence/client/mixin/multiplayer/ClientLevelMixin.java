package princ.impresence.client.mixin.multiplayer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import princ.impresence.client.duck.MinecraftDuck;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "setBlock", at = @At("HEAD"))
    void impresence$clearFootprint(BlockPos pos, BlockState blockState, int updateFlags, int updateLimit, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        ClientLevel level = (ClientLevel) (Object) this;
        BlockState blockStateOld = level.getBlockState(pos);

        boolean blockChanged = blockStateOld.is(Blocks.SNOW) != blockState.is(Blocks.SNOW);
        boolean layerChanged = true;
        if (blockStateOld.hasProperty(SnowLayerBlock.LAYERS) && blockState.hasProperty(SnowLayerBlock.LAYERS)) {
            layerChanged = !blockStateOld.getValue(SnowLayerBlock.LAYERS).equals(blockState.getValue(SnowLayerBlock.LAYERS));
        }

        if (blockChanged || layerChanged) {
            if (((MinecraftDuck) this.minecraft).impresence$footprint().depths.containsKey(pos.asLong())) {
                ((MinecraftDuck) this.minecraft).impresence$footprint().clear(pos);
            }
        }
    }
}
