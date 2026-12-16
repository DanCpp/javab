package org.javab.parser;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import org.javab.class_data.AccessFlags;
import org.javab.class_data.ClassFile;
import org.javab.class_data.ClassHeader;
import org.javab.class_data.ConstantPool;
import org.javab.class_data.DescriptorParser;
import org.javab.class_data.FieldInfo;
import org.javab.class_data.MethodInfo;
import org.javab.class_data.Opcode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ClassFileParserTest {

    @Test
    void parsesSampleClassFile(@TempDir Path tempDir) throws IOException {
        String source = """
                public class Sample {
                    public int sum(int a, int b) {
                        return a + b;
                    }
                }
                """;
        Path javaFile = Files.writeString(tempDir.resolve("Sample.java"), source);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "JDK JavaCompiler is required for tests");
        assertEquals(0, compiler.run(null, null, null, "-g", "-d", tempDir.toString(), javaFile.toString()));

        Path sample = tempDir.resolve("Sample.class");
        ClassHeader header = ClassFileParser.parseHeader(sample);
        assertEquals(0xCAFEBABE, header.magic());
        assertEquals(Runtime.version().feature() + 44, header.majorVersion());

        ClassFile cf = ClassFileParser.parse(sample);
        assertEquals("Sample", cf.thisClass());
        assertEquals("java/lang/Object", cf.superClass());
        assertTrue(AccessFlags.isPublic(cf.accessFlags()));
        assertEquals(2, cf.methods().size());

        MethodInfo sum = cf.findMethod("sum", "(II)I").orElseThrow();
        assertFalse(sum.isStatic());
        assertTrue(sum.hasCode());
        assertEquals(2, sum.code().maxStack());
        assertEquals(3, sum.code().maxLocals());
        assertEquals(4, sum.code().instructions().size());
        assertEquals(Opcode.ILOAD_1, sum.code().instructions().get(0).opcode());
        assertEquals(Opcode.ILOAD_2, sum.code().instructions().get(1).opcode());
        assertEquals(Opcode.IADD, sum.code().instructions().get(2).opcode());
        assertEquals(Opcode.IRETURN, sum.code().instructions().get(3).opcode());
    }

    @Test
    void parsesFieldsInterfacesAndLongDoubleConstantPoolSlots(@TempDir Path tempDir) throws IOException {
        String source = """
                import java.io.Serializable;
                public class RichClass implements Serializable {
                    public static int staticCount = 42;
                    private String label;
                    public static final long BIG_LONG = 1234567890123L;
                    public static final double BIG_DOUBLE = 3.14159;

                    public RichClass(String label) {
                        this.label = label;
                    }

                    public String getLabel() {
                        return label;
                    }
                }
                """;
        ClassFile cf = compileAndParse(tempDir, "RichClass", source);

        assertEquals("RichClass", cf.thisClass());
        assertEquals("java/lang/Object", cf.superClass());
        assertEquals(1, cf.interfaces().size());
        assertEquals("java/io/Serializable", cf.interfaces().get(0));

        assertEquals(4, cf.fields().size());
        FieldInfo staticCount = cf.fields().stream().filter(f -> f.name().equals("staticCount")).findFirst().orElseThrow();
        assertTrue(staticCount.isStatic());
        assertEquals("I", staticCount.descriptor());

        FieldInfo label = cf.fields().stream().filter(f -> f.name().equals("label")).findFirst().orElseThrow();
        assertFalse(label.isStatic());
        assertEquals("Ljava/lang/String;", label.descriptor());

        // Verify constant pool has LongValue and DoubleValue without breaking subsequent CP entries
        ConstantPool cp = cf.constantPool();
        boolean sawLong = false;
        boolean sawDouble = false;
        for (int i = 1; i < cp.size(); i++) {
            try {
                var entry = cp.get(i);
                if (entry instanceof ConstantPool.LongValue) sawLong = true;
                if (entry instanceof ConstantPool.DoubleValue) sawDouble = true;
            } catch (IllegalArgumentException ignored) {
                // Expected for the empty second slot after Long/Double
            }
        }
        assertTrue(sawLong, "Expected Long entry in constant pool");
        assertTrue(sawDouble, "Expected Double entry in constant pool");
        assertTrue(cf.findMethod("getLabel", "()Ljava/lang/String;").isPresent());
    }

    @Test
    void skipsExceptionTableAndCodeSubAttributes(@TempDir Path tempDir) throws IOException {
        String source = """
                public class WithTryCatch {
                    public int safe(int x) {
                        try {
                            return x + 1;
                        } catch (RuntimeException e) {
                            return -1;
                        }
                    }
                }
                """;
        ClassFile cf = compileAndParse(tempDir, "WithTryCatch", source);
        MethodInfo safe = cf.findMethod("safe", "(I)I").orElseThrow();
        assertTrue(safe.hasCode());
        assertFalse(safe.code().instructions().isEmpty());
    }

    @Test
    void rejectsInvalidMagicAndUnsupportedOpcodes(@TempDir Path tempDir) throws IOException {
        assertThrows(IOException.class, () -> ClassFileParser.parse(new byte[]{0, 1, 2, 3}));

        String source = """
                public class Unsupported {
                    public long addLong(long a, long b) {
                        return a + b;
                    }
                }
                """;
        Path javaFile = Files.writeString(tempDir.resolve("Unsupported.java"), source);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler);
        assertEquals(0, compiler.run(null, null, null, "-d", tempDir.toString(), javaFile.toString()));
        Path classFile = tempDir.resolve("Unsupported.class");

        UnsupportedOperationException ex = assertThrows(
                UnsupportedOperationException.class,
                () -> ClassFileParser.parse(classFile));
        assertTrue(ex.getMessage().contains("Unsupported bytecode opcode"));
    }

    @Test
    void parsesMethodDescriptors() {
        var desc = DescriptorParser.parseMethodDescriptor("(ILjava/lang/String;Z)V");
        assertEquals(java.util.List.of("I", "Ljava/lang/String;", "Z"), desc.parameterTypes());
        assertEquals("V", desc.returnType());
        assertEquals("String", DescriptorParser.toReadableType("Ljava/lang/String;"));
        assertEquals("int", DescriptorParser.toReadableType("I"));
        assertEquals("boolean", DescriptorParser.toReadableType("Z"));
        assertEquals("void", DescriptorParser.toReadableType("V"));
    }

    static ClassFile compileAndParse(Path tempDir, String className, String source) throws IOException {
        Path javaFile = Files.writeString(tempDir.resolve(className + ".java"), source);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "JDK JavaCompiler is required for tests");
        int exit = compiler.run(null, null, null, "-g", "-d", tempDir.toString(), javaFile.toString());
        assertEquals(0, exit, "javac failed for " + className);
        return ClassFileParser.parse(tempDir.resolve(className + ".class"));
    }
}
