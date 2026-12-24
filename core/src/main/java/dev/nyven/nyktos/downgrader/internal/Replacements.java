package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The classes of the runtime part, which replace what is missing on the target. All names are already
 * those in the converted jar.
 */
final class Replacements {

    /**
     * A type that existing JDK classes got as supertype later, so it cannot be replaced by a new class.
     *
     * @param substitute what it becomes in signatures
     * @param testMethod the method for {@code instanceof}, or {@code null} if that is not supported
     * @param castMethod the method for casts, or {@code null} if a cast to the substitute is enough
     */
    record ErasedType(String substitute, String testMethod, String castMethod) {
    }

    /**
     * The method that replaces a member.
     *
     * @param difference how it differs from the original, or {@code null}
     */
    record Method(String owner, String name, String descriptor, String difference, boolean virtualThreads) {
    }

    private static final String RUNTIME = "dev/nyven/nyktos/downgrader/runtime/";
    private static final String REPLACES = "L" + RUNTIME + "Replaces;";
    private static final String REPLACES_TYPE = "L" + RUNTIME + "ReplacesType;";
    private static final String DIFFERENCE = "L" + RUNTIME + "Difference;";
    private static final String VIRTUAL_THREADS = "L" + RUNTIME + "VirtualThreads;";
    private static final String OBJECT = "java/lang/Object";

    private static final Map<String, ErasedType> ERASED_TYPES = Map.of(
            "java/lang/Record", new ErasedType(OBJECT, "isRecord", "castRecord"),
            "java/util/SequencedCollection", new ErasedType("java/util/Collection", "isSequencedCollection", null),
            "java/util/SequencedSet", new ErasedType("java/util/Set", "isSequencedSet", null),
            "java/util/SequencedMap", new ErasedType("java/util/Map", "isSequencedMap", null),
            "java/util/random/RandomGenerator",
            new ErasedType(OBJECT, "isRandomGenerator", "castRandomGenerator"),
            "java/time/InstantSource", new ErasedType(OBJECT, "isInstantSource", "castInstantSource"),
            "java/lang/constant/Constable", new ErasedType(OBJECT, null, null),
            "java/lang/constant/ConstantDesc", new ErasedType(OBJECT, null, null));

    private final String targetPackage;
    private final Map<String, String> shared;
    private final Map<String, ClassNode> classes = new TreeMap<>();
    private final Map<String, String> types = new HashMap<>();
    private final Map<String, Map<String, Method>> methods = new HashMap<>();

    /**
     * Reads the replacements.
     *
     * @param targetPackage the internal name of the package they get in the converted jar
     * @param shared        replacement types of another converted jar that are used instead, by simple name
     */
    Replacements(String targetPackage, Map<String, String> shared) throws IOException {
        this.targetPackage = targetPackage;
        this.shared = shared;
        for (String file : readIndex()) {
            read(file);
        }
    }

    ErasedType erasedType(String name) {
        return ERASED_TYPES.get(name);
    }

    /** Replaces the erased types in the descriptor of a field or method. */
    String erase(String descriptor) {
        Remapper names = new Remapper(Opcodes.ASM9) {
            @Override
            public String map(String name) {
                ErasedType type = erasedType(name);
                return type == null ? name : type.substitute();
            }
        };
        return descriptor.startsWith("(") ? names.mapMethodDesc(descriptor) : names.mapDesc(descriptor);
    }

    /** Returns the class that replaces a whole JDK class, or {@code null}. */
    String type(String name) {
        return types.get(name);
    }

    /** Returns how the replacement of a JDK class differs from it, or {@code null}. */
    String typeDifference(String name) {
        AnnotationNode difference = annotation(classes.get(types.get(name)).invisibleAnnotations, DIFFERENCE);
        return difference == null ? null : (String) difference.values.get(1);
    }

    boolean isShared(String replacement) {
        return shared.containsValue(replacement);
    }

    /** Returns the simple names of all classes that replace a type, with the classes nested in them. */
    static Set<String> typeClasses() throws IOException {
        Replacements replacements = new Replacements("x", Map.of());
        return replacements.classes.keySet().stream().filter(replacements::isType)
                .map(name -> name.substring(2)).collect(Collectors.toSet());
    }

    /** Returns whether a class replaces a type or is nested in one that does. */
    boolean isType(String replacement) {
        return types.values().stream().anyMatch(type -> outermost(type).equals(outermost(replacement)));
    }

