package dev.nyven.nyktos.downgrader.internal;

import dev.nyven.nyktos.downgrader.Problem;

import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.signature.SignatureReader;
import org.objectweb.asm.signature.SignatureVisitor;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.ModuleNode;
import org.objectweb.asm.tree.ModuleProvideNode;
import org.objectweb.asm.tree.ModuleRequireNode;
import org.objectweb.asm.tree.MultiANewArrayInsnNode;
import org.objectweb.asm.tree.RecordComponentNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Finds everything in the input that is missing on the target and cannot be replaced.
 *
 * <p>Debug data (the types of local variables) and the list of nested classes are not checked: they
 * have no effect on how a class runs.
 */
final class ClassChecker {

    private static final int DYNAMIC_CONSTANTS_SINCE = 11;
    private static final String LAMBDA_FACTORY = "java/lang/invoke/LambdaMetafactory";

    private final Availability availability;
    private final Replacements replacements;
    private final LaterSupertypes laterSupertypes;
    private final Set<Problem> problems = new LinkedHashSet<>();
    private final Set<String> reportedUnknown = new HashSet<>();
    private final Set<String> neededTypes = new TreeSet<>();

    // The place that is being checked.
    private ClassNode node;
    private String member;
    private int line;
    private boolean needsReplacement;

    /**
     * Creates a checker for one run.
     *
     * @param replacements the replacements, or {@code null} to check a result that must not need any
     */
    ClassChecker(Availability availability, Replacements replacements) {
        this.availability = availability;
        this.replacements = replacements;
        laterSupertypes = new LaterSupertypes(availability.target(), availability.newest());
    }

    /** Returns the problems of all classes checked so far. */
    List<Problem> problems() {
        return List.copyOf(problems);
    }

    /** Returns the replacement classes for the missing types found so far. */
    Set<String> neededTypes() {
        return neededTypes;
    }

    /**
     * Checks a class.
     *
     * @return whether the class uses something that has a replacement
     */
    boolean check(ClassNode node) throws IOException {
        this.node = node;
        member = null;
        line = 0;
        needsReplacement = false;
        checkHeader();
        if (replacements != null) {
            checkSignatures();
        }
        for (FieldNode field : node.fields) {
            member = field.name;
            checkDescriptor(field.desc);
            checkSignature(field.signature);
            checkAnnotations(field.visibleAnnotations, field.invisibleAnnotations);
            checkAnnotations(field.visibleTypeAnnotations, field.invisibleTypeAnnotations);
        }
        for (MethodNode method : node.methods) {
            member = method.name;
            line = firstLine(method.instructions.getFirst());
            checkMethod(method);
        }
        return needsReplacement;
    }

