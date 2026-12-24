package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Writes the private static methods that take the place of dynamic calls. They have the parameters and
 * the result of the call. If a method does nothing but the call, it gets their code itself.
 *
 * <p>No method stores anything in a new local variable, so all stack frames equal the first one.
 */
final class GeneratedMethods {

    private static final String BUILDER = "java/lang/StringBuilder";
    private static final char ARGUMENT = '\1';
    private static final char CONSTANT = '\2';

    private GeneratedMethods() {
    }

    /** Gives a generated method the line of the call, so that problems and stack traces show it. */
    static void setLine(MethodNode method, AbstractInsnNode call) {
        for (AbstractInsnNode previous = call; previous != null; previous = previous.getPrevious()) {
            if (previous instanceof LineNumberNode line) {
                LabelNode start = new LabelNode();
                method.instructions.insert(new LineNumberNode(line.line, start));
                method.instructions.insert(start);
                return;
            }
        }
    }

    /**
     * Replaces {@code SwitchBootstraps}: returns the index of the first label from the given one on that
     * matches, -1 for {@code null}, and the number of labels if none matches.
     */
    static MethodNode patternSwitch(String name, InvokeDynamicInsnNode call) {
        MethodNode method = start(name, call.desc);
        Label notNull = new Label();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitJumpInsn(Opcodes.IFNONNULL, notNull);
        method.visitInsn(Opcodes.ICONST_M1);
        method.visitInsn(Opcodes.IRETURN);
        place(method, notNull);
        boolean isEnumSwitch = call.name.equals("enumSwitch");
        for (int i = 0; i < call.bsmArgs.length; i++) {
            Label next = new Label();
            method.visitVarInsn(Opcodes.ILOAD, 1);
            push(method, i);
            method.visitJumpInsn(Opcodes.IF_ICMPGT, next);
            testLabel(method, call.bsmArgs[i], isEnumSwitch, next);
            push(method, i);
            method.visitInsn(Opcodes.IRETURN);
            place(method, next);
        }
        push(method, call.bsmArgs.length);
        method.visitInsn(Opcodes.IRETURN);
        return method;
    }

