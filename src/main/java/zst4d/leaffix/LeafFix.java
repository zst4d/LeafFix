package zst4d.leaffix;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;

@Mod(modid = LeafFix.MODID, name = LeafFix.NAME, version = LeafFix.VERSION, acceptedMinecraftVersions = "[1.12.2]")
public final class LeafFix {
    public static final String MODID = "leaffix";
    public static final String NAME = "LeafFix";
    public static final String VERSION = "0.1.0";

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        // The leaf-face culling hook will be added in the next implementation commit.
    }
}
