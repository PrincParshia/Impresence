package princ.impresence.client.mixin.renderer.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockModelLighter.class)
public class BlockModelLighterMixin {

//    @ModifyExpressionValue(
//            method = "prepareQuadAmbientOcclusion",
//            at = @At(
//                    value = "INVOKE",
//                    target = "Lnet/minecraft/client/renderer/block/BlockModelLighter$Cache;getShadeBrightness(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)F"
//            )
//    )
//    float impresence$modifyShadeBrightness(float brightness, @Local(argsOnly = true, name = "state") BlockState state) {
//        return state.is(Blocks.SNOW) ? 1.0F : brightness;
//    }
}
