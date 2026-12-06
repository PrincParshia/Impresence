package princ.impresence.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import princ.impresence.client.features.Footprint;
import princ.impresence.client.duck.MinecraftDuck;

@Mixin(Minecraft.class)
public class MinecraftMixin implements MinecraftDuck {

    @Unique
    Footprint impresence$footprint = new Footprint();

    @Override
    public Footprint impresence$footprint() {
        return this.impresence$footprint;
    }
}
