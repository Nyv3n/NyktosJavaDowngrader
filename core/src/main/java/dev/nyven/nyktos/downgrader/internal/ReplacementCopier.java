package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.ClassVisitor;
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
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Prepares the replacement classes that a converted jar needs. Starts at the converted classes and follows
 * everything they use. Static methods that nothing uses are left out.
 */
final class ReplacementCopier {

    private static final String OWN_METHODS = "OwnMethods";

    private final Replacements replacements;
    private final Map<String, ClassNode> copies = new TreeMap<>();
    private final Set<String> usedMethods = new HashSet<>();
    private final Deque<MethodNode> open = new ArrayDeque<>();
    private final ClassVisitor finder = new ClassRemapper(new ClassNode(), new Remapper(Opcodes.ASM9) {
        @Override
        public String map(String internalName) {
            use(internalName);
            return internalName;
        }

        @Override
        public String mapMethodName(String owner, String name, String descriptor) {
            use(owner, name, descriptor);
            return name;
        }
    });

    ReplacementCopier(Replacements replacements) {
        this.replacements = replacements;
    }

    /** Returns what the given classes need, sorted by name. */
    List<ClassNode> copy(List<ClassNode> users) {
        users.forEach(user -> user.accept(finder));
        while (!open.isEmpty()) {
            open.remove().accept(finder);
        }
        for (ClassNode copy : copies.values()) {
            copy.methods.removeIf(method -> isOptional(copy.name, method)
                    && !usedMethods.contains(key(copy.name, method.name, method.desc)));
            // This list can name classes that only an unused method needs.
            copy.innerClasses.removeIf(nested -> replacements.classNode(nested.name) != null
                    && !copies.containsKey(nested.name));
        }
        return List.copyOf(copies.values());
    }

    private void use(String className) {
        if (!isCopied(className) || copies.containsKey(className)) {
            return;
        }
        ClassNode copy = copyOf(className);
        copies.put(className, copy);
        use(copy.superName);
        copy.interfaces.forEach(this::use);
        copy.fields.forEach(field -> field.accept(finder));
        copy.methods.stream().filter(method -> !isOptional(className, method)).forEach(open::add);
    }

    private void use(String owner, String name, String descriptor) {
        if (!isCopied(owner)) {
            return;
        }
        use(owner);
        if (!usedMethods.add(key(owner, name, descriptor))) {
            return;
        }
        ClassNode copy = copies.get(owner);
        if (name.startsWith(LibraryCalls.DISPATCHER)) {
            MethodNode dispatcher =
                    dispatcher(owner, name.substring(LibraryCalls.DISPATCHER.length()), descriptor);
            copy.methods.add(dispatcher);
            open.add(dispatcher);
            return;
        }
        for (MethodNode method : copy.methods) {
            if (method.name.equals(name) && method.desc.equals(descriptor)) {
                if (isOptional(owner, method)) {
                    open.add(method);
                }
                return;
            }
        }
        use(copy.superName, name, descriptor);
    }

    private boolean isCopied(String className) {
        return className != null && replacements.classNode(className) != null && !replacements.isShared(className);
    }

    /**
     * Returns whether a method can be left out. A class that replaces a type stays complete, because other
     * jars can share it.
     */
    private boolean isOptional(String className, MethodNode method) {
        return (method.access & Opcodes.ACC_STATIC) != 0 && !method.name.equals("<clinit>")
                && !replacements.isType(className);
    }

    private static String key(String owner, String name, String descriptor) {
        return owner + '.' + ClassInfo.key(name, descriptor);
    }

    /** Copies a class without its annotations, which are only for the downgrader. */
    private ClassNode copyOf(String name) {
        ClassNode node = new ClassNode();
        replacements.classNode(name).accept(node);
        node.invisibleAnnotations = withoutMarkers(node.invisibleAnnotations);
        for (MethodNode method : node.methods) {
            method.invisibleAnnotations = withoutMarkers(method.invisibleAnnotations);
        }
        return node;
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
