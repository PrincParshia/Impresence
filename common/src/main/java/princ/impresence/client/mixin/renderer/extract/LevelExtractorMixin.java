package princ.impresence.client.mixin.renderer.extract;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import princ.impresence.client.duck.MinecraftDuck;
import princ.impresence.client.mixin.renderer.entity.LivingEntityRendererInvoker;

import java.util.List;

import static princ.impresence.client.Constants.footprintable;

@Mixin(LevelExtractor.class)
public class LevelExtractorMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    LegState impresence$leftLegState = LegState.EMPTY;

    @Unique
    LegState impresence$rightLegState = LegState.EMPTY;


    @Inject(method = "extractPlayerState", at = @At("TAIL"))
    void impresence$stampFootprint(Camera camera, DeltaTracker deltaTracker, float worldPartialTicks, PlayerRenderState state, CallbackInfo callbackInfo) {
        ClientLevel level = this.minecraft.level;
        AvatarRenderState avatarRenderState = state.avatarRenderState;

        if (level == null || avatarRenderState == null) {
            this.impresence$resetLeg();
            return;
        }

        AvatarRenderer<?> renderer = this.minecraft.getEntityRenderDispatcher().getRenderer(avatarRenderState);
        HumanoidModel<AvatarRenderState> model = renderer.getModel();

        model.setupAnim(avatarRenderState);

        Vec3 cameraPosition = camera.position();
        PoseStack poseStack = new PoseStack();
        poseStack.translate(avatarRenderState.x - cameraPosition.x, avatarRenderState.y - cameraPosition.y, avatarRenderState.z - cameraPosition.z);

        LivingEntityRendererInvoker rendererInvoker = (LivingEntityRendererInvoker) renderer;

        float scale = avatarRenderState.scale;
        poseStack.scale(scale, scale, scale);
        rendererInvoker.impresence$setupRotations(avatarRenderState, poseStack, avatarRenderState.bodyRot, scale);
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        rendererInvoker.impresence$scale(avatarRenderState, poseStack);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        this.impresence$sampleAndStamp(cameraPosition, poseStack, model);
    }

    @Unique
    void impresence$sampleAndStamp(Vec3 cameraPosition, PoseStack poseStack, HumanoidModel<AvatarRenderState> model) {
        ClientLevel level = this.minecraft.level;
        LocalPlayer player = this.minecraft.player;
        if (level == null || player == null) return;

        for (ModelPart leg : List.of(model.leftLeg, model.rightLeg)) {
             LegState legState = LegState.EMPTY;

            if (leg == model.leftLeg) {
                legState = this.impresence$leftLegState;
            } else if (leg == model.rightLeg) {
                legState = this.impresence$rightLegState;
            }

            poseStack.pushPose();
            leg.translateAndRotate(poseStack);
            poseStack.translate(0.0F, 12.0F / 16.0F, 0.0F);
            Vector3f cameraRelativePos = poseStack.last().pose().transformPosition(0.0F, 0.0F, 0.0F, new Vector3f());
            poseStack.popPose();

            double legX = cameraRelativePos.x + cameraPosition.x;
            double legY = cameraRelativePos.y + cameraPosition.y;
            double legZ = cameraRelativePos.z + cameraPosition.z;

            BlockPos pos = player.getOnPos();
            BlockState state = level.getBlockState(pos);

            if (!footprintable(state)) {
                pos = pos.above();
                state = level.getBlockState(pos);

                if (!footprintable(state)) {
                    this.impresence$resetLeg(legState);
                    continue;
                }
            }

            double surfaceY = pos.getY() + (state.hasProperty(BlockStateProperties.LAYERS) ? state.getValue(BlockStateProperties.LAYERS) / 8.0 : 1.0);

            if (legY > surfaceY + (1.0 / 32.0)) {
                this.impresence$resetLeg(legState);
                continue;
            }

            int x = Mth.clamp((int) ((legX - pos.getX()) * 16.0), 0, 15);
            int z = Mth.clamp((int) ((legZ - pos.getZ()) * 16.0), 0, 15);

            if (pos.equals(legState.pos) && x == legState.x && z == legState.z) {
                continue;
            }

            ((MinecraftDuck) this.minecraft).impresence$footprint().stamp(level, pos, x, z);

            if (leg == model.leftLeg) {
                this.impresence$leftLegState = new LegState(pos.immutable(), x, z);
            } else if (leg == model.rightLeg) {
                this.impresence$rightLegState = new LegState(pos.immutable(), x, z);
            }

            this.minecraft.levelExtractor.setBlocksDirty(pos.getX() - 1, pos.getY(), pos.getZ() - 1, pos.getX() + 1, pos.getY(), pos.getZ() + 1);
        }
    }

    @Unique
    void impresence$resetLeg() {
        this.impresence$resetLeg(this.impresence$leftLegState);
        this.impresence$resetLeg(this.impresence$rightLegState);
    }

    @Unique
    void impresence$resetLeg(LegState state) {
        if (state == this.impresence$leftLegState) {
            this.impresence$leftLegState = LegState.EMPTY;
        } else if (state == this.impresence$rightLegState) {
            this.impresence$rightLegState = LegState.EMPTY;
        }
    }

    record LegState(BlockPos pos, int x, int z) {
        public static final LegState EMPTY = new LegState(BlockPos.ZERO, -1 , -1);
    }
}
