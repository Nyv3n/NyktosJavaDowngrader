package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** All classes that exist when the input runs on one JDK release: the JDK, the input, the class path. */
final class ClassWorld {

    /** A field or method, with the class that declares it. */
    record Member(ClassInfo owner, int access) {

        boolean isAbstract() {
            return (access & Opcodes.ACC_ABSTRACT) != 0;
        }

        boolean isStatic() {
            return (access & Opcodes.ACC_STATIC) != 0;
        }
    }

    private final JdkApi jdk;
    private final int release;
    private final Map<String, ClassInfo> input;
    private final ClassSource classPath;
    private final Map<String, ClassInfo> found = new HashMap<>();
    private final Set<String> jdkClasses = new HashSet<>();

    ClassWorld(JdkApi jdk, int release, Map<String, ClassInfo> input, ClassSource classPath) {
        this.jdk = jdk;
        this.release = release;
        this.input = input;
        this.classPath = classPath;
    }

    int release() {
        return release;
    }

    /** Returns the class, or {@code null} if it does not exist. The JDK comes first, as at run time. */
    ClassInfo find(String name) throws IOException {
        if (found.containsKey(name)) {
            return found.get(name);
        }
        ClassInfo info = jdk.find(release, name);
        if (info != null) {
            jdkClasses.add(name);
        } else if (!name.startsWith("java/")) { // no other jar can add classes to java.*
            info = input.get(name);
            if (info == null) {
                info = classPath.find(name);
            }
        }
        found.put(name, info);
        return info;
    }

    boolean isJdkClass(String name) throws IOException {
        find(name);
        return jdkClasses.contains(name);
    }

    /** Returns whether the class comes from the class path. */
    boolean isLibraryClass(String name) throws IOException {
        return find(name) != null && !jdkClasses.contains(name) && !input.containsKey(name);
    }

    /** Finds a field or method the way the virtual machine does. Returns {@code null} if there is none. */
    Member findMember(String owner, String name, String descriptor) throws IOException {
        if (name.equals("<init>")) {
            ClassInfo info = find(owner);
            return info == null ? null : member(info, name, descriptor);
        }
        for (ClassInfo info = find(owner); info != null; info = superclass(info)) {
            Member member = member(info, name, descriptor);
            if (member != null) {
                return member;
            }
        }
        Member best = null;
        for (ClassInfo info : withSupertypes(owner)) {
            Member member = member(info, name, descriptor);
            if (member != null && (best == null || isMoreSpecific(member, best))) {
                best = member;
            }
        }
        return best;
    }

    /** A redeclaration in a subinterface wins. Between unrelated interfaces, a default method wins. */
    private boolean isMoreSpecific(Member member, Member other) throws IOException {
        if (withSupertypes(member.owner().name()).contains(other.owner())) {
            return true;
        }
        return other.isAbstract() && !member.isAbstract()
                && !withSupertypes(other.owner().name()).contains(member.owner());
    }

    /** Returns the class and all its supertypes that exist, superclasses before interfaces. */
    Collection<ClassInfo> withSupertypes(String name) throws IOException {
        Map<String, ClassInfo> result = new LinkedHashMap<>();
        for (ClassInfo info = find(name); info != null; info = superclass(info)) {
            if (result.put(info.name(), info) != null) {
                break; // a class that extends itself through others, only in broken input
            }
        }
        Deque<ClassInfo> open = new ArrayDeque<>(result.values());
        while (!open.isEmpty()) {
            for (String parent : open.remove().interfaces()) {
                ClassInfo info = find(parent);
                if (info != null && result.putIfAbsent(parent, info) == null) {
                    open.add(info);
                }
            }
        }
        return result.values();
    }

    private ClassInfo superclass(ClassInfo info) throws IOException {
        return info.superName() == null ? null : find(info.superName());
    }

    private static Member member(ClassInfo info, String name, String descriptor) {
        Integer access = info.members().get(ClassInfo.key(name, descriptor));
        if (access == null && hasFreeDescriptors(info.name())) {
            String declared = ClassInfo.key(name, "([Ljava/lang/Object;)");
            for (Map.Entry<String, Integer> member : info.members().entrySet()) {
                if (member.getKey().startsWith(declared)) {
                    access = member.getValue();
                }
            }
        }
        return access == null ? null : new Member(info, access);
    }

    /** Methods such as {@code MethodHandle.invoke} are called with the descriptor of the call site. */
    private static boolean hasFreeDescriptors(String owner) {
        return owner.equals("java/lang/invoke/MethodHandle") || owner.equals("java/lang/invoke/VarHandle");
    }
}
