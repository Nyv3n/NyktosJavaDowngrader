package dev.nyven.nyktos.downgrader.internal;

import dev.nyven.nyktos.downgrader.JavaTarget;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.RecordComponentNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Converts language features that need support by the virtual machine. The code that replaces them goes
 * into the class itself.
 */
final class LanguageFeatures {

    private static final int STRING_CONCATENATION_SINCE = 9;
    private static final int NESTED_ACCESS_SINCE = 11;
    private static final int RECORDS_SINCE = 16;
    private static final int SEALED_TYPES_SINCE = 17;

    /** Constants that hold what is removed from a class. The replacements for {@code Class} read them. */
    private static final String RECORD_FACTS = "$nyktos$record";
    private static final String SEALED_FACTS = "$nyktos$sealed";

    private static final String TARGET_ANNOTATION = "Ljava/lang/annotation/Target;";

    private final JavaTarget target;
    private final NestedAccess nestedAccess;

    /**
     * Creates the conversion for one run.
     *
     * @param nestedAccess the access between nested classes, only needed for Java 8
     */
    LanguageFeatures(JavaTarget target, NestedAccess nestedAccess) {
        this.target = target;
        this.nestedAccess = nestedAccess;
    }

    void convert(ClassNode node) {
        convertDynamicCalls(node);
        if (target.release() < RECORDS_SINCE && "java/lang/Record".equals(node.superName)) {
            convertRecord(node);
        }
        if (target.release() < SEALED_TYPES_SINCE && node.permittedSubclasses != null) {
            addFacts(node, SEALED_FACTS, node.permittedSubclasses.stream()
                    .map(Availability::className).collect(Collectors.joining(",")));
            node.permittedSubclasses = null;
        }
        if (target.release() < NESTED_ACCESS_SINCE) {
            nestedAccess.convert(node);
        }
        removeUnknownAnnotationTargets(node);
    }

    private void convertDynamicCalls(ClassNode node) {
        List<MethodNode> added = new ArrayList<>();
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction instanceof InvokeDynamicInsnNode call) {
                    String name = "nyktos$" + call.name + '$' + added.size();
                    MethodNode replacement = switch (call.bsm.getOwner()) {
                        case "java/lang/runtime/SwitchBootstraps" ->
                                GeneratedMethods.patternSwitch(name, call);
                        case "java/lang/runtime/ObjectMethods" -> target.release() < RECORDS_SINCE
                                ? GeneratedMethods.recordMethod(name, call) : null;
                        case "java/lang/invoke/StringConcatFactory" ->
                                target.release() < STRING_CONCATENATION_SINCE
                                        ? GeneratedMethods.concatenation(name, call) : null;
                        default -> null;
                    };
                    if (replacement != null && isWholeMethod(method, call)) {
                        replaceBody(method, replacement);
                    } else if (replacement != null) {
                        GeneratedMethods.setLine(replacement, instruction);
                        added.add(replacement);
                        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, node.name,
                                replacement.name, replacement.desc, isInterface(node)));
                    }
                }
            }
        }
        node.methods.addAll(added);
    }

    /** Returns whether a method only passes its own parameters to the call, like the ones of a record. */
    private static boolean isWholeMethod(MethodNode method, InvokeDynamicInsnNode call) {
        List<AbstractInsnNode> code = Stream.of(method.instructions.toArray())
                .filter(instruction -> instruction.getOpcode() >= 0).toList();
        int parameters = code.indexOf(call);
        // With one slot each, the parameters have the same numbers in the replacement.
        return code.size() == parameters + 2 && Type.getArgumentTypes(call.desc).length == parameters
                && IntStream.range(0, parameters).allMatch(i -> code.get(i).getOpcode() == Opcodes.ALOAD
                        && ((VarInsnNode) code.get(i)).var == i);
    }

    /** Exchanges the code, but keeps the labels, because lines and names of variables refer to them. */
    private static void replaceBody(MethodNode method, MethodNode replacement) {
        for (AbstractInsnNode instruction : method.instructions.toArray()) {
            if (instruction.getOpcode() == Opcodes.INVOKEDYNAMIC) {
                method.instructions.insertBefore(instruction, replacement.instructions);
                method.instructions.remove(instruction);
            } else if (instruction.getOpcode() >= 0) {
                method.instructions.remove(instruction);
            }
        }
    }

    private static void convertRecord(ClassNode node) {
        List<RecordComponentNode> components = node.recordComponents == null ? List.of() : node.recordComponents;
        addFacts(node, RECORD_FACTS, components.stream()
                .map(component -> component.name).collect(Collectors.joining(",")));
        node.recordComponents = null;
        node.access &= ~Opcodes.ACC_RECORD;
        node.superName = "java/lang/Object";
        for (MethodNode method : node.methods) {
            if (method.name.equals("<init>")) {
                for (AbstractInsnNode instruction : method.instructions) {
                    if (instruction instanceof MethodInsnNode call && call.owner.equals("java/lang/Record")
                            && call.name.equals("<init>")) {
                        call.owner = "java/lang/Object";
                    }
                }
            }
        }
    }

    private static void addFacts(ClassNode node, String name, String facts) {
        // Private, because other constants would change the computed serialVersionUID. In an interface
        // only public ones are allowed.
        int access = isInterface(node) ? Opcodes.ACC_PUBLIC : Opcodes.ACC_PRIVATE;
        node.fields.add(new FieldNode(access | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_SYNTHETIC,
                name, "Ljava/lang/String;", null, facts));
    }

    /** An annotation can name targets that are newer. On an older version they have no meaning. */
    private void removeUnknownAnnotationTargets(ClassNode node) {
        Set<String> unknown = target.release() < 9 ? Set.of("MODULE", "RECORD_COMPONENT")
                : target.release() < RECORDS_SINCE ? Set.of("RECORD_COMPONENT") : Set.of();
        if (unknown.isEmpty() || node.visibleAnnotations == null) {
            return;
        }
        for (AnnotationNode annotation : node.visibleAnnotations) {
            if (annotation.desc.equals(TARGET_ANNOTATION)) {
                ((List<?>) annotation.values.get(1))
                        .removeIf(value -> value instanceof String[] constant && unknown.contains(constant[1]));
            }
        }
    }

    static boolean isInterface(ClassNode node) {
        return (node.access & Opcodes.ACC_INTERFACE) != 0;
    }
}
