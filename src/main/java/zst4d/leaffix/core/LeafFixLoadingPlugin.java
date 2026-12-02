package zst4d.leaffix.core;

import java.util.Map;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.Name("LeafFix")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.SortingIndex(1011)
@IFMLLoadingPlugin.TransformerExclusions({"zst4d.leaffix.core"})
public final class LeafFixLoadingPlugin implements IFMLLoadingPlugin {
    @Override
    public String[] getASMTransformerClass() {
        return new String[] {"zst4d.leaffix.core.LeafFaceCullingTransformer"};
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
        // No launch-time state is required.
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
