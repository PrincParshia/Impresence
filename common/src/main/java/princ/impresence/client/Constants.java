package princ.impresence.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import princ.impresence.client.duck.MinecraftDuck;

public class Constants {
    public static final String NAMESPACE = "impresence";
    public static final String NAME = "Impresence";
    public static final Logger LOG = LoggerFactory.getLogger(NAME);

    public static Minecraft minecraft() {
        return Minecraft.getInstance();
    }

    public static MinecraftDuck minecraftDuck() {
        return (MinecraftDuck) minecraft();
    }

    public static boolean footprintable(BlockState blockState) {
        return blockState.is(Blocks.SNOW) || blockState.is(Blocks.SNOW_BLOCK) || blockState.is(Blocks.SAND) || blockState.is(Blocks.RED_SAND);
    }
}