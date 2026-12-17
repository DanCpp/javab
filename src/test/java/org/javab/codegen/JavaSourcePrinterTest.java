package org.javab.codegen;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import org.javab.ast.blck.AstBlock;
import org.javab.ast.decl.AstClass;
import org.javab.ast.decl.AstMethod;
import org.javab.ast.decl.AstParameter;
import org.javab.ast.expr.AstAssignmentExpression;
import org.javab.ast.expr.AstBinaryExpression;
import org.javab.ast.expr.AstExpression;
import org.javab.ast.expr.AstLiteralExpression;
import org.javab.ast.expr.AstUnaryExpression;
import org.javab.ast.expr.AstVariableExpression;
import org.javab.ast.stmt.AstExpressionStatement;
import org.javab.ast.stmt.AstForStatement;
import org.javab.ast.stmt.AstIfStatement;
import org.javab.ast.stmt.AstReturnStatement;
import org.javab.ast.stmt.AstVariableDeclarationStatement;
import org.javab.ast.stmt.AstWhileStatement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class JavaSourcePrinterTest {

    @Test
    void testPrintsClassWithMultipleMethods() {
        AstMethod first = new AstMethod(
                "int",
                "first",
                List.of(new AstParameter("int", "value")),
                new AstBlock(List.of(new AstReturnStatement(new AstVariableExpression("value")))));
        AstMethod second = new AstMethod("void", "second", List.of(), new AstBlock(List.of()));
        AstClass astClass = new AstClass("Example", List.of(first, second));

        assertEquals("""
                class Example {
                    int first(int value) {
                        return value;
                    }
                    void second() {
                    }
                }
                """, new JavaSourcePrinter().print(astClass));
    }

    @Test
    void testPrintsIfWhileAndForWithBracedBodies() {
        AstVariableExpression limit = new AstVariableExpression("limit");
        AstVariableExpression index = new AstVariableExpression("i");
        AstExpression positiveLimit = new AstBinaryExpression(
                limit,
                AstBinaryExpression.Operator.GREATER_THAN,
                new AstLiteralExpression(0));
        AstIfStatement ifStatement = new AstIfStatement(
                positiveLimit,
                new AstBlock(List.of()),
                new AstBlock(List.of(new AstReturnStatement(null))));
        AstWhileStatement whileStatement = new AstWhileStatement(
                new AstBinaryExpression(
                        limit,
                        AstBinaryExpression.Operator.GREATER_THAN,
                        new AstLiteralExpression(1)),
                new AstBlock(List.of(new AstExpressionStatement(
                        new AstUnaryExpression(AstUnaryExpression.Operator.POSTFIX_DECREMENT, limit)))));
        AstForStatement forStatement = new AstForStatement(
                new AstVariableDeclarationStatement("int", "i", new AstLiteralExpression(0)),
                new AstBinaryExpression(
                        index,
                        AstBinaryExpression.Operator.LESS_THAN,
                        limit),
                List.of(new AstUnaryExpression(AstUnaryExpression.Operator.POSTFIX_INCREMENT, index)),
                new AstBlock(List.of()));
        AstMethod method = new AstMethod(
                "void",
                "run",
                List.of(new AstParameter("int", "limit")),
                new AstBlock(List.of(ifStatement, whileStatement, forStatement)));

        assertEquals("""
                class Loops {
                    void run(int limit) {
                        if (limit > 0) {
                        } else {
                            return;
                        }
                        while (limit > 1) {
                            limit--;
                        }
                        for (int i = 0; (i < limit); i++) {
                        }
                    }
                }
                """, new JavaSourcePrinter().print(new AstClass("Loops", List.of(method))));
    }

    @Test
    void testPreservesNestedConditionGrouping() {
        AstVariableExpression flag = new AstVariableExpression("flag");
        AstExpression either = new AstBinaryExpression(
                flag, AstBinaryExpression.Operator.OR, new AstLiteralExpression(false));
        AstExpression condition = new AstBinaryExpression(
                either, AstBinaryExpression.Operator.AND, flag);
        AstBlock empty = new AstBlock(List.of());
        AstMethod method = new AstMethod(
                "void", "run", List.of(new AstParameter("boolean", "flag")),
                new AstBlock(List.of(
                        new AstIfStatement(condition, empty, null),
                        new AstIfStatement(flag, empty, null))));

        assertEquals("""
                class Conditions {
                    void run(boolean flag) {
                        if ((flag || false) && flag) {
                        }
                        if (flag) {
                        }
                    }
                }
                """, new JavaSourcePrinter().print(new AstClass("Conditions", List.of(method))));
    }

    @Test
    void testPrintsBinaryExpressionsAndEscapedStringLiterals() {
        AstExpression sum = new AstBinaryExpression(
                new AstLiteralExpression(1),
                AstBinaryExpression.Operator.ADD,
                new AstLiteralExpression(2));
        AstMethod method = new AstMethod(
                "String",
                "message",
                List.of(),
                new AstBlock(List.of(new AstReturnStatement(new AstLiteralExpression("say \"hi\"\n")))));
        AstClass astClass = new AstClass("Text", List.of(
                method,
                new AstMethod(
                        "int",
                        "sum",
                        List.of(),
                        new AstBlock(List.of(new AstReturnStatement(sum))))));
        JavaSourcePrinter printer = new JavaSourcePrinter();

        assertEquals("""
                class Text {
                    String message() {
                        return "say \\"hi\\"\\n";
                    }
                    int sum() {
                        return (1 + 2);
                    }
                }
                """, printer.print(astClass));
        assertEquals("class Empty {\n}\n", printer.print(new AstClass("Empty", List.of())));
    }

    @Test
    void testGeneratedControlFlowCompiles(@TempDir Path tempDir) throws IOException {
        AstVariableExpression sum = new AstVariableExpression("sum");
        AstVariableExpression index = new AstVariableExpression("i");
        AstForStatement forStatement = new AstForStatement(
                new AstVariableDeclarationStatement("int", "i", new AstLiteralExpression(0)),
                new AstBinaryExpression(index, AstBinaryExpression.Operator.LESS_THAN, new AstLiteralExpression(3)),
                List.of(new AstUnaryExpression(AstUnaryExpression.Operator.POSTFIX_INCREMENT, index)),
                new AstBlock(List.of(new AstIfStatement(
                        new AstBinaryExpression(index, AstBinaryExpression.Operator.EQUAL, new AstLiteralExpression(1)),
                        new AstBlock(List.of(new AstExpressionStatement(new AstAssignmentExpression(
                                sum, AstAssignmentExpression.Operator.ADD_ASSIGN, index)))),
                        new AstBlock(List.of())))));
        AstWhileStatement whileStatement = new AstWhileStatement(
                new AstBinaryExpression(sum, AstBinaryExpression.Operator.LESS_THAN, new AstLiteralExpression(3)),
                new AstBlock(List.of(new AstExpressionStatement(
                        new AstUnaryExpression(AstUnaryExpression.Operator.POSTFIX_INCREMENT, sum)))));
        AstMethod method = new AstMethod(
                "int",
                "calculate",
                List.of(),
                new AstBlock(List.of(
                        new AstVariableDeclarationStatement("int", "sum", new AstLiteralExpression(0)),
                        forStatement,
                        whileStatement,
                        new AstReturnStatement(sum))));
        String source = new JavaSourcePrinter().print(new AstClass("Generated", List.of(method)));
        Path sourceFile = Files.writeString(tempDir.resolve("Generated.java"), source);
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();

        assertNotNull(compiler);
        assertEquals(0, compiler.run(null, null, null, "-d", tempDir.toString(), sourceFile.toString()));
    }
}