    private void checkHeader() throws IOException {
        if (node.superName != null) {
            checkClass(node.superName);
        }
        checkClasses(node.interfaces);
        for (String type : node.interfaces) {
            if (availability.erasedType(type) != null) {
                report("a class that implements " + Availability.className(type) + " cannot be converted");
            }
        }
        checkSignature(node.signature);
        checkAnnotations(node.visibleAnnotations, node.invisibleAnnotations);
        checkAnnotations(node.visibleTypeAnnotations, node.invisibleTypeAnnotations);
        if (node.recordComponents != null) {
            for (RecordComponentNode component : node.recordComponents) {
                checkSignature(component.signature);
                checkAnnotations(component.visibleAnnotations, component.invisibleAnnotations);
                checkAnnotations(component.visibleTypeAnnotations, component.invisibleTypeAnnotations);
            }
        }
        if (node.module != null) {
            checkModule(node.module);
        }
        if ((node.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE | Opcodes.ACC_MODULE)) == 0) {
            for (Availability.Missing missing : availability.findUnimplemented(node.name)) {
                report(missing);
            }
        }
    }

    /** Checks what other jars see, and that no two methods become the same. */
    private void checkSignatures() throws IOException {
        Set<String> signatures = new HashSet<>();
        for (MethodNode method : node.methods) {
            member = method.name;
            line = firstLine(method.instructions.getFirst());
            checkPublicSignature(method.access, method.desc);
            if (!signatures.add(ClassInfo.key(method.name, availability.mapDescriptor(method.desc)))) {
                report("another method has the same signature after the conversion");
            }
        }
        line = 0;
        for (FieldNode field : node.fields) {
            member = field.name;
            checkPublicSignature(field.access, field.desc);
        }
        member = null;
    }

    private void checkPublicSignature(int access, String descriptor) throws IOException {
        boolean isVisible = (node.access & Opcodes.ACC_PUBLIC) != 0
                && (access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) != 0;
        if (!isVisible) {
            return;
        }
        for (Type type : Availability.signatureTypes(descriptor)) {
            String replaced = availability.replacedType(type.getInternalName());
            if (replaced != null && !replacements.isShared(replaced)) {
                report(type.getClassName() + " is replaced by an own class, so it cannot be in a public or"
                        + " protected signature");
            }
        }
    }

    private void checkModule(ModuleNode module) throws IOException {
        for (ModuleRequireNode require : module.requires) {
            report(availability.checkModule(require.module));
        }
        checkClasses(module.uses);
        if (module.provides != null) {
            for (ModuleProvideNode provide : module.provides) {
                checkClass(provide.service);
            }
        }
    }

    private void checkMethod(MethodNode method) throws IOException {
        checkDescriptor(method.desc);
        checkSignature(method.signature);
        checkClasses(method.exceptions);
        checkAnnotations(method.visibleAnnotations, method.invisibleAnnotations);
        checkAnnotations(method.visibleTypeAnnotations, method.invisibleTypeAnnotations);
        checkParameterAnnotations(method.visibleParameterAnnotations);
        checkParameterAnnotations(method.invisibleParameterAnnotations);
        checkAnnotationValue(method.annotationDefault);
        Map<AbstractInsnNode, String> wrongTypes = laterSupertypes.find(node, method);
        for (AbstractInsnNode instruction : method.instructions) {
            checkInstruction(method, instruction);
            if (wrongTypes.containsKey(instruction)) {
                report(wrongTypes.get(instruction));
            }
        }
        for (TryCatchBlockNode block : method.tryCatchBlocks) {
            line = firstLine(block.handler);
            if (block.type != null) {
                checkClass(block.type);
            }
            checkAnnotations(block.visibleTypeAnnotations, block.invisibleTypeAnnotations);
        }
    }

    private void checkInstruction(MethodNode method, AbstractInsnNode instruction) throws IOException {
        checkAnnotations(instruction.visibleTypeAnnotations, instruction.invisibleTypeAnnotations);
        switch (instruction) {
            case LineNumberNode number -> line = number.line;
            case TypeInsnNode type -> {
                checkClass(type.desc);
                checkTypeTest(type);
            }
            case MultiANewArrayInsnNode array -> checkDescriptor(array.desc);
            case FieldInsnNode field -> checkMember(field.owner, field.name, field.desc);
            case MethodInsnNode call -> {
                Availability.Call replacement = checkMember(call.owner, call.name, call.desc);
                if (replacement != null && call.name.equals("<init>") && !isPlainConstructorCall(method, call)) {
                    report("the replacement for " + Availability.memberName(call.owner, call.name, call.desc)
                            + " cannot be used in super(...)");
                }
            }
            case LdcInsnNode constant -> checkConstant(constant.cst);
            case InvokeDynamicInsnNode dynamic -> {
                checkDescriptor(dynamic.desc);
                checkConstant(dynamic.bsm);
                for (Object argument : dynamic.bsmArgs) {
                    checkConstant(argument);
                }
                checkLambda(dynamic);
            }
            case FrameNode frame -> {
                checkFrameTypes(frame.local);
                checkFrameTypes(frame.stack);
            }
            default -> {
            }
        }
    }

    /** Frames matter: the virtual machine loads these classes when it verifies the method. */
    private void checkFrameTypes(List<Object> types) throws IOException {
        if (types == null) {
            return;
        }
        for (Object type : types) {
            if (type instanceof String name) {
                checkClass(name);
            }
        }
    }

    private void checkTypeTest(TypeInsnNode instruction) throws IOException {
        Type type = Type.getObjectType(instruction.desc);
        boolean isArray = type.getSort() == Type.ARRAY;
        Replacements.ErasedType erased = availability.erasedType(
                isArray ? type.getElementType().getInternalName() : instruction.desc);
        if (instruction.getOpcode() == Opcodes.INSTANCEOF && erased != null
                && (isArray || erased.testMethod() == null)) {
            report("instanceof " + type.getClassName() + " cannot be converted");
        }
    }

    private void checkLambda(InvokeDynamicInsnNode instruction) throws IOException {
        Type type = Type.getReturnType(instruction.desc);
        if (instruction.bsm.getOwner().equals(LAMBDA_FACTORY)
                && availability.erasedType(type.getInternalName()) != null) {
            report("a lambda for " + type.getClassName() + " cannot be converted");
        }
    }

    /** A constructor is only replaced in {@code new X(...)}, where the compiler writes "new" and "dup". */
    private static boolean isPlainConstructorCall(MethodNode method, MethodInsnNode call) {
        boolean found = false;
        for (AbstractInsnNode instruction : method.instructions) {
            if (instruction instanceof TypeInsnNode type && type.getOpcode() == Opcodes.NEW
                    && type.desc.equals(call.owner)) {
                if (type.getNext().getOpcode() != Opcodes.DUP) {
                    return false;
                }
                found = true;
            }
        }
        return found;
    }

    private void checkConstant(Object constant) throws IOException {
        switch (constant) {
            case Type type -> {
                checkType(type);
                checkLiteral(type);
            }
            case Handle handle -> checkMember(handle.getOwner(), handle.getName(), handle.getDesc());
            case ConstantDynamic dynamic -> {
                if (availability.target().release() < DYNAMIC_CONSTANTS_SINCE) {
                    report("a dynamic constant needs Java " + DYNAMIC_CONSTANTS_SINCE);
                }
                checkDescriptor(dynamic.getDescriptor());
                checkConstant(dynamic.getBootstrapMethod());
                for (int i = 0; i < dynamic.getBootstrapMethodArgumentCount(); i++) {
                    checkConstant(dynamic.getBootstrapMethodArgument(i));
                }
            }
            default -> {
            }
        }
    }

    /** A class literal of such a type would mean another class after the conversion. */
    private void checkLiteral(Type type) throws IOException {
        Type element = type.getSort() == Type.ARRAY ? type.getElementType() : type;
        if (element.getSort() == Type.OBJECT && availability.erasedType(element.getInternalName()) != null) {
            report(type.getClassName() + ".class cannot be converted");
        }
    }

    /** Checks a member and returns how to replace it, or {@code null} if that is not needed or possible. */
    private Availability.Call checkMember(String owner, String name, String descriptor) throws IOException {
        checkClass(owner);
        Availability.Answer answer = availability.findMember(owner, name, descriptor);
        if (answer.missing() != null) {
            report(answer.missing());
            return null;
        }
        checkDescriptor(descriptor);
        String foreign = replacements == null ? null : availability.findForeignReplacement(owner, name, descriptor);
        if (foreign != null) {
            report(Availability.memberName(owner, name, descriptor) + " uses " + foreign
                    + ", which each converted jar replaces by an own class");
        }
        needsReplacement |= answer.call() != null;
        return answer.call();
    }

    private void checkClasses(List<String> names) throws IOException {
        if (names != null) {
            for (String name : names) {
                checkClass(name);
            }
        }
    }

    /** Checks a class given by its internal name, or an array type given by its descriptor. */
    private void checkClass(String name) throws IOException {
        checkType(Type.getObjectType(name));
    }

    private void checkDescriptor(String descriptor) throws IOException {
        checkType(Type.getType(descriptor));
    }

    private void checkType(Type type) throws IOException {
        switch (type.getSort()) {
            case Type.ARRAY -> checkType(type.getElementType());
            case Type.METHOD -> {
                for (Type argument : type.getArgumentTypes()) {
                    checkType(argument);
                }
                checkType(type.getReturnType());
            }
            case Type.OBJECT -> {
                String name = type.getInternalName();
                report(availability.checkClass(name));
                String replacement = availability.replacedType(name);
                if (replacement != null) {
                    neededTypes.add(replacement);
                }
                needsReplacement |= replacement != null || availability.erasedType(name) != null;
            }
            default -> {
            }
        }
    }

    private void checkSignature(String signature) throws IOException {
        if (signature == null) {
            return;
        }
        List<String> names = new ArrayList<>();
        new SignatureReader(signature).accept(new ClassNames(names));
        checkClasses(names);
    }

    private void checkParameterAnnotations(List<AnnotationNode>[] parameters) throws IOException {
        if (parameters != null) {
            for (List<AnnotationNode> parameter : parameters) {
                checkAnnotations(parameter);
            }
        }
    }

    private void checkAnnotations(List<? extends AnnotationNode> visible,
                                  List<? extends AnnotationNode> invisible) throws IOException {
        checkAnnotations(visible);
        checkAnnotations(invisible);
    }

    private void checkAnnotations(List<? extends AnnotationNode> annotations) throws IOException {
        if (annotations != null) {
            for (AnnotationNode annotation : annotations) {
                checkAnnotation(annotation);
            }
        }
    }

    private void checkAnnotation(AnnotationNode annotation) throws IOException {
        Availability.Missing missing = availability.checkClass(Type.getType(annotation.desc).getInternalName());
        if (missing != null) {
            // The virtual machine ignores an annotation without a class. Many libraries rely on that.
            if (!missing.unknown()) {
                report(missing);
            }
            return;
        }
        checkAnnotationValue(annotation.values);
    }

    private void checkAnnotationValue(Object value) throws IOException {
        switch (value) {
            case null -> {
            }
            case Type type -> {
                checkType(type);
                checkLiteral(type);
            }
            case AnnotationNode annotation -> checkAnnotation(annotation);
            case List<?> values -> {
                for (Object element : values) {
                    checkAnnotationValue(element);
                }
            }
            case String[] constant -> {
                Type type = Type.getType(constant[0]);
                checkMember(type.getInternalName(), constant[1], constant[0]);
            }
            default -> {
            }
        }
    }

    private void report(Availability.Missing missing) {
        if (missing != null && (!missing.unknown() || reportedUnknown.add(missing.message()))) {
            report(missing.message());
        }
    }

    private void report(String message) {
        String className = Type.getObjectType(node.name).getClassName();
        problems.add(new Problem(className, member, node.sourceFile, line, message));
    }

    private static int firstLine(AbstractInsnNode start) {
        for (AbstractInsnNode next = start; next != null; next = next.getNext()) {
            if (next instanceof LineNumberNode number) {
                return number.line;
            }
        }
        return 0;
    }

    /** Collects the internal names of all classes in a generic signature. */
    private static final class ClassNames extends SignatureVisitor {

        private final List<String> names;
        private String current;

        ClassNames(List<String> names) {
            super(Opcodes.ASM9);
            this.names = names;
        }

        @Override
        public void visitClassType(String name) {
            current = name;
            names.add(current);
        }

        @Override
        public void visitInnerClassType(String name) {
            current += '$' + name;
            names.add(current);
        }

        @Override
        public SignatureVisitor visitTypeArgument(char wildcard) {
            return new ClassNames(names); // keeps the name of the outer class in this visitor
        }
    }
}
