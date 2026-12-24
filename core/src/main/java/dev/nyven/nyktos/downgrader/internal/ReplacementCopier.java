package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;
import java.util.TreeSet;

/** Prepares the replacement classes that a converted jar needs. */
final class ReplacementCopier {

    private static final String OWN_METHODS = "OwnMethods";

    private final Replacements replacements;
    private final LibraryCalls calls;

    ReplacementCopier(Replacements replacements, LibraryCalls calls) {
        this.replacements = replacements;
        this.calls = calls;
    }

    /** Returns the given classes and all others they need, sorted by name. */
    List<ClassNode> copy(Collection<String> neededTypes) {
        Deque<String> open = new ArrayDeque<>(neededTypes);
        open.addAll(calls.usedClasses());
        TreeSet<String> names = new TreeSet<>();
        while (!open.isEmpty()) {
            String name = open.remove();
            ClassNode original = replacements.classNode(name);
            if (original == null || replacements.isShared(name) || !names.add(name)) {
                continue;
            }
            if (!calls.dispatchers(name).isEmpty()) {
                open.add(replacements.helper(OWN_METHODS));
            }
            original.accept(new ClassRemapper(new ClassNode(), new Remapper(Opcodes.ASM9) {
                @Override
                public String map(String internalName) {
                    open.add(internalName);
                    return internalName;
                }
            }));
        }
        List<ClassNode> copies = new ArrayList<>();
        for (String name : names) {
            ClassNode copy = new ClassNode();
            replacements.classNode(name).accept(copy);
            removeMarkers(copy);
            for (String method : calls.dispatchers(name)) {
                int space = method.indexOf(' ');
                copy.methods.add(dispatcher(name, method.substring(0, space), method.substring(space + 1)));
            }
            copies.add(copy);
        }
        return copies;
    }

    /** The annotations of the replacements are only for the downgrader. */
    private static void removeMarkers(ClassNode node) {
        node.invisibleAnnotations = withoutMarkers(node.invisibleAnnotations);
        for (MethodNode method : node.methods) {
            method.invisibleAnnotations = withoutMarkers(method.invisibleAnnotations);
        }
    }

    private static List<AnnotationNode> withoutMarkers(List<AnnotationNode> annotations) {
        return annotations == null ? null
                : new ArrayList<>(annotations.stream().filter(a -> a.desc.startsWith("Ljava/")).toList());
    }

    /**
     * Writes a method that calls the own method of the object if its class has one, and the replacement
     * otherwise.
     */
    private MethodNode dispatcher(String owner, String name, String descriptor) {
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC,
                LibraryCalls.DISPATCHER + name, descriptor, null, null);
        Type[] parameters = Type.getArgumentTypes(descriptor);
        Type result = Type.getReturnType(descriptor);
        String ownMethods = replacements.helper(OWN_METHODS);
        int locals = 0;
        for (Type parameter : parameters) {
            locals += parameter.getSize();
        }
        StringBuilder key = new StringBuilder(name).append('(');
        for (int i = 1; i < parameters.length; i++) {
            key.append(parameters[i].getDescriptor());
        }
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitLdcInsn(key.append(')').toString());
        method.visitMethodInsn(Opcodes.INVOKESTATIC, ownMethods, "find",
                "(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/reflect/Method;", false);
        method.visitVarInsn(Opcodes.ASTORE, locals);
        method.visitVarInsn(Opcodes.ALOAD, locals);
        Label replacement = new Label();
        method.visitJumpInsn(Opcodes.IFNULL, replacement);
        method.visitVarInsn(Opcodes.ALOAD, locals);
        method.visitVarInsn(Opcodes.ALOAD, 0);
        writeArguments(method, parameters);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, ownMethods, "invoke",
                "(Ljava/lang/reflect/Method;Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;", false);
        writeResult(method, result);
        method.visitLabel(replacement);
        method.visitFrame(Opcodes.F_APPEND, 1, new Object[] {"java/lang/reflect/Method"}, 0, null);
        int local = 0;
        for (Type parameter : parameters) {
            method.visitVarInsn(parameter.getOpcode(Opcodes.ILOAD), local);
            local += parameter.getSize();
        }
        method.visitMethodInsn(Opcodes.INVOKESTATIC, owner, name, descriptor, false);
        method.visitInsn(result.getOpcode(Opcodes.IRETURN));
        return method;
    }

    private static void writeArguments(MethodNode method, Type[] parameters) {
        GeneratedMethods.push(method, parameters.length - 1);
        method.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
        int local = 1;
        for (int i = 1; i < parameters.length; i++) {
            Type type = parameters[i];
            method.visitInsn(Opcodes.DUP);
            GeneratedMethods.push(method, i - 1);
            method.visitVarInsn(type.getOpcode(Opcodes.ILOAD), local);
            if (!GeneratedMethods.isReference(type)) {
                String wrapper = GeneratedMethods.wrapper(type);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, wrapper, "valueOf", "(" + type + ")L" + wrapper + ";",
                        false);
            }
            method.visitInsn(Opcodes.AASTORE);
            local += type.getSize();
        }
    }

    private static void writeResult(MethodNode method, Type result) {
        if (result.getSort() == Type.VOID) {
            method.visitInsn(Opcodes.POP);
        } else if (GeneratedMethods.isReference(result)) {
            method.visitTypeInsn(Opcodes.CHECKCAST, result.getInternalName());
        } else {
            String wrapper = GeneratedMethods.wrapper(result);
            method.visitTypeInsn(Opcodes.CHECKCAST, wrapper);
            method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, wrapper, result.getClassName() + "Value", "()" + result,
                    false);
        }
        method.visitInsn(result.getOpcode(Opcodes.IRETURN));
    }
}
