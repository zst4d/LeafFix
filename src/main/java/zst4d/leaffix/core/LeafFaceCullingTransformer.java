package zst4d.leaffix.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

public final class LeafFaceCullingTransformer implements IClassTransformer {
    private static final String VANILLA_RENDERER =
        "net.minecraft.client.renderer.BlockModelRenderer";
    private static final String FORGE_RENDERER =
        "net.minecraftforge.client.model.pipeline.ForgeBlockModelRenderer";

    private static final String BLOCK_STATE =
        "net/minecraft/block/state/IBlockState";
    private static final String SIDE_METHOD_DESC =
        "(Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;"
            + "Lnet/minecraft/util/EnumFacing;)Z";

    private static final String HOOK_OWNER =
        "zst4d/leaffix/hooks/LeafFaceCulling";
    private static final String HOOK_NAME = "shouldSideBeRendered";
    private static final String HOOK_DESC =
        "(Lnet/minecraft/block/state/IBlockState;"
            + "Lnet/minecraft/world/IBlockAccess;"
            + "Lnet/minecraft/util/math/BlockPos;"
            + "Lnet/minecraft/util/EnumFacing;)Z";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null || !isTarget(transformedName, name)) {
            return basicClass;
        }

        ClassNode classNode = new ClassNode();
        new ClassReader(basicClass).accept(classNode, 0);

        int patchedCalls = 0;

        for (MethodNode method : classNode.methods) {
            for (AbstractInsnNode instruction = method.instructions.getFirst();
                 instruction != null;
                 instruction = instruction.getNext()) {
                if (!(instruction instanceof MethodInsnNode)) {
                    continue;
                }

                MethodInsnNode call = (MethodInsnNode) instruction;
                if (call.getOpcode() == Opcodes.INVOKEINTERFACE
                    && BLOCK_STATE.equals(call.owner)
                    && SIDE_METHOD_DESC.equals(call.desc)) {
                    MethodInsnNode replacement = new MethodInsnNode(
                        Opcodes.INVOKESTATIC,
                        HOOK_OWNER,
                        HOOK_NAME,
                        HOOK_DESC,
                        false
                    );
                    method.instructions.set(call, replacement);
                    patchedCalls++;
                }
            }
        }

        if (patchedCalls == 0) {
            System.err.println("[LeafFix] No leaf-face call sites found in " + transformedName);
            return basicClass;
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        classNode.accept(writer);

        System.out.println(
            "[LeafFix] Patched " + patchedCalls + " leaf-face call site(s) in " + transformedName
        );
        return writer.toByteArray();
    }

    private static boolean isTarget(String transformedName, String name) {
        return VANILLA_RENDERER.equals(transformedName)
            || FORGE_RENDERER.equals(transformedName)
            || VANILLA_RENDERER.equals(name)
            || FORGE_RENDERER.equals(name);
    }
}
