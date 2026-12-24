package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Calls the replacements instead of the missing methods. Runs after the {@link ClassChecker} found no
 * problem, and before the types get their new names.
 */
final class LibraryCalls {

    static final String DISPATCHER = "dispatch$";
    private static final String LAMBDA_FACTORY = "java/lang/invoke/LambdaMetafactory";

    private final Availability availability;
    private final Replacements replacements;
    private final TreeSet<String> usedClasses = new TreeSet<>();
    /** By class and name with descriptor: the replacements that need a dispatcher. */
    private final Map<String, TreeSet<String>> dispatchers = new TreeMap<>();

    LibraryCalls(Availability availability, Replacements replacements) {
        this.availability = availability;
        this.replacements = replacements;
    }

    /** Returns the classes with methods that are called. */
    TreeSet<String> usedClasses() {
        return usedClasses;
    }

    /** Returns the methods of a class that need a dispatcher, as name with descriptor. */
    TreeSet<String> dispatchers(String className) {
        return dispatchers.getOrDefault(className, new TreeSet<>());
    }

    void convert(ClassNode node) throws IOException {
        List<MethodNode> added = new ArrayList<>();
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                switch (instruction) {
                    case MethodInsnNode call -> convertCall(method.instructions, call);
                    case FieldInsnNode field -> convertField(method.instructions, field);
                    case TypeInsnNode type -> convertTypeTest(method.instructions, type);
                    case InvokeDynamicInsnNode call -> convertHandles(node, call, added);
                    default -> {
                    }
                }
            }
        }
        node.methods.addAll(added);
    }

    private void convertCall(InsnList code, MethodInsnNode instruction) throws IOException {
        Availability.Call call = availability.findMember(instruction.owner, instruction.name, instruction.desc).call();
        if (call == null) {
            useObjectMethod(instruction);
            return;
        }
        if (call.method() == null) {
            addCast(code, instruction, call);
            instruction.desc = call.descriptor();
            return;
        }
        boolean isSuperCall = instruction.getOpcode() == Opcodes.INVOKESPECIAL;
        MethodInsnNode replacement = new MethodInsnNode(Opcodes.INVOKESTATIC, call.method().owner(),
                use(call, isSuperCall), call.descriptor(), false);
        code.set(instruction, replacement);
        addCast(code, replacement, call);
        if (instruction.name.equals("<init>")) {
            // Below the new object are two references to the one that "new" made. It is never used.
            InsnList cleanup = new InsnList();
            cleanup.add(new InsnNode(Opcodes.DUP_X2));
            cleanup.add(new InsnNode(Opcodes.POP));
            cleanup.add(new InsnNode(Opcodes.POP));
            cleanup.add(new InsnNode(Opcodes.POP));
            code.insert(replacement, cleanup);
        }
    }

    /** An interface that becomes {@code Object} cannot be called as an interface any more. */
    private void useObjectMethod(MethodInsnNode instruction) throws IOException {
        Replacements.ErasedType erased = availability.erasedType(instruction.owner);
        if (erased != null && erased.substitute().equals("java/lang/Object")
                && instruction.getOpcode() == Opcodes.INVOKEINTERFACE) {
            instruction.setOpcode(Opcodes.INVOKEVIRTUAL);
            instruction.itf = false;
        }
    }

    private void convertField(InsnList code, FieldInsnNode instruction) throws IOException {
        Availability.Call call = availability.findMember(instruction.owner, instruction.name, instruction.desc).call();
        if (call != null) {
            code.set(instruction, new MethodInsnNode(Opcodes.INVOKESTATIC, call.method().owner(), use(call, true),
                    call.descriptor(), false));
        }
    }

    private void convertTypeTest(InsnList code, TypeInsnNode instruction) throws IOException {
        Replacements.ErasedType erased = availability.erasedType(instruction.desc);
        if (erased == null) {
            return;
        }
        boolean isTest = instruction.getOpcode() == Opcodes.INSTANCEOF;
        String helper = isTest ? erased.testMethod()
                : instruction.getOpcode() == Opcodes.CHECKCAST ? erased.castMethod() : null;
        if (helper != null) {
            String owner = replacements.helper("ErasedTypes");
            usedClasses.add(owner);
            code.set(instruction, new MethodInsnNode(Opcodes.INVOKESTATIC, owner, helper,
                    isTest ? "(Ljava/lang/Object;)Z" : "(Ljava/lang/Object;)Ljava/lang/Object;", false));
        }
    }

    private void convertHandles(ClassNode node, InvokeDynamicInsnNode instruction, List<MethodNode> added)
            throws IOException {
        for (int i = 0; i < instruction.bsmArgs.length; i++) {
            if (!(instruction.bsmArgs[i] instanceof Handle handle)) {
                continue;
            }
            Availability.Call call = availability.findMember(handle.getOwner(), handle.getName(), handle.getDesc())
                    .call();
            if (call != null) {
                MethodNode bridge = bridge(node, handle, instruction, call, added.size());
                added.add(bridge);
                instruction.bsmArgs[i] = new Handle(Opcodes.H_INVOKESTATIC, node.name, bridge.name, bridge.desc,
                        LanguageFeatures.isInterface(node));
            }
        }
    }

    /**
     * Writes a method for a method reference. The lambda factory wants exactly the types of the call, and
     * the replacement can have more general ones.
     */
    private MethodNode bridge(ClassNode node, Handle handle, InvokeDynamicInsnNode instruction,
                              Availability.Call call, int number) {
        boolean isStatic = handle.getTag() == Opcodes.H_INVOKESTATIC || handle.getTag() == Opcodes.H_NEWINVOKESPECIAL;
        List<Type> parameters = new ArrayList<>();
        if (!isStatic) {
            Type[] captured = Type.getArgumentTypes(instruction.desc);
            boolean isBound = instruction.bsm.getOwner().equals(LAMBDA_FACTORY) && captured.length > 0;
            parameters.add(isBound ? captured[0] : Type.getObjectType(handle.getOwner()));
        }
        parameters.addAll(List.of(Type.getArgumentTypes(handle.getDesc())));
        Type result = handle.getTag() == Opcodes.H_NEWINVOKESPECIAL ? Type.getObjectType(handle.getOwner())
                : Type.getReturnType(handle.getDesc());
        MethodNode bridge = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                "nyktos$reference$" + number,
                Type.getMethodDescriptor(result, parameters.toArray(new Type[0])), null, null);
        int local = 0;
        for (Type type : parameters) {
            bridge.visitVarInsn(type.getOpcode(Opcodes.ILOAD), local);
            local += type.getSize();
        }
        if (call.method() == null) {
            int opcode = switch (handle.getTag()) {
                case Opcodes.H_INVOKESTATIC -> Opcodes.INVOKESTATIC;
                case Opcodes.H_INVOKEINTERFACE -> Opcodes.INVOKEINTERFACE;
                case Opcodes.H_INVOKESPECIAL -> Opcodes.INVOKESPECIAL;
                default -> Opcodes.INVOKEVIRTUAL;
            };
            bridge.visitMethodInsn(opcode, handle.getOwner(), handle.getName(), call.descriptor(),
                    handle.isInterface());
        } else {
            bridge.visitMethodInsn(Opcodes.INVOKESTATIC, call.method().owner(),
                    use(call, handle.getTag() == Opcodes.H_INVOKESPECIAL), call.descriptor(), false);
        }
        addCast(bridge.instructions, bridge.instructions.getLast(), call);
        bridge.visitInsn(result.getOpcode(Opcodes.IRETURN));
        return bridge;
    }

    private static void addCast(InsnList code, AbstractInsnNode call, Availability.Call target) {
        if (target.castTo() != null && GeneratedMethods.isReference(target.castTo())) {
            code.insert(call, new TypeInsnNode(Opcodes.CHECKCAST, target.castTo().getInternalName()));
        }
    }

    /** Notes that a replacement is needed and returns the name of the method to call. */
    private String use(Availability.Call call, boolean isDirect) {
        Replacements.Method method = call.method();
        usedClasses.add(method.owner());
        if (isDirect || !call.dispatch()) {
            return method.name();
        }
        dispatchers.computeIfAbsent(method.owner(), owner -> new TreeSet<>())
                .add(ClassInfo.key(method.name(), method.descriptor()));
        return DISPATCHER + method.name();
    }
}
