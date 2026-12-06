package princ.impresence.client.mixin.world.level.block;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.SnowLayerBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SnowLayerBlock.class)
public class SnowLayerBlockMixin {

    @ModifyReturnValue(method = "getShadeBrightness", at = @At("RETURN"))
    float impresence$modifyShadeBrightness(float shadeBrightness) {
        return 1.0F;
    }
}
