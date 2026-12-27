package com.nstut.machinometry.rs.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import static org.objectweb.asm.Opcodes.*;

/** RS 1.6.16 has no quantitative transfer event. Observe the four controller
 * methods after normal return, retaining the original size across storage loops. */
public final class ControllerTransformer implements IClassTransformer {
    private static final String ROOT = "com/raoulvdberge/refinedstorage/";
    private static final String OBSERVER = "com/nstut/machinometry/rs/NetworkFlow";

    @Override public byte[] transform(String name, String mapped, byte[] bytes) {
        if (bytes == null || !"com.raoulvdberge.refinedstorage.tile.TileController".equals(mapped)) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.interfaces.contains(OBSERVER + "$Observed")) return bytes;
        for (int lane = 0; lane < 4; lane++) {
            boolean input = lane % 2 == 0;
            String method = (input ? "insert" : "extract") + (lane < 2 ? "Item" : "Fluid");
            String stack = lane < 2 ? "Lnet/minecraft/item/ItemStack;" : "Lnet/minecraftforge/fluids/FluidStack;";
            String desc = "(" + stack + (input ? "I" : "II") + "L" + ROOT + "api/util/Action;"
                    + (input ? "" : "Ljava/util/function/Predicate;") + ")" + stack;
            MethodNode original = null;
            for (Object entry : node.methods) {
                MethodNode candidate = (MethodNode) entry;
                if (candidate.name.equals("machinometry$" + method)) return bytes;
                if (candidate.name.equals(method) && candidate.desc.equals(desc)) original = candidate;
            }
            if (original == null || original.access != ACC_PUBLIC) return bytes;
            MethodNode wrapper = new MethodNode(ACC_PUBLIC, method, desc, original.signature, null);
            original.name = "machinometry$" + method;
            original.access = ACC_PRIVATE | ACC_SYNTHETIC;
            wrapper.visitCode();
            wrapper.visitVarInsn(ALOAD, 0);
            int index = 1;
            for (Type arg : Type.getArgumentTypes(desc)) wrapper.visitVarInsn(arg.getOpcode(ILOAD), index++);
            wrapper.visitMethodInsn(INVOKESPECIAL, node.name, original.name, desc, false);
            wrapper.visitInsn(DUP);
            wrapper.visitVarInsn(ALOAD, 0);
            wrapper.visitVarInsn(ALOAD, 1);
            wrapper.visitVarInsn(ILOAD, 2);
            wrapper.visitVarInsn(ALOAD, input ? 3 : 4);
            wrapper.visitInsn(ICONST_0 + lane);
            wrapper.visitMethodInsn(INVOKESTATIC, OBSERVER, "returned",
                    "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;ILjava/lang/Object;I)V", false);
            wrapper.visitInsn(ARETURN);
            wrapper.visitMaxs(0,0);
            wrapper.visitEnd();
            node.methods.add(wrapper);
        }
        String flowType = "L" + OBSERVER + ";";
        node.visitField(ACC_PRIVATE | ACC_TRANSIENT | ACC_SYNTHETIC, "machinometry$flow", flowType, null, null).visitEnd();
        MethodNode get = new MethodNode(ACC_PUBLIC, "machinometry$getFlow", "()" + flowType, null, null);
        get.visitCode();
        get.visitVarInsn(ALOAD, 0);
        get.visitFieldInsn(GETFIELD, node.name, "machinometry$flow", flowType);
        get.visitInsn(ARETURN);
        get.visitMaxs(0,0);
        get.visitEnd();
        node.methods.add(get);
        MethodNode set = new MethodNode(ACC_PUBLIC, "machinometry$setFlow", "(" + flowType + ")V", null, null);
        set.visitCode();
        set.visitVarInsn(ALOAD, 0);
        set.visitVarInsn(ALOAD, 1);
        set.visitFieldInsn(PUTFIELD, node.name, "machinometry$flow", flowType);
        set.visitInsn(RETURN);
        set.visitMaxs(0,0);
        set.visitEnd();
        node.methods.add(set);
        node.interfaces.add(OBSERVER + "$Observed");
        ClassWriter out = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(out);
        return out.toByteArray();
    }
}
