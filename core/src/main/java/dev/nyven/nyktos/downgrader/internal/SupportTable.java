package dev.nyven.nyktos.downgrader.internal;

import dev.nyven.nyktos.downgrader.JavaTarget;
import dev.nyven.nyktos.downgrader.SupportEntry;
import dev.nyven.nyktos.downgrader.SupportEntry.State;

import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Lists everything in {@code java.base} that is newer than a target. */
public final class SupportTable {

    private static final String COMPILER_SUPPORT = "java/lang/runtime/";

    private final Availability availability;
    private final Replacements replacements;
    private final List<SupportEntry> entries = new ArrayList<>();

    private SupportTable(JdkApi jdk, JavaTarget target, ClassPath classPath) throws IOException {
        replacements = new Replacements("replacements", Map.of());
        availability = new Availability(jdk, target.release(), Conversion.NEWEST_RELEASE, Map.of(), classPath,
                replacements, true);
    }

    /**
     * Creates the table.
     *
     * @param target the Java version to compare with
     * @return the entries, sorted by class
     * @throws IOException if the JDK cannot be read
     */
    public static List<SupportEntry> create(JavaTarget target) throws IOException {
        try (JdkApi jdk = new JdkApi(); ClassPath noLibraries = new ClassPath(List.of(), target.release())) {
            SupportTable table = new SupportTable(jdk, target, noLibraries);
            for (String name : jdk.newestClasses("java.base", "java/")) {
                table.addClass(name);
            }
            return table.entries;
        }
    }

    private void addClass(String name) throws IOException {
        ClassInfo info = availability.newest().find(name);
        if (info == null || !isReachable(info)) {
            return;
        }
        if (name.startsWith(COMPILER_SUPPORT)) {
            entries.add(new SupportEntry(Availability.className(name), availability.since(name), State.SUPPORTED,
                    "the calls written by the compiler become plain code"));
            return;
        }
        if (availability.target().find(name) == null) {
            addType(name);
            if (availability.checkClass(name) != null) {
                return; // refused as a whole
            }
        }
        for (String key : new TreeSet<>(info.members().keySet())) {
            int space = key.indexOf(' ');
            addMember(name, key.substring(0, space), key.substring(space + 1));
        }
    }

    /** A public class inside a class that is not public cannot be used. */
    private boolean isReachable(ClassInfo info) throws IOException {
        if ((info.access() & Opcodes.ACC_PUBLIC) == 0) {
            return false;
        }
        int nested = info.name().lastIndexOf('$');
        if (nested < 0) {
            return true;
        }
        ClassInfo outer = availability.newest().find(info.name().substring(0, nested));
        return outer != null && isReachable(outer);
    }

    private void addType(String name) throws IOException {
        Availability.Missing missing = availability.checkClass(name);
        String note = "";
        if (missing != null) {
            note = missing.reason();
        } else if (availability.erasedType(name) != null) {
            note = "becomes " + Availability.className(availability.erasedType(name).substitute());
        } else {
            String difference = replacements.typeDifference(name);
            note = difference == null ? "" : difference;
        }
        entries.add(new SupportEntry(Availability.className(name), availability.since(name),
                missing == null ? State.SUPPORTED : State.REFUSED, note));
    }

    private void addMember(String owner, String name, String descriptor) throws IOException {
        if (name.equals("<clinit>")) {
            return;
        }
        Availability.Answer answer = availability.findMember(owner, name, descriptor);
        String fullName = Availability.memberName(owner, name, descriptor);
        if (answer.missing() != null) {
            entries.add(new SupportEntry(fullName, answer.missing().since(), State.REFUSED,
                    answer.missing().reason()));
        } else if (answer.call() != null && answer.call().method() != null) {
            Replacements.Method method = answer.call().method();
            entries.add(new SupportEntry(fullName, availability.since(owner, name, descriptor),
                    method.virtualThreads() ? State.OPT_IN : State.SUPPORTED,
                    method.difference() == null ? "" : method.difference()));
        }
    }
}
