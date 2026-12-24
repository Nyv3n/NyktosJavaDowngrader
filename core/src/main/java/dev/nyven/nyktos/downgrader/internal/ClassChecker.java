package dev.nyven.nyktos.downgrader.internal;

import dev.nyven.nyktos.downgrader.JavaTarget;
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
import java.util.Set;

/**
 * Finds everything in the input that is missing on the target.
 *
 * <p>Debug data (the types of local variables) and the list of nested classes are not checked: they
 * have no effect on how a class runs.
 */
final class ClassChecker {

    private static final String RECORD = "java/lang/Record";
    private static final String OBJECT_METHODS = "java/lang/runtime/ObjectMethods";
    private static final int RECORDS_SINCE = 16;
    private static final int SEALED_TYPES_SINCE = 17;

    private final JavaTarget target;
    private final Availability availability;
    private final Set<Problem> problems = new LinkedHashSet<>();
    private final Set<String> reportedUnknown = new HashSet<>();

    // The place that is being checked.
    private ClassNode node;
    private String member;
    private int line;
    private boolean unsupportedRecord;

    ClassChecker(JavaTarget target, Availability availability) {
        this.target = target;
        this.availability = availability;
    }

    /** Returns the problems of all classes checked so far. */
    List<Problem> problems() {
        return List.copyOf(problems);
    }

    void check(ClassNode node) throws IOException {
        this.node = node;
        member = null;
        line = 0;
        unsupportedRecord = RECORD.equals(node.superName) && target.release() < RECORDS_SINCE;
        checkHeader();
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
    }

    private void checkHeader() throws IOException {
        if (unsupportedRecord) {
            report("a record needs Java " + RECORDS_SINCE);
        }
        if (node.permittedSubclasses != null && target.release() < SEALED_TYPES_SINCE) {
            report("a sealed type needs Java " + SEALED_TYPES_SINCE);
        }
        if (node.superName != null) {
            checkClass(node.superName);
        }
        checkClasses(node.interfaces);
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
        for (AbstractInsnNode instruction : method.instructions) {
            checkInstruction(instruction);
        }
        for (TryCatchBlockNode block : method.tryCatchBlocks) {
            line = firstLine(block.handler);
            if (block.type != null) {
                checkClass(block.type);
            }
            checkAnnotations(block.visibleTypeAnnotations, block.invisibleTypeAnnotations);
        }
    }

    private void checkInstruction(AbstractInsnNode instruction) throws IOException {
        checkAnnotations(instruction.visibleTypeAnnotations, instruction.invisibleTypeAnnotations);
        switch (instruction) {
            case LineNumberNode number -> line = number.line;
            case TypeInsnNode type -> checkClass(type.desc);
            case MultiANewArrayInsnNode array -> checkDescriptor(array.desc);
            case FieldInsnNode field -> checkMember(field.owner, field.name, field.desc);
            case MethodInsnNode method -> checkMember(method.owner, method.name, method.desc);
            case LdcInsnNode constant -> checkConstant(constant.cst);
            case InvokeDynamicInsnNode dynamic -> {
                checkDescriptor(dynamic.desc);
                checkConstant(dynamic.bsm);
                checkConstants(dynamic.bsmArgs);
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

    private void checkConstants(Object[] constants) throws IOException {
        for (Object constant : constants) {
            checkConstant(constant);
        }
    }

    private void checkConstant(Object constant) throws IOException {
        switch (constant) {
            case Type type -> checkType(type);
            case Handle handle -> checkMember(handle.getOwner(), handle.getName(), handle.getDesc());
            case ConstantDynamic dynamic -> {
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

    private void checkMember(String owner, String name, String descriptor) throws IOException {
        if (isReportedAsRecord(owner)) {
            return;
        }
        checkClass(owner);
        Availability.Missing missing = availability.checkMember(owner, name, descriptor);
        if (missing != null) {
            report(missing);
        } else {
            checkDescriptor(descriptor);
        }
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
                if (!isReportedAsRecord(type.getInternalName())) {
                    report(availability.checkClass(type.getInternalName()));
                }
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
            case Type type -> checkType(type);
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

    /** A record uses these classes in several methods. One problem for the whole record is enough. */
    private boolean isReportedAsRecord(String className) {
        return unsupportedRecord && (className.equals(RECORD) || className.equals(OBJECT_METHODS));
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
