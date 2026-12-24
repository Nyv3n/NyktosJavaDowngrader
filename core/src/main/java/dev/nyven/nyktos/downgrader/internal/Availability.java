package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Answers whether something the input uses exists on the target, and what replaces it if not. */
final class Availability {

    /**
     * Something that is missing on the target and has no replacement.
     *
     * @param message  what is missing
     * @param since    the Java version that has it, or 0
     * @param reason   why there is no replacement, or an empty string
     * @param unknown  whether no Java version has it. It is then enough to report it once.
     */
    record Missing(String message, int since, String reason, boolean unknown) {

        static Missing unknown(String message) {
            return new Missing(message, 0, "", true);
        }
    }

    /**
     * How a member must be called instead.
     *
     * @param method     the replacement, or {@code null} if the member itself only has another return type
     * @param descriptor the descriptor to call
     * @param castTo     the type the result must be cast to, or {@code null}
     * @param dispatch   whether a class outside the JDK can have its own method, which must win then
     */
    record Call(Replacements.Method method, String descriptor, Type castTo, boolean dispatch) {
    }

    /** The answer for a member. Both parts are {@code null} if it exists on the target. */
    record Answer(Missing missing, Call call) {
        static final Answer AVAILABLE = new Answer(null, null);
    }

    /** The language feature behind a class that the compiler uses on its own. */
    private static final Map<String, String> LANGUAGE_FEATURES = Map.of(
            "java/lang/Record", "a record",
            "java/lang/runtime/ObjectMethods", "a record",
            "java/lang/runtime/SwitchBootstraps", "a pattern switch",
            "java/lang/MatchException", "a record pattern or a switch without default");

    private final JdkApi jdk;
    private final ClassWorld target;
    private final List<ClassWorld> newer = new ArrayList<>();
    private final Replacements replacements;
    private final RefusalReasons reasons;
    private final boolean virtualThreads;

    /**
     * Creates the answers for one run.
     *
     * @param replacements   the replacements, or {@code null} to check a result that must not need any
     * @param virtualThreads whether ordinary threads may replace virtual threads
     */
    Availability(JdkApi jdk, int release, int newestRelease, Map<String, ClassInfo> input, ClassSource classPath,
                 Replacements replacements, boolean virtualThreads) throws IOException {
        this.jdk = jdk;
        this.replacements = replacements;
        this.virtualThreads = virtualThreads;
        reasons = new RefusalReasons();
        target = new ClassWorld(jdk, release, input, classPath);
        for (int next = release + 1; next <= newestRelease; next++) {
            newer.add(new ClassWorld(jdk, next, input, classPath));
        }
    }

    ClassWorld target() {
        return target;
    }

    ClassWorld newest() {
        return newer.get(newer.size() - 1);
    }

    /** Returns the type that stands for a missing one because of its later subtypes, or {@code null}. */
    Replacements.ErasedType erasedType(String name) throws IOException {
        Replacements.ErasedType type = replacements == null ? null : replacements.erasedType(name);
        return type == null || target.find(name) != null ? null : type;
    }

    /** Returns the replacement class of a missing class, or {@code null}. */
    String replacedType(String name) throws IOException {
        String type = replacements == null ? null : replacements.type(name);
        return type == null || target.find(name) != null ? null : type;
    }