    private static String outermost(String name) {
        int nested = name.indexOf('$', name.lastIndexOf('/'));
        return nested < 0 ? name : name.substring(0, nested);
    }

    /** Returns the class with this name in the converted jar, or {@code null} if it is no replacement. */
    ClassNode classNode(String name) {
        return classes.get(name);
    }

    String helper(String simpleName) {
        return targetPackage + '/' + simpleName;
    }

    /**
     * Finds the method that replaces a member of exactly this class.
     *
     * @param parameters the descriptors of the parameters, with the object first for an instance method,
     *                   but without its type
     * @return the method, or {@code null}
     */
    Method method(String owner, String name, String parameters, boolean isStatic) {
        return methods.getOrDefault(owner, Map.of()).get(key(name, parameters, isStatic));
    }

    private static String key(String name, String parameters, boolean isStatic) {
        return (isStatic ? "static " : "") + name + '(' + parameters + ')';
    }

    private static List<String> readIndex() throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(open("index.txt"),
                StandardCharsets.UTF_8))) {
            return reader.lines().toList();
        }
    }

    private static InputStream open(String file) throws IOException {
        InputStream content = Replacements.class.getResourceAsStream("/replacements/" + file);
        if (content == null) {
            throw new IOException("replacements/" + file + " is missing in the jar of the downgrader");
        }
        return content;
    }

    private void read(String file) throws IOException {
        ClassNode node = new ClassNode();
        try (InputStream content = open(file)) {
            // The names in the annotations are texts, so they do not change here.
            new ClassReader(content).accept(new ClassRemapper(node, new Remapper(Opcodes.ASM9) {
                @Override
                public String map(String name) {
                    return convertedName(name);
                }
            }), 0);
        }
        classes.put(node.name, node);
        AnnotationNode type = annotation(node.invisibleAnnotations, REPLACES_TYPE);
        if (type != null) {
            types.put(((String) type.values.get(1)).replace('.', '/'), node.name);
        }
        AnnotationNode holder = annotation(node.invisibleAnnotations, REPLACES);
        if (holder != null) {
            readMethods(node, (List<?>) holder.values.get(1));
        }
    }

    private String convertedName(String name) {
        if (!name.startsWith(RUNTIME) || name.equals(annotationClass(name))) {
            return name;
        }
        String simpleName = name.substring(RUNTIME.length());
        return shared.getOrDefault(simpleName, targetPackage + '/' + simpleName);
    }

    private static String annotationClass(String name) {
        String descriptor = "L" + name + ";";
        return Set.of(REPLACES, REPLACES_TYPE, DIFFERENCE, VIRTUAL_THREADS).contains(descriptor) ? name : null;
    }

    private void readMethods(ClassNode node, List<?> owners) {
        AnnotationNode classDifference = annotation(node.invisibleAnnotations, DIFFERENCE);
        for (MethodNode method : node.methods) {
            if ((method.access & Opcodes.ACC_PUBLIC) == 0) {
                continue;
            }
            AnnotationNode difference = annotation(method.invisibleAnnotations, DIFFERENCE);
            if (difference == null) {
                difference = classDifference;
            }
            Method replacement = new Method(node.name, method.name, method.desc,
                    difference == null ? null : (String) difference.values.get(1),
                    annotation(method.invisibleAnnotations, VIRTUAL_THREADS) != null);
            String parameters = parameters(method.desc);
            String name = method.name.equals("create") ? "<init>" : method.name;
            for (Object owner : owners) {
                Map<String, Method> ofOwner =
                        methods.computeIfAbsent(((String) owner).replace('.', '/'), o -> new HashMap<>());
                ofOwner.put(key(name, parameters, true), replacement);
                Type[] types = Type.getArgumentTypes(method.desc);
                if (types.length > 0) {
                    ofOwner.put(key(name, parameters.substring(types[0].getDescriptor().length()), false),
                            replacement);
                }
            }
        }
    }

    static String parameters(String descriptor) {
        return descriptor.substring(1, descriptor.indexOf(')'));
    }

    private static AnnotationNode annotation(List<AnnotationNode> annotations, String descriptor) {
        if (annotations != null) {
            for (AnnotationNode annotation : annotations) {
                if (annotation.desc.equals(descriptor)) {
                    return annotation;
                }
            }
        }
        return null;
    }
}
