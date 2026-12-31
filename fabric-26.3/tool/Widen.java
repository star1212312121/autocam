import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Widen.java game.jar out.jar tweaks...: writes the game classes that Fabric's access tweaks change, for javac only (the
 * loader does the same work when the game runs). Tweaks are Fabric API jars, from which only the "transitive" lines
 * count, or a mod's own tweak file.
 */
public final class Widen {

    private record Tweak(String access, String kind, String name, String descriptor) {
    }

    private static final Map<String, List<Tweak>> TWEAKS = new TreeMap<>();

    public static void main(String[] args) throws IOException {
        for (int i = 2; i < args.length; i++) {
            Path source = Path.of(args[i]);

            if (args[i].endsWith(".jar")) {
                readJar(source);
            } else {
                readTweaks(Files.readString(source), false);
            }
        }

        int written = 0;

        try (ZipFile game = new ZipFile(args[0]);
             OutputStream file = Files.newOutputStream(Path.of(args[1]));
             ZipOutputStream out = new ZipOutputStream(file)) {
            for (Map.Entry<String, List<Tweak>> entry : TWEAKS.entrySet()) {
                ZipEntry found = game.getEntry(entry.getKey() + ".class");

                if (found == null) {
                    continue;
                }

                try (InputStream in = game.getInputStream(found)) {
                    out.putNextEntry(new ZipEntry(found.getName()));
                    out.write(change(in.readAllBytes(), entry.getValue()));
                    out.closeEntry();
                    written++;
                }
            }
        }

        System.out.println("widened " + written + " classes");
    }

    private static void readJar(Path path) throws IOException {
        try (ZipFile jar = new ZipFile(path.toFile())) {
            for (Enumeration<? extends ZipEntry> entries = jar.entries(); entries.hasMoreElements(); ) {
                ZipEntry entry = entries.nextElement();

                if (entry.getName().endsWith(".classtweaker") || entry.getName().endsWith(".accesswidener")) {
                    try (InputStream in = jar.getInputStream(entry)) {
                        readTweaks(new String(in.readAllBytes(), StandardCharsets.UTF_8), true);
                    }
                }
            }
        }
    }

    private static void readTweaks(String text, boolean transitiveOnly) {
        for (String line : text.lines().skip(1).toList()) {
            String[] words = line.replaceFirst("#.*", "").trim().split("\\s+");

            if (words.length < 3 || transitiveOnly && !words[0].startsWith("transitive-")) {
                continue;
            }

            String access = words[0].replace("transitive-", "");
            boolean isInterface = access.equals("inject-interface");
            String owner = words[isInterface ? 1 : 2];
            Tweak tweak = isInterface ? new Tweak(access, "class", words[2], "")
                    : new Tweak(access, words[1], words.length > 3 ? words[3] : "", words.length > 4 ? words[4] : "");
            add(owner, tweak);

            // the flags of a nested class are kept in its outer class too
            if (words[1].equals("class") && owner.contains("$")) {
                add(owner.substring(0, owner.lastIndexOf('$')), new Tweak(access, "inner", owner, ""));
            }
        }
    }

    private static void add(String owner, Tweak tweak) {
        TWEAKS.computeIfAbsent(owner, name -> new ArrayList<>()).add(tweak);
    }

    private static int open(int flags) {
        return flags & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PUBLIC;
    }

    private static int apply(int flags, String access, boolean isMethod) {
        return switch (access) {
            case "accessible" -> open(flags);
            case "extendable" -> (isMethod && (flags & Opcodes.ACC_PUBLIC) == 0
                    ? flags & ~Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED : open(flags)) & ~Opcodes.ACC_FINAL;
            case "mutable" -> flags & ~Opcodes.ACC_FINAL;
            default -> flags;
        };
    }

    private static byte[] change(byte[] original, List<Tweak> tweaks) {
        ClassWriter writer = new ClassWriter(0);
        new ClassReader(original).accept(new ClassVisitor(Opcodes.ASM9, writer) {

            private String self;

            private int flagsFor(int flags, String kind, String name, String descriptor) {
                int result = flags;

                for (Tweak tweak : tweaks) {
                    if (tweak.kind.equals(kind) && tweak.name.equals(name) && tweak.descriptor.equals(descriptor)) {
                        result = apply(result, tweak.access, kind.equals("method"));
                    }
                }

                return result;
            }

            @Override
            public void visit(int version, int flags, String name, String signature, String parent, String[] parts) {
                self = name;
                int result = flags;
                List<String> interfaces = new ArrayList<>(List.of(parts));
                StringBuilder generic = signature == null ? null : new StringBuilder(signature);

                for (Tweak tweak : tweaks) {
                    if (tweak.access.equals("inject-interface")) {
                        interfaces.add(tweak.name.replaceFirst("<.*", ""));

                        if (generic != null) {
                            generic.append('L').append(tweak.name).append(';');
                        }
                    } else if (tweak.kind.equals("class")) {
                        result = apply(result, tweak.access, false);
                    } else if (!tweak.kind.equals("inner") && tweak.access.equals("extendable")) {
                        result = open(result) & ~Opcodes.ACC_FINAL;
                    }
                }

                super.visit(version, result, name, generic == null ? null : generic.toString(), parent,
                        interfaces.toArray(String[]::new));
            }

            @Override
            public void visitInnerClass(String name, String outer, String inner, int flags) {
                int result = flags;

                for (Tweak tweak : tweaks) {
                    if (tweak.kind.equals("inner") && tweak.name.equals(name)
                            || tweak.kind.equals("class") && name.equals(self)) {
                        result = apply(result, tweak.access, false);
                    }
                }

                super.visitInnerClass(name, outer, inner, result);
            }

            @Override
            public void visitPermittedSubclass(String name) {
                // javac would refuse mod classes that extend an opened sealed type
            }

            @Override
            public FieldVisitor visitField(int flags, String name, String descriptor, String signature, Object value) {
                return super.visitField(flagsFor(flags, "field", name, descriptor), name, descriptor, signature, value);
            }

            @Override
            public MethodVisitor visitMethod(int flags, String name, String descriptor, String signature,
                                             String[] errors) {
                return super.visitMethod(flagsFor(flags, "method", name, descriptor), name, descriptor, signature,
                        errors);
            }
        }, 0);
        return writer.toByteArray();
    }
}
