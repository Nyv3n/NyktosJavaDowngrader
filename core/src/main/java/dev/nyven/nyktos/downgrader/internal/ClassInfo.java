package dev.nyven.nyktos.downgrader.internal;

import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What other classes can see of a class.
 *
 * @param name       the internal name
 * @param superName  the internal name of the superclass, or {@code null}
 * @param interfaces the internal names of the interfaces
 * @param members    the access flags of all fields and methods, by {@link #key}
 * @param preview    whether the class is a preview API of the JDK
 */
record ClassInfo(String name, String superName, List<String> interfaces, Map<String, Integer> members,
                 boolean preview) {

    static String key(String name, String descriptor) {
        return name + ' ' + descriptor;
    }

    /** Reads a class. Members that are a preview API of the JDK are left out. */
    static ClassInfo read(byte[] content) {
        Reader reader = new Reader();
        new ClassReader(content).accept(reader,
                ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return new ClassInfo(reader.name, reader.superName, reader.interfaces, reader.members, reader.preview);
    }

    /** The package and the nested name of the annotation differ between the JDK releases. */
    private static boolean isPreviewAnnotation(String descriptor) {
        return descriptor.startsWith("Ljdk/internal/") && descriptor.contains("/PreviewFeature");
    }

    private static final class Reader extends ClassVisitor {

        private final Map<String, Integer> members = new HashMap<>();
        private String name;
        private String superName;
        private List<String> interfaces;
        private boolean preview;

        Reader() {
            super(Opcodes.ASM9);
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName,
                          String[] interfaces) {
            this.name = name;
            this.superName = superName;
            this.interfaces = List.of(interfaces);
        }

        @Override
        public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
            preview |= isPreviewAnnotation(descriptor);
            return null;
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
            String key = key(name, descriptor);
            members.put(key, access);
            return new FieldVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    removeIfPreview(key, descriptor);
                    return null;
                }
            };
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                                         String[] exceptions) {
            String key = key(name, descriptor);
            members.put(key, access);
            return new MethodVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    removeIfPreview(key, descriptor);
                    return null;
                }
            };
        }

        private void removeIfPreview(String key, String annotation) {
            if (isPreviewAnnotation(annotation)) {
                members.remove(key);
            }
        }
    }
}
