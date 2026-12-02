package zst4d.leaffix;

import net.minecraftforge.fml.common.Mod;

@Mod(
    modid = LeafFix.MODID,
    name = LeafFix.NAME,
    version = LeafFix.VERSION,
    acceptedMinecraftVersions = "[1.12.2]",
    dependencies = "required-after:mixinbooter@[12.4,)",
    clientSideOnly = true
)
public final class LeafFix {
    public static final String MODID = "leaffix";
    public static final String NAME = "LeafFix";
    public static final String VERSION = "0.1.0";
}
