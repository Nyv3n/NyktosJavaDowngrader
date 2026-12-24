package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SimpleVerifier;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds places that use an object as an interface its class got after the target release, such as an
 * {@code ExecutorService} as {@code AutoCloseable}. The virtual machine would only notice when the
 * interface is called.
 */
final class LaterSupertypes {

    /** Interfaces of all targets that existing JDK classes got later. */
    private static final Set<String> INTERFACES = Set.of("java/lang/AutoCloseable", "java/lang/Comparable");

    private final ClassWorld target;
    private final ClassWorld newest;

    LaterSupertypes(ClassWorld target, ClassWorld newest) {
        this.target = target;
        this.newest = newest;
    }

    /** Returns the instructions with a problem, and what is wrong with each. */
    Map<AbstractInsnNode, String> find(ClassNode node, MethodNode method) throws IOException {
        Map<AbstractInsnNode, String> problems = new LinkedHashMap<>();
        if (!mentionsInterface(method)) {
            return problems;
        }
        Frame<BasicValue>[] frames;
        try {
            frames = new Analyzer<>(new Types(node)).analyze(node.name, method);
        } catch (AnalyzerException e) {
            return problems; // a class is missing, which is reported on its own
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
        for (int i = 0; i < frames.length; i++) {
            AbstractInsnNode instruction = method.instructions.get(i);
            List<Type> expected = operands(method, instruction);
            for (int k = 0; frames[i] != null && k < expected.size(); k++) {
                BasicValue value = frames[i].getStack(frames[i].getStackSize() - expected.size() + k);
                String problem = check(value.getType(), expected.get(k));
                if (problem != null) {
                    problems.put(instruction, problem);
                }
            }
        }
        return problems;
    }

    private String check(Type actual, Type expected) throws IOException {
        if (actual == null || actual.getSort() != Type.OBJECT || expected.getSort() != Type.OBJECT
                || !INTERFACES.contains(expected.getInternalName())
                || isSubtype(target, actual.getInternalName(), expected.getInternalName())
                || !isSubtype(newest, actual.getInternalName(), expected.getInternalName())) {
            return null;
        }
        return actual.getClassName() + " is no " + expected.getClassName() + " on Java " + target.release();
    }

    private static boolean mentionsInterface(MethodNode method) {
        for (AbstractInsnNode instruction : method.instructions) {
            for (Type type : operands(method, instruction)) {
                if (type.getSort() == Type.OBJECT && INTERFACES.contains(type.getInternalName())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Returns the types an instruction expects on top of the stack, as far as they matter here. */
    private static List<Type> operands(MethodNode method, AbstractInsnNode instruction) {
        List<Type> types = new ArrayList<>();
        if (instruction instanceof MethodInsnNode call) {
            if (call.getOpcode() != Opcodes.INVOKESTATIC && !call.owner.startsWith("[")) {
                types.add(Type.getObjectType(call.owner));
            }
            types.addAll(List.of(Type.getArgumentTypes(call.desc)));
        } else if (instruction instanceof FieldInsnNode field
                && (field.getOpcode() == Opcodes.PUTFIELD || field.getOpcode() == Opcodes.PUTSTATIC)) {
            types.add(Type.getType(field.desc));
        } else if (instruction.getOpcode() == Opcodes.ARETURN) {
            types.add(Type.getReturnType(method.desc));
        }
        return types;
    }

    private static boolean isSubtype(ClassWorld world, String name, String parent) throws IOException {
        return world.withSupertypes(name).stream().anyMatch(info -> info.name().equals(parent));
    }

    /** Answers the questions of the analyzer from the class files instead of loaded classes. */
    private final class Types extends SimpleVerifier {

        Types(ClassNode node) {
            super(Opcodes.ASM9, Type.getObjectType(node.name),
                    node.superName == null ? null : Type.getObjectType(node.superName),
                    node.interfaces.stream().map(Type::getObjectType).toList(), LanguageFeatures.isInterface(node));
        }

        private ClassInfo find(Type type) {
            try {
                return newest.find(type.getInternalName());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        @Override
        protected boolean isInterface(Type type) {
            ClassInfo info = find(type);
            return info != null && (info.access() & Opcodes.ACC_INTERFACE) != 0;
        }

        @Override
        protected Type getSuperClass(Type type) {
            ClassInfo info = find(type);
            return Type.getObjectType(info == null || info.superName() == null ? "java/lang/Object"
                    : info.superName());
        }

        @Override
        protected boolean isAssignableFrom(Type parent, Type type) {
            if (parent.equals(type) || parent.getInternalName().equals("java/lang/Object")) {
                return true;
            }
            if (parent.getSort() == Type.ARRAY || type.getSort() == Type.ARRAY) {
                return parent.getSort() != Type.ARRAY || type.getSort() == Type.ARRAY;
            }
            // Unknown classes and interfaces pass, as in the virtual machine.
            if (isInterface(parent) || find(type) == null || find(parent) == null) {
                return true;
            }
            try {
                return isSubtype(newest, type.getInternalName(), parent.getInternalName());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
