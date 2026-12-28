package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Gives nested classes access to each other's private members. The JVM only allows this since Java 11.
 *
 * <p>Fields and constructors become package-private. Methods get a static accessor instead, as a
 * package-private method could override another one.
 */
final class NestedAccess {

    private static final String ACCESSOR = "nyktos$access$";
    private static final String REFERENCE = "nyktos$private$";
    private static final String LAMBDA_FACTORY = "java/lang/invoke/LambdaMetafactory";

    private final Map<String, ClassInfo> input;
    private final Set<String> used = new HashSet<>();

    NestedAccess(Map<String, ClassInfo> input) {
        this.input = input;
    }

    /** Collects the private members a class uses. Must run for all classes before converting. */
    void collect(ClassNode node) {
        String user = node.name;
        node.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                                             String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                        use(user, owner, name, descriptor);
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String name, String descriptor,
                                                boolean isInterface) {
                        use(user, owner, name, descriptor);
                    }

                    @Override
                    public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrap,
                                                       Object... arguments) {
                        for (Object argument : arguments) {
                            if (argument instanceof Handle handle) {
                                use(user, handle.getOwner(), handle.getName(), handle.getDesc());
                            }
                        }
                    }
                };
            }
        });
    }

    private void use(String user, String owner, String name, String descriptor) {
        if (!owner.equals(user) && isPrivate(owner, name, descriptor)) {
            used.add(id(owner, name, descriptor));
        }
    }

    private boolean isPrivate(String owner, String name, String descriptor) {
        ClassInfo info = input.get(owner);
        Integer access = info == null ? null : info.members().get(ClassInfo.key(name, descriptor));
        return access != null && (access & Opcodes.ACC_PRIVATE) != 0;
    }

    private static String id(String owner, String name, String descriptor) {
        return owner + '.' + ClassInfo.key(name, descriptor);
    }

    void convert(ClassNode node) {
        node.nestHostClass = null;
        node.nestMembers = null;
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call) {
                    convertCall(node, call);
                } else if (instruction instanceof InvokeDynamicInsnNode call) {
                    for (int i = 0; i < call.bsmArgs.length; i++) {
                        if (call.bsmArgs[i] instanceof Handle handle) {
                            call.bsmArgs[i] = convertHandle(node, handle);
                        }
                    }
                }
            }
        }
        for (FieldNode field : node.fields) {
            if (used.contains(id(node.name, field.name, field.desc))) {
                field.access &= ~Opcodes.ACC_PRIVATE;
            }
        }
        List<MethodNode> accessors = new ArrayList<>();
        for (MethodNode method : node.methods) {
            if (used.contains(id(node.name, method.name, method.desc))) {
                if (method.name.equals("<init>")) {
                    method.access &= ~Opcodes.ACC_PRIVATE;
                } else {
                    accessors.add(accessor(node, method));
                }
            }
        }
        node.methods.addAll(accessors);
    }

    /**
     * Redirects references to private methods and constructors of other classes to a method in this class. The JVM
     * implements them with a class of its own, which only has access since Java 15.
     */
    void convertReferences(ClassNode node) {
        List<MethodNode> added = new ArrayList<>();
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode instruction : method.instructions) {
                if (!(instruction instanceof InvokeDynamicInsnNode call) || !call.bsm.getOwner().equals(LAMBDA_FACTORY)) {
                    continue;
                }
                for (int i = 0; i < call.bsmArgs.length; i++) {
                    if (call.bsmArgs[i] instanceof Handle handle && !handle.getOwner().equals(node.name)
                            && isPrivate(handle.getOwner(), handle.getName(), handle.getDesc())) {
                        MethodNode target = referenceTarget(REFERENCE + added.size(), handle);
                        GeneratedMethods.setLine(target, call);
                        added.add(target);
                        call.bsmArgs[i] = new Handle(Opcodes.H_INVOKESTATIC, node.name, target.name, target.desc,
                                LanguageFeatures.isInterface(node));
                    }
                }
            }
        }
        node.methods.addAll(added);
    }

    private static MethodNode referenceTarget(String name, Handle handle) {
        boolean isConstructor = handle.getTag() == Opcodes.H_NEWINVOKESPECIAL;
        String descriptor = isConstructor
                ? Type.getMethodDescriptor(Type.getObjectType(handle.getOwner()), Type.getArgumentTypes(handle.getDesc()))
                : accessorDescriptor(handle.getOwner(), handle.getDesc(), handle.getTag() == Opcodes.H_INVOKESTATIC);
        MethodNode method = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, name,
                descriptor, null, null);
        if (isConstructor) {
            method.visitTypeInsn(Opcodes.NEW, handle.getOwner());
            method.visitInsn(Opcodes.DUP);
        }
        loadParameters(method);
        int opcode = switch (handle.getTag()) {
            case Opcodes.H_INVOKESTATIC -> Opcodes.INVOKESTATIC;
            case Opcodes.H_INVOKEINTERFACE -> Opcodes.INVOKEINTERFACE;
            case Opcodes.H_NEWINVOKESPECIAL -> Opcodes.INVOKESPECIAL;
            default -> Opcodes.INVOKEVIRTUAL;
        };
        method.visitMethodInsn(opcode, handle.getOwner(), handle.getName(), handle.getDesc(), handle.isInterface());
        method.visitInsn(Type.getReturnType(descriptor).getOpcode(Opcodes.IRETURN));
        return method;
    }

    private static void loadParameters(MethodNode method) {
        int local = 0;
        for (Type type : Type.getArgumentTypes(method.desc)) {
            method.visitVarInsn(type.getOpcode(Opcodes.ILOAD), local);
            local += type.getSize();
        }
    }

    private void convertCall(ClassNode node, MethodInsnNode call) {
        if (call.name.equals("<init>") || !isPrivate(call.owner, call.name, call.desc)) {
            return;
        }
        if (!call.owner.equals(node.name)) {
            call.desc = accessorDescriptor(call.owner, call.desc, call.getOpcode() == Opcodes.INVOKESTATIC);
            call.name = ACCESSOR + call.name;
            call.setOpcode(Opcodes.INVOKESTATIC);
        } else if (call.getOpcode() != Opcodes.INVOKESTATIC) {
            call.setOpcode(Opcodes.INVOKESPECIAL);
        }
    }

    private Handle convertHandle(ClassNode node, Handle handle) {
        if (handle.getTag() < Opcodes.H_INVOKEVIRTUAL || handle.getTag() == Opcodes.H_NEWINVOKESPECIAL
                || !isPrivate(handle.getOwner(), handle.getName(), handle.getDesc())) {
            return handle;
        }
        boolean isStatic = handle.getTag() == Opcodes.H_INVOKESTATIC;
        if (!handle.getOwner().equals(node.name)) {
            return new Handle(Opcodes.H_INVOKESTATIC, handle.getOwner(), ACCESSOR + handle.getName(),
                    accessorDescriptor(handle.getOwner(), handle.getDesc(), isStatic), handle.isInterface());
        }
        return isStatic ? handle : new Handle(Opcodes.H_INVOKESPECIAL, handle.getOwner(), handle.getName(),
                handle.getDesc(), handle.isInterface());
    }

    private static MethodNode accessor(ClassNode node, MethodNode method) {
        boolean isStatic = (method.access & Opcodes.ACC_STATIC) != 0;
        boolean isInterface = LanguageFeatures.isInterface(node);
        String descriptor = accessorDescriptor(node.name, method.desc, isStatic);
        MethodNode accessor = new MethodNode(
                Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC | (isInterface ? Opcodes.ACC_PUBLIC : 0),
                ACCESSOR + method.name, descriptor, null, method.exceptions.toArray(new String[0]));
        loadParameters(accessor);
        accessor.visitMethodInsn(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, method.name,
                method.desc, isInterface);
        accessor.visitInsn(Type.getReturnType(descriptor).getOpcode(Opcodes.IRETURN));
        return accessor;
    }

    private static String accessorDescriptor(String owner, String descriptor, boolean isStatic) {
        return isStatic ? descriptor : "(L" + owner + ';' + descriptor.substring(1);
    }
}
