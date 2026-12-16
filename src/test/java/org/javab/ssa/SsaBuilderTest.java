package org.javab.ssa;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.javab.class_data.BytecodeInstruction;
import org.javab.class_data.ClassFile;
import org.javab.class_data.ClassHeader;
import org.javab.class_data.CodeAttribute;
import org.javab.class_data.ConstantPool;
import org.javab.class_data.MethodInfo;
import org.javab.class_data.Opcode;
import org.javab.parser.ClassFileParser;
import org.javab.ssa.expr.SsaBinaryExpr;
import org.javab.ssa.expr.SsaInvokeExpr;
import org.javab.ssa.expr.SsaNewExpr;
import org.javab.ssa.stmt.PhiNode;
import org.javab.ssa.stmt.SsaAssignStatement;
import org.javab.ssa.stmt.SsaBranchStatement;
import org.javab.ssa.stmt.SsaFieldStoreStatement;
import org.javab.ssa.stmt.SsaInvokeStatement;
import org.javab.ssa.stmt.SsaJumpStatement;
import org.javab.ssa.stmt.SsaReturnStatement;
import org.javab.ssa.stmt.SsaStatement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SsaBuilderTest {

    @Test
    void buildsRawSsaForSampleClass(@TempDir Path tempDir) throws IOException {
        String source = """
                public class Sample {
                    public int sum(int a, int b) {
                        return a + b;
                    }
                }
                """;
        ClassFile cf = compileAndParse(tempDir, "Sample", source);
        MethodInfo sum = cf.findMethod("sum", "(II)I").orElseThrow();
        SsaGraph graph = SsaBuilder.buildMethod(cf, sum);

        assertValidSsaGraph(graph);
        assertTrue(graph.getThisVariable().isPresent());
        assertEquals(2, graph.getParameters().size());
        assertEquals(1, graph.getBlocks().size());

        SsaBasicBlock entry = graph.getEntryBlock();
        assertEquals(2, entry.getStatements().size());
        assertInstanceOf(SsaAssignStatement.class, entry.getStatements().get(0));
        assertInstanceOf(SsaReturnStatement.class, entry.getStatements().get(1));
    }

    @Test
    void handlesArithmeticUnaryAndIinc(@TempDir Path tempDir) throws IOException {
        String source = """
                public class Arith {
                    public static int compute(int a, int b) {
                        int x = (a - b) * 3 + (-a) / 2 + (a % 5);
                        x += 7;
                        x -= 2;
                        return x;
                    }
                }
                """;
        ClassFile cf = compileAndParse(tempDir, "Arith", source);
        MethodInfo method = cf.findMethod("compute", "(II)I").orElseThrow();
        SsaGraph graph = SsaBuilder.buildMethod(cf, method);

        assertValidSsaGraph(graph);
        assertTrue(graph.getThisVariable().isEmpty());
        assertEquals(2, graph.getParameters().size());

        String dumped = graph.dump();
        assertTrue(dumped.contains("-"), "Expected subtraction/negation in dump:\n" + dumped);
        assertTrue(dumped.contains("*"), "Expected multiplication in dump:\n" + dumped);
        assertTrue(dumped.contains("/"), "Expected division in dump:\n" + dumped);
        assertTrue(dumped.contains("%"), "Expected modulo in dump:\n" + dumped);
        // Verify operand order of subtraction: loc0_0 - loc1_0
        assertTrue(dumped.contains("(loc0_0 - loc1_0)"), "Expected left-to-right subtraction order:\n" + dumped);
    }

    @Test
    void insertsPhiNodesForIfElseAndTernaryStackMerge(@TempDir Path tempDir) throws IOException {
        String source = """
                public class Branches {
                    public static int max(int a, int b) {
                        int res;
                        if (a > b) {
                            res = a;
                        } else {
                            res = b;
                        }
                        return res;
                    }

                    public static int ternaryAndShortCircuit(int a, int b, Object o) {
                        int x = (o != null && a > 0) ? 10 : -200;
                        return (b == 0) ? x : (x + 1);
                    }
                }
                """;
        ClassFile cf = compileAndParse(tempDir, "Branches", source);

        SsaGraph maxGraph = SsaBuilder.buildMethod(cf, cf.findMethod("max", "(II)I").orElseThrow());
        assertValidSsaGraph(maxGraph);
        assertTrue(maxGraph.getBlocks().stream().anyMatch(b -> !b.getPhis().isEmpty()),
                "Expected PhiNode at if/else merge:\n" + maxGraph.dump());

        SsaGraph ternaryGraph = SsaBuilder.buildMethod(
                cf, cf.findMethod("ternaryAndShortCircuit", "(IILjava/lang/Object;)I").orElseThrow());
        assertValidSsaGraph(ternaryGraph);
        // Ternary leaves values on operand stack across basic block boundaries -> phi on stk0
        assertTrue(ternaryGraph.getBlocks().stream()
                        .flatMap(b -> b.getPhis().stream())
                        .anyMatch(phi -> phi.getTarget().getName().startsWith("stk")),
                "Expected PhiNode on stack slot for ternary/short-circuit:\n" + ternaryGraph.dump());
    }

    @Test
    void handlesWhileAndForLoops(@TempDir Path tempDir) throws IOException {
        String source = """
                public class Loops {
                    public static int sumWhile(int n) {
                        int sum = 0;
                        int i = 0;
                        while (i < n) {
                            sum = sum + i;
                            i++;
                        }
                        return sum;
                    }

                    public static int sumFor(int n) {
                        int acc = 1;
                        for (int i = 1; i <= n; i++) {
                            acc *= i;
                        }
                        return acc;
                    }
                }
                """;
        ClassFile cf = compileAndParse(tempDir, "Loops", source);

        SsaGraph whileGraph = SsaBuilder.buildMethod(cf, cf.findMethod("sumWhile", "(I)I").orElseThrow());
        assertValidSsaGraph(whileGraph);
        assertTrue(whileGraph.getBlocks().stream().anyMatch(b -> !b.getPhis().isEmpty()),
                "Expected loop header PhiNodes in while:\n" + whileGraph.dump());

        SsaGraph forGraph = SsaBuilder.buildMethod(cf, cf.findMethod("sumFor", "(I)I").orElseThrow());
        assertValidSsaGraph(forGraph);
        assertTrue(forGraph.getBlocks().stream().anyMatch(b -> !b.getPhis().isEmpty()),
                "Expected loop header PhiNodes in for:\n" + forGraph.dump());
    }

    @Test
    void handlesFieldsObjectsNewDupPopAndMethodCalls(@TempDir Path tempDir) throws IOException {
        String source = """
                public class ObjectsAndCalls {
                    public static int globalCounter = 10;
                    private int value;
                    private String tag;

                    public ObjectsAndCalls(int value, String tag) {
                        this.value = value;
                        this.tag = tag;
                    }

                    public int addAndGet(int delta) {
                        this.value = this.value + delta;
                        return this.value;
                    }

                    public String getTag() {
                        return this.tag;
                    }

                    public static String run(int seed) {
                        ObjectsAndCalls obj = new ObjectsAndCalls(seed, "hello");
                        obj.addAndGet(globalCounter); // non-void return popped
                        globalCounter = globalCounter + 1;
                        if (obj == null) {
                            return null;
                        }
                        return obj.getTag();
                    }
                }
                """;
        ClassFile cf = compileAndParse(tempDir, "ObjectsAndCalls", source);
        SsaBuilder builder = new SsaBuilder();
        var all = builder.buildAll(cf);
        assertEquals(5, all.size()); // <init>, addAndGet, getTag, run, <clinit>
        assertTrue(cf.findMethod("<clinit>", "()V").isPresent());
        for (var entry : all.entrySet()) {
            assertValidSsaGraph(entry.getValue());
        }

        SsaGraph runGraph = all.get(cf.findMethod("run", "(I)Ljava/lang/String;").orElseThrow());
        String dump = runGraph.dump();
        assertTrue(dump.contains("new ObjectsAndCalls"), "Expected SsaNewExpr:\n" + dump);
        assertTrue(dump.contains("<init>"), "Expected constructor invokespecial:\n" + dump);
        assertTrue(dump.contains("addAndGet"), "Expected invokevirtual:\n" + dump);
        assertTrue(dump.contains("ObjectsAndCalls.globalCounter"), "Expected static field access/store:\n" + dump);

        boolean hasFieldStore = all.get(cf.findMethod("<init>", "(ILjava/lang/String;)V").orElseThrow())
                .getBlocks().stream()
                .flatMap(b -> b.getStatements().stream())
                .anyMatch(SsaFieldStoreStatement.class::isInstance);
        assertTrue(hasFieldStore);

        boolean hasNewExpr = runGraph.getBlocks().stream()
                .flatMap(b -> b.getStatements().stream())
                .filter(SsaAssignStatement.class::isInstance)
                .map(SsaAssignStatement.class::cast)
                .anyMatch(a -> a.getValue() instanceof SsaNewExpr);
        assertTrue(hasNewExpr);

        boolean hasInvokeExpr = runGraph.getBlocks().stream()
                .flatMap(b -> b.getStatements().stream())
                .anyMatch(s -> s instanceof SsaInvokeStatement
                        || (s instanceof SsaAssignStatement a && a.getValue() instanceof SsaInvokeExpr));
        assertTrue(hasInvokeExpr);
    }

    @Test
    void createsDedicatedEntryBlockWhenOffsetZeroIsLoopTarget() {
        // Hand-crafted bytecode:
        // 0: iload_0
        // 1: ifeq 7
        // 4: goto 0
        // 7: return
        byte[] code = new byte[]{
                (byte) 0x1A,             // 0: iload_0
                (byte) 0x99, 0x00, 0x06, // 1: ifeq -> 7 (offset 1 + 6)
                (byte) 0xA7, (byte) 0xFF, (byte) 0xFC, // 4: goto -> 0 (offset 4 - 4)
                (byte) 0xB1              // 7: return
        };
        List<BytecodeInstruction> instrs = org.javab.parser.BytecodeDecoder.decode(code);
        ConstantPool cp = new ConstantPool(new ConstantPool.CpEntry[1]);
        MethodInfo method = new MethodInfo(
                org.javab.class_data.AccessFlags.ACC_STATIC,
                "loopAtZero",
                "(I)V",
                new CodeAttribute(1, 1, code, instrs));
        ClassFile cf = new ClassFile(
                new ClassHeader(0xCAFEBABE, 0, 65),
                cp, 0, "Test", "java/lang/Object", List.of(), List.of(), List.of(method));

        SsaGraph graph = SsaBuilder.buildMethod(cf, method);
        assertValidSsaGraph(graph);
        assertTrue(graph.getEntryBlock().getPredecessors().isEmpty(),
                "Entry block must never have predecessors even when offset 0 is a loop target");
        assertTrue(graph.getBlocks().stream().anyMatch(b -> !b.getPhis().isEmpty()),
                "Expected PhiNode at loop header block");
    }

    private static ClassFile compileAndParse(Path tempDir, String className, String source) throws IOException {
        Path javaFile = java.nio.file.Files.writeString(tempDir.resolve(className + ".java"), source);
        var compiler = javax.tools.ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler);
        assertEquals(0, compiler.run(null, null, null, "-d", tempDir.toString(), javaFile.toString()));
        return ClassFileParser.parse(tempDir.resolve(className + ".class"));
    }

    private static void assertValidSsaGraph(SsaGraph graph) {
        assertNotNull(graph.getEntryBlock());
        assertTrue(graph.getEntryBlock().getPredecessors().isEmpty(), "Entry block must have no predecessors");

        Set<SsaBasicBlock> reachable = new HashSet<>(graph.getReversePostOrder());
        assertEquals(Set.copyOf(graph.getBlocks()), reachable, "All blocks in graph must be reachable");

        for (SsaBasicBlock block : graph.getBlocks()) {
            assertFalse(block.getStatements().isEmpty(), "Block #" + block.getId() + " has no statements");
            SsaStatement terminator = block.getTerminator().orElseThrow();
            assertTrue(terminator.isTerminator(), "Last statement must be terminator in Block#" + block.getId());

            if (terminator instanceof SsaBranchStatement branch) {
                assertTrue(block.getSuccessors().contains(branch.getTrueTarget()));
                assertTrue(block.getSuccessors().contains(branch.getFalseTarget()));
                assertInstanceOf(SsaBinaryExpr.class, branch.getCondition());
            } else if (terminator instanceof SsaJumpStatement jump) {
                assertEquals(List.of(jump.getTarget()), block.getSuccessors());
            } else if (terminator instanceof SsaReturnStatement) {
                assertTrue(block.getSuccessors().isEmpty());
            } else {
                fail("Unexpected terminator: " + terminator);
            }

            Set<SsaBasicBlock> preds = Set.copyOf(block.getPredecessors());
            for (PhiNode phi : block.getPhis()) {
                assertEquals(preds, phi.getOperands().keySet(),
                        "Phi operands mismatch predecessors in Block#" + block.getId() + ": " + phi);
            }
        }
    }
}