    /** Changes the names of missing types to those of their replacements. */
    Remapper typeNames() {
        return new Remapper(Opcodes.ASM9) {
            @Override
            public String map(String name) {
                try {
                    Replacements.ErasedType erased = erasedType(name);
                    if (erased != null) {
                        return erased.substitute();
                    }
                    String replaced = replacedType(name);
                    return replaced != null ? replaced : name;
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        };
    }

    /** Checks a class, given by its internal name. Returns {@code null} if it exists or is replaced. */
    Missing checkClass(String name) throws IOException {
        if (target.find(name) != null || erasedType(name) != null || replacedType(name) != null) {
            return null;
        }
        for (ClassWorld world : newer) {
            if (world.find(name) != null) {
                String feature = LANGUAGE_FEATURES.get(name);
                String text = feature == null ? className(name) : feature + " (" + className(name) + ")";
                return needs(text, world.release(), feature == null ? reasons.find(name) : null);
            }
        }
        return Missing.unknown("class " + className(name) + " cannot be found, its jar must be on the class path");
    }

    /** Returns the first newer Java version with this class. */
    int since(String className) throws IOException {
        for (ClassWorld world : newer) {
            if (world.find(className) != null) {
                return world.release();
            }
        }
        throw new IllegalArgumentException(className);
    }

    /** Returns the first newer Java version with this member. */
    int since(String owner, String name, String descriptor) throws IOException {
        for (ClassWorld world : newer) {
            if (world.findMember(owner, name, descriptor) != null) {
                return world.release();
            }
        }
        throw new IllegalArgumentException(memberName(owner, name, descriptor));
    }

    /** Finds out how to use a field or method on the target. */
    Answer findMember(String owner, String name, String descriptor) throws IOException {
        String ownerClass = owner.startsWith("[") ? "java/lang/Object" : owner;
        Missing missingOwner = checkClass(ownerClass);
        if (missingOwner != null) {
            return new Answer(missingOwner, null);
        }
        String replacedOwner = replacedType(ownerClass);
        if (replacedOwner != null) {
            return findReplacedMember(ownerClass, replacedOwner, name, descriptor);
        }
        if (target.findMember(ownerClass, name, descriptor) != null) {
            return Answer.AVAILABLE;
        }
        // The class path can have the converted form of a library.
        ClassWorld.Member converted = target.findMember(ownerClass, name, mapDescriptor(descriptor));
        if (converted != null && target.isLibraryClass(converted.owner().name())) {
            return Answer.AVAILABLE;
        }
        for (ClassWorld world : newer) {
            ClassWorld.Member member = world.findMember(ownerClass, name, descriptor);
            if (member != null) {
                return findReplacement(ownerClass, member, world.release(), name, descriptor);
            }
        }
        Missing missingParent = findMissingSupertype(ownerClass);
        return new Answer(missingParent != null ? missingParent : Missing.unknown(
                memberName(owner, name, descriptor) + " does not exist, neither on the class path nor in Java"), null);
    }

    private Answer findReplacedMember(String owner, String replacement, String name, String descriptor)
            throws IOException {
        String mapped = mapDescriptor(descriptor);
        if (hasMember(replacement, name, mapped)) {
            return Answer.AVAILABLE;
        }
        for (ClassWorld world : newer) {
            if (world.findMember(owner, name, descriptor) != null) {
                return new Answer(needs(memberName(owner, name, descriptor), world.release(),
                        reasons.find(owner + '.' + name)), null);
            }
        }
        return new Answer(Missing.unknown(memberName(owner, name, descriptor) + " does not exist"), null);
    }

    /** Looks into a replacement class and its supertypes, which can be replacements or from the JDK. */
    private boolean hasMember(String className, String name, String descriptor) throws IOException {
        ClassNode node = replacements.classNode(className);
        if (node == null) {
            return target.findMember(className, name, descriptor) != null;
        }
        Integer access = ClassInfo.of(node).members().get(ClassInfo.key(name, descriptor));
        if (access != null && (access & Opcodes.ACC_PUBLIC) != 0) {
            return true;
        }
        if (name.equals("<init>")) {
            return false;
        }
        for (String parent : node.interfaces) {
            if (hasMember(parent, name, descriptor)) {
                return true;
            }
        }
        return hasMember(node.superName, name, descriptor);
    }

    private Answer findReplacement(String owner, ClassWorld.Member member, int since, String name,
                                   String descriptor) throws IOException {
        String declaringClass = member.owner().name();
        String fullName = memberName(declaringClass, name, descriptor);
        if (replacements == null) {
            return new Answer(needs(fullName, since, null), null);
        }
        // A type like SequencedMap has the methods of its substitute, here Map.
        Replacements.ErasedType erased = erasedType(owner);
        String mapped = mapDescriptor(descriptor);
        if (erased != null && target.findMember(erased.substitute(), name, mapped) != null) {
            return Answer.AVAILABLE;
        }
        for (ClassInfo parent : newest().withSupertypes(owner)) {
            if (parent.members().containsKey(ClassInfo.key(name, descriptor))) {
                String reason = reasons.findExact(parent.name(), name);
                if (reason != null) {
                    return new Answer(needs(fullName, since, reason), null);
                }
            }
        }
        Call call = findCall(declaringClass, member, name, mapped);
        if (call == null) {
            // The replacement has Object in place of a RandomGenerator, also if the target knows that type.
            call = findCall(declaringClass, member, name, replacements.erase(descriptor));
        }
        if (call == null) {
            call = findOtherReturnType(owner, name, mapped);
        }
        if (call == null) {
            return new Answer(needs(fullName, since, reasons.find(declaringClass + '.' + name)), null);
        }
        if (call.method() != null && call.method().virtualThreads() && !virtualThreads) {
            return new Answer(needs(fullName, since, "virtual threads are refused by default, an option replaces"
                    + " them by ordinary threads"), null);
        }
        return new Answer(null, call);
    }

    private Call findCall(String declaringClass, ClassWorld.Member member, String name, String descriptor)
            throws IOException {
        boolean isField = !descriptor.startsWith("(");
        boolean isStatic = member.isStatic() || name.equals("<init>");
        String parameters = isField ? "" : Replacements.parameters(descriptor);
        for (ClassInfo parent : newest().withSupertypes(declaringClass)) {
            Replacements.Method method = replacements.method(parent.name(), name, parameters, isStatic);
            if (method != null) {
                Type expected = name.equals("<init>") ? Type.getObjectType(declaringClass)
                        : isField ? Type.getType(descriptor) : Type.getReturnType(descriptor);
                Type actual = Type.getReturnType(method.descriptor());
                boolean isFinal = ((member.access() | member.owner().access()) & Opcodes.ACC_FINAL) != 0;
                return new Call(method, method.descriptor(), expected.equals(actual) ? null : expected,
                        !isStatic && !isFinal);
            }
            if (isStatic) {
                return null; // static methods and constructors are not inherited
            }
        }
        return null;
    }

    /** Newer versions often only have a more specific return type, as {@code ByteBuffer.flip()}. */
    private Call findOtherReturnType(String owner, String name, String descriptor) throws IOException {
        if (!descriptor.startsWith("(")) {
            return null;
        }
        Type expected = Type.getReturnType(descriptor);
        String start = ClassInfo.key(name, descriptor.substring(0, descriptor.indexOf(')') + 1));
        for (ClassInfo parent : target.withSupertypes(owner)) {
            for (String key : new TreeSet<>(parent.members().keySet())) {
                if (key.startsWith(start) && key.endsWith(";") && expected.getSort() == Type.OBJECT) {
                    return new Call(null, key.substring(key.indexOf(' ') + 1), expected, false);
                }
            }
        }
        return null;
    }

    String mapDescriptor(String descriptor) {
        Remapper names = typeNames();
        return descriptor.startsWith("(") ? names.mapMethodDesc(descriptor) : names.mapDesc(descriptor);
    }

    /** Returns how a library class looks after its own conversion. The input is compiled against either form. */
    ClassInfo converted(ClassInfo library) throws IOException {
        if (library == null) {
            return null;
        }
        Map<String, Integer> members = new HashMap<>();
        for (Map.Entry<String, Integer> member : library.members().entrySet()) {
            String[] nameAndDescriptor = member.getKey().split(" ");
            members.put(ClassInfo.key(nameAndDescriptor[0], mapDescriptor(nameAndDescriptor[1])), member.getValue());
        }
        Remapper names = typeNames();
        return new ClassInfo(library.name(), library.access(),
                library.superName() == null ? null : names.map(library.superName()),
                library.interfaces(), members, library.preview());
    }

    /**
     * Returns a type in the signature of a library member that the library replaces by an own class, or
     * {@code null}.
     */
    String findForeignReplacement(String owner, String name, String descriptor) throws IOException {
        ClassWorld.Member member = target.findMember(owner, name, descriptor);
        if (member == null || !target.isLibraryClass(member.owner().name())) {
            return null;
        }
        for (Type type : signatureTypes(descriptor)) {
            String replaced = replacedType(type.getInternalName());
            if (replaced != null && !replacements.isShared(replaced)) {
                return type.getClassName();
            }
        }
        return null;
    }

    /** Returns the classes in the descriptor of a field or method. */
    static List<Type> signatureTypes(String descriptor) {
        List<Type> types = new ArrayList<>();
        if (descriptor.startsWith("(")) {
            types.addAll(List.of(Type.getArgumentTypes(descriptor)));
            types.add(Type.getReturnType(descriptor));
        } else {
            types.add(Type.getType(descriptor));
        }
        types.replaceAll(type -> type.getSort() == Type.ARRAY ? type.getElementType() : type);
        types.removeIf(type -> type.getSort() != Type.OBJECT);
        return types;
    }

    /** Checks a module. Modules that no Java version has are ignored: they come from other jars. */
    Missing checkModule(String name) {
        if (jdk.hasModule(target.release(), name)) {
            return null;
        }
        for (ClassWorld world : newer) {
            if (jdk.hasModule(world.release(), name)) {
                return needs("module " + name, world.release(), null);
            }
        }
        return null;
    }

    /**
     * Finds methods that a class does not implement because newer Java versions have a default for
     * them, while they are abstract on the target.
     */
    List<Missing> findUnimplemented(String className) throws IOException {
        TreeSet<String> messages = new TreeSet<>();
        for (ClassInfo parent : target.withSupertypes(className)) {
            if (!target.isJdkClass(parent.name())) {
                continue;
            }
            for (String key : parent.members().keySet()) {
                int space = key.indexOf(' ');
                String name = key.substring(0, space);
                String descriptor = key.substring(space + 1);
                ClassWorld.Member member = target.findMember(className, name, descriptor);
                if (member == null || !member.isAbstract()) {
                    continue;
                }
                for (ClassWorld world : newer) {
                    ClassWorld.Member later = world.findMember(className, name, descriptor);
                    if (later != null && !later.isAbstract()) {
                        messages.add(memberName(parent.name(), name, descriptor)
                                + " must be implemented, it has no default before Java " + world.release());
                        break;
                    }
                }
            }
        }
        return messages.stream().map(message -> new Missing(message, 0, "", false)).toList();
    }

    private Missing findMissingSupertype(String name) throws IOException {
        for (ClassInfo info : target.withSupertypes(name)) {
            if (target.isJdkClass(info.name())) {
                continue; // the signature data leaves out supertypes that are not public
            }
            List<String> parents = new ArrayList<>(info.interfaces());
            if (info.superName() != null) {
                parents.add(info.superName());
            }
            for (String parent : parents) {
                Missing missing = checkClass(parent);
                if (missing != null) {
                    return missing;
                }
            }
        }
        return null;
    }

    private static Missing needs(String what, int release, String reason) {
        return new Missing(what + " needs Java " + release + (reason == null ? "" : ": " + reason), release,
                reason == null ? "" : reason, false);
    }

    static String memberName(String owner, String name, String descriptor) {
        String fullName = name.equals("<init>")
                ? "new " + className(owner)
                : className(owner) + '.' + name;
        if (!descriptor.startsWith("(")) {
            return fullName;
        }
        return Arrays.stream(Type.getArgumentTypes(descriptor))
                .map(type -> type.getClassName().substring(type.getClassName().lastIndexOf('.') + 1))
                .collect(Collectors.joining(", ", fullName + '(', ")"));
    }

    static String className(String internalName) {
        return Type.getObjectType(internalName).getClassName();
    }
}
