package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.Type;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Answers whether something the input uses exists on the target, and if not, since when it does. */
final class Availability {

    /**
     * Something that is missing on the target.
     *
     * @param message  what is missing
     * @param unknown  whether no Java version has it. It is then enough to report it once.
     */
    record Missing(String message, boolean unknown) {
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

    Availability(JdkApi jdk, int release, int newestRelease, Map<String, ClassInfo> input, ClassPath classPath) {
        this.jdk = jdk;
        target = new ClassWorld(jdk, release, input, classPath);
        for (int next = release + 1; next <= newestRelease; next++) {
            newer.add(new ClassWorld(jdk, next, input, classPath));
        }
    }

    /** Checks a class, given by its internal name. Returns {@code null} if it exists. */
    Missing checkClass(String name) throws IOException {
        if (target.find(name) != null) {
            return null;
        }
        for (ClassWorld world : newer) {
            if (world.find(name) != null) {
                String feature = LANGUAGE_FEATURES.get(name);
                String text = feature == null ? className(name) : feature + " (" + className(name) + ")";
                return needs(text, world.release());
            }
        }
        return new Missing("class " + className(name) + " cannot be found, its jar must be on the class path", true);
    }

    /** Checks a field or method. Returns {@code null} if it exists. */
    Missing checkMember(String owner, String name, String descriptor) throws IOException {
        String ownerClass = owner.startsWith("[") ? "java/lang/Object" : owner;
        Missing missingOwner = checkClass(ownerClass);
        if (missingOwner != null) {
            return missingOwner;
        }
        if (target.findMember(ownerClass, name, descriptor) != null) {
            return null;
        }
        for (ClassWorld world : newer) {
            ClassWorld.Member member = world.findMember(ownerClass, name, descriptor);
            if (member != null) {
                return needs(memberName(member.owner().name(), name, descriptor), world.release());
            }
        }
        Missing missingParent = findMissingSupertype(ownerClass);
        return missingParent != null ? missingParent : new Missing(memberName(owner, name, descriptor)
                + " does not exist, neither on the class path nor in Java", true);
    }

    /** Checks a module. Modules that no Java version has are ignored: they come from other jars. */
    Missing checkModule(String name) {
        if (jdk.hasModule(target.release(), name)) {
            return null;
        }
        for (ClassWorld world : newer) {
            if (jdk.hasModule(world.release(), name)) {
                return needs("module " + name, world.release());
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
        return messages.stream().map(message -> new Missing(message, false)).toList();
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

    private static Missing needs(String what, int release) {
        return new Missing(what + " needs Java " + release, false);
    }

    private static String memberName(String owner, String name, String descriptor) {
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

    private static String className(String internalName) {
        return Type.getObjectType(internalName).getClassName();
    }
}
