package princ.impresence.client.mixin.renderer.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import princ.impresence.client.features.Footprint;
import princ.impresence.client.resources.model.geometry.DentFootprintQuad;

import java.util.List;

import static princ.impresence.client.Constants.*;

@Mixin(ModelBlockRenderer.class)
public class ModelBlockRendererMixin {

    @Shadow
    @Final
    private BlockModelLighter lighter;

    @Shadow
    @Final
    private QuadInstance quadInstance;

    @Shadow
    @Final
    private BlockPos.MutableBlockPos scratchPos;

    @Unique
    DentFootprintQuad impresence$dentFootprintQuad = new DentFootprintQuad();

    @WrapOperation(
            method = "tesselateAmbientOcclusion",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;putQuadWithTint(Lnet/minecraft/client/renderer/block/BlockQuadOutput;FFFLnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/client/resources/model/geometry/BakedQuad;)V"
            )
    )
    void impresence$tesselateAmbientOcclusion(ModelBlockRenderer blockRenderer, BlockQuadOutput output, float x, float y, float z, BlockAndTintGetter level, BlockState state, BlockPos pos, BakedQuad quad, Operation<Void> original) {
        this.impresence$tesselate(blockRenderer, output, x, y, z, level, state, pos, quad, true, original);
    }

    @WrapOperation(
            method = "tesselateFlat",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;putQuadWithTint(Lnet/minecraft/client/renderer/block/BlockQuadOutput;FFFLnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/client/resources/model/geometry/BakedQuad;)V"
            )
    )
    void impresence$tesselateFlat(ModelBlockRenderer blockRenderer, BlockQuadOutput output, float x, float y, float z, BlockAndTintGetter level, BlockState state, BlockPos pos, BakedQuad quad, Operation<Void> original) {
        this.impresence$tesselate(blockRenderer, output, x, y, z, level, state, pos, quad, false, original);
    }

    @ModifyExpressionValue(
            method = { "tesselateAmbientOcclusion", "tesselateFlat" },
            at = {
                    @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;shouldRenderFace(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;)Z"),
                    @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;shouldRenderFace(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;)Z")
            }
    )
    boolean impresence$modifyShouldRenderFace(boolean renderFace, BlockQuadOutput output, float x, float y, float z, List<BlockStateModelPart> parts, BlockAndTintGetter level, BlockState state, BlockPos pos, @Local(name = "direction") Direction direction) {
        Footprint footprint = minecraftDuck().impresence$footprint();

        BlockPos neighbourPos = this.scratchPos.setWithOffset(pos, direction);
        BlockState neighbourState = level.getBlockState(neighbourPos);

        boolean dented = footprintable(state) && footprint.depths.containsKey(pos.asLong());
        boolean neighbourDented = footprintable(neighbourState) && footprint.depths.containsKey(neighbourPos.asLong());

        if (dented || neighbourDented) {
            return true;
        }

        return renderFace;
    }

    @Unique
    void impresence$tesselate(ModelBlockRenderer blockRenderer, BlockQuadOutput output, float x, float y, float z, BlockAndTintGetter level, BlockState state, BlockPos pos, BakedQuad quad, boolean ambientOcclusion, Operation<Void> original) {
        float[] depths = minecraftDuck().impresence$footprint().depths(pos);

        if (!footprintable(state) || depths == null || quad.direction() == Direction.DOWN) {
            original.call(blockRenderer, output, x, y, z, level, state, pos, quad);
            return;
        }

        List<BakedQuad> dentQuads;

        if (quad.direction() == Direction.UP) {
            dentQuads = this.impresence$dentFootprintQuad.dentUp(quad, depths);
        } else if (quad.direction().getAxis().getPlane() == Direction.Plane.HORIZONTAL) {
            dentQuads = this.impresence$dentFootprintQuad.dentSide(quad, depths);
        } else return;

        for (BakedQuad dentQuad : dentQuads) {
            if (ambientOcclusion) this.lighter.prepareQuadAmbientOcclusion(level, state, pos, dentQuad, this.quadInstance);
            else this.lighter.prepareQuadFlat(level, state, pos, -1, dentQuad, this.quadInstance);
            blockRenderer.putQuadWithTint(output, x, y, z, level, state, pos, dentQuad);
        }
    }
}