    private static void testLabel(MethodNode method, Object label, boolean isEnumSwitch, Label next) {
        switch (label) {
            case Type type -> testType(method, type.getInternalName(), next);
            case Integer number -> testNumber(method, number, next);
            case String text when isEnumSwitch -> testEnumName(method, text, next);
            case String text -> {
                method.visitLdcInsn(text);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "equals",
                        "(Ljava/lang/Object;)Z", false);
                method.visitJumpInsn(Opcodes.IFEQ, next);
            }
            case ConstantDynamic constant -> {
                List<String> classAndName = new ArrayList<>();
                collectTexts(constant, classAndName);
                testType(method, classAndName.get(0).replace('.', '/'), next);
                testEnumName(method, classAndName.get(1), next);
            }
            default -> throw new IllegalArgumentException("Unknown label of a pattern switch: " + label);
        }
    }

    private static void testType(MethodNode method, String type, Label next) {
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitTypeInsn(Opcodes.INSTANCEOF, type);
        method.visitJumpInsn(Opcodes.IFEQ, next);
    }

    /** A number is the label for an {@code Integer} and for a {@code Character}. */
    private static void testNumber(MethodNode method, int number, Label next) {
        Label notInteger = new Label();
        Label matches = new Label();
        testType(method, "java/lang/Integer", notInteger);
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Integer");
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Integer", "intValue", "()I", false);
        push(method, number);
        method.visitJumpInsn(Opcodes.IF_ICMPEQ, matches);
        method.visitJumpInsn(Opcodes.GOTO, next);
        place(method, notInteger);
        testType(method, "java/lang/Character", next);
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Character");
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Character", "charValue", "()C", false);
        push(method, number);
        method.visitJumpInsn(Opcodes.IF_ICMPNE, next);
        place(method, matches);
    }

    private static void testEnumName(MethodNode method, String name, Label next) {
        method.visitLdcInsn(name);
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitTypeInsn(Opcodes.CHECKCAST, "java/lang/Enum");
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Enum", "name", "()Ljava/lang/String;", false);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "equals", "(Ljava/lang/Object;)Z", false);
        method.visitJumpInsn(Opcodes.IFEQ, next);
    }

    /** A qualified enum constant is described by the name of its class and its own name, in this order. */
    private static void collectTexts(ConstantDynamic constant, List<String> texts) {
        for (int i = 0; i < constant.getBootstrapMethodArgumentCount(); i++) {
            Object argument = constant.getBootstrapMethodArgument(i);
            if (argument instanceof String text) {
                texts.add(text);
            } else if (argument instanceof ConstantDynamic nested) {
                collectTexts(nested, texts);
            }
        }
    }

    /** Replaces {@code ObjectMethods}: {@code equals}, {@code hashCode} or {@code toString} of a record. */
    static MethodNode recordMethod(String name, InvokeDynamicInsnNode call) {
        MethodNode method = start(name, call.desc);
        Type record = (Type) call.bsmArgs[0];
        String[] names = ((String) call.bsmArgs[1]).isEmpty()
                ? new String[0] : ((String) call.bsmArgs[1]).split(";");
        List<Handle> fields = new ArrayList<>();
        for (int i = 2; i < call.bsmArgs.length; i++) {
            fields.add((Handle) call.bsmArgs[i]);
        }
        switch (call.name) {
            case "equals" -> writeEquals(method, record, fields);
            case "hashCode" -> writeHashCode(method, fields);
            case "toString" -> writeToString(method, record, names, fields);
            default -> throw new IllegalArgumentException("Unknown method of a record: " + call.name);
        }
        return method;
    }

    private static void writeEquals(MethodNode method, Type record, List<Handle> fields) {
        Label different = new Label();
        Label other = new Label();
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitJumpInsn(Opcodes.IF_ACMPNE, other);
        method.visitInsn(Opcodes.ICONST_1);
        method.visitInsn(Opcodes.IRETURN);
        place(method, other);
        method.visitVarInsn(Opcodes.ALOAD, 1);
        method.visitTypeInsn(Opcodes.INSTANCEOF, record.getInternalName());
        method.visitJumpInsn(Opcodes.IFEQ, different);
        for (Handle field : fields) {
            Type type = Type.getType(field.getDesc());
            loadField(method, field);
            method.visitVarInsn(Opcodes.ALOAD, 1);
            method.visitTypeInsn(Opcodes.CHECKCAST, record.getInternalName());
            method.visitFieldInsn(Opcodes.GETFIELD, field.getOwner(), field.getName(), field.getDesc());
            if (isReference(type)) {
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Objects", "equals",
                        "(Ljava/lang/Object;Ljava/lang/Object;)Z", false);
                method.visitJumpInsn(Opcodes.IFEQ, different);
            } else {
                method.visitMethodInsn(Opcodes.INVOKESTATIC, wrapper(type), "compare",
                        "(" + type + type + ")I", false);
                method.visitJumpInsn(Opcodes.IFNE, different);
            }
        }
        method.visitInsn(Opcodes.ICONST_1);
        method.visitInsn(Opcodes.IRETURN);
        place(method, different);
        method.visitInsn(Opcodes.ICONST_0);
        method.visitInsn(Opcodes.IRETURN);
    }

    private static void writeHashCode(MethodNode method, List<Handle> fields) {
        method.visitInsn(Opcodes.ICONST_0);
        for (Handle field : fields) {
            Type type = Type.getType(field.getDesc());
            push(method, 31);
            method.visitInsn(Opcodes.IMUL);
            loadField(method, field);
            if (isReference(type)) {
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Objects", "hashCode",
                        "(Ljava/lang/Object;)I", false);
            } else {
                method.visitMethodInsn(Opcodes.INVOKESTATIC, wrapper(type), "hashCode", "(" + type + ")I", false);
            }
            method.visitInsn(Opcodes.IADD);
        }
        method.visitInsn(Opcodes.IRETURN);
    }

    private static void writeToString(MethodNode method, Type record, String[] names, List<Handle> fields) {
        startBuilder(method);
        method.visitLdcInsn(record);
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Class", "getSimpleName", "()Ljava/lang/String;",
                false);
        append(method, Type.getType("Ljava/lang/String;"));
        for (int i = 0; i < names.length; i++) {
            appendText(method, (i == 0 ? "[" : ", ") + names[i] + "=");
            loadField(method, fields.get(i));
            append(method, Type.getType(fields.get(i).getDesc()));
        }
        appendText(method, names.length == 0 ? "[]" : "]");
        finishBuilder(method);
    }

    private static void loadField(MethodNode method, Handle field) {
        method.visitVarInsn(Opcodes.ALOAD, 0);
        method.visitFieldInsn(Opcodes.GETFIELD, field.getOwner(), field.getName(), field.getDesc());
    }

    /** Replaces {@code StringConcatFactory}. */
    static MethodNode concatenation(String name, InvokeDynamicInsnNode call) {
        MethodNode method = start(name, call.desc);
        Type[] arguments = Type.getArgumentTypes(call.desc);
        String recipe = call.name.equals("makeConcat") || call.bsmArgs.length == 0
                ? String.valueOf(ARGUMENT).repeat(arguments.length) : (String) call.bsmArgs[0];
        startBuilder(method);
        StringBuilder text = new StringBuilder();
        int argument = 0;
        int local = 0;
        int constant = 1;
        for (char c : recipe.toCharArray()) {
            if (c != ARGUMENT && c != CONSTANT) {
                text.append(c);
                continue;
            }
            appendText(method, text.toString());
            text.setLength(0);
            if (c == CONSTANT) {
                Object value = call.bsmArgs[constant++];
                method.visitLdcInsn(value);
                append(method, Type.getType("Ljava/lang/Object;"));
            } else {
                Type type = arguments[argument++];
                method.visitVarInsn(type.getOpcode(Opcodes.ILOAD), local);
                append(method, type);
                local += type.getSize();
            }
        }
        appendText(method, text.toString());
        finishBuilder(method);
        return method;
    }

    private static MethodNode start(String name, String descriptor) {
        return new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, name, descriptor,
                null, null);
    }

    private static void startBuilder(MethodNode method) {
        method.visitTypeInsn(Opcodes.NEW, BUILDER);
        method.visitInsn(Opcodes.DUP);
        method.visitMethodInsn(Opcodes.INVOKESPECIAL, BUILDER, "<init>", "()V", false);
    }

    private static void finishBuilder(MethodNode method) {
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BUILDER, "toString", "()Ljava/lang/String;", false);
        method.visitInsn(Opcodes.ARETURN);
    }

    private static void appendText(MethodNode method, String text) {
        if (!text.isEmpty()) {
            method.visitLdcInsn(text);
            append(method, Type.getType("Ljava/lang/String;"));
        }
    }

    private static void append(MethodNode method, Type type) {
        String parameter = switch (type.getSort()) {
            case Type.BYTE, Type.SHORT -> "I";
            // A char[] must be printed as an object, append(char[]) would print the characters.
            case Type.ARRAY, Type.OBJECT -> type.getInternalName().equals("java/lang/String")
                    ? "Ljava/lang/String;" : "Ljava/lang/Object;";
            default -> type.getDescriptor();
        };
        method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BUILDER, "append", "(" + parameter + ")L" + BUILDER + ";",
                false);
    }

    private static void place(MethodNode method, Label label) {
        method.visitLabel(label);
        method.visitFrame(Opcodes.F_SAME, 0, null, 0, null);
    }

    static void push(MethodNode method, int number) {
        if (number >= -1 && number <= 5) {
            method.visitInsn(Opcodes.ICONST_0 + number);
        } else {
            method.visitLdcInsn(number);
        }
    }

    static boolean isReference(Type type) {
        return type.getSort() == Type.OBJECT || type.getSort() == Type.ARRAY;
    }

    static String wrapper(Type primitive) {
        return switch (primitive.getSort()) {
            case Type.BOOLEAN -> "java/lang/Boolean";
            case Type.CHAR -> "java/lang/Character";
            case Type.BYTE -> "java/lang/Byte";
            case Type.SHORT -> "java/lang/Short";
            case Type.INT -> "java/lang/Integer";
            case Type.LONG -> "java/lang/Long";
            case Type.FLOAT -> "java/lang/Float";
            case Type.DOUBLE -> "java/lang/Double";
            default -> throw new IllegalArgumentException(primitive.toString());
        };
    }
}
