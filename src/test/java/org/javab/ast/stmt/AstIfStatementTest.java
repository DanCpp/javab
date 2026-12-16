package org.javab.ast.stmt;

import java.util.List;
import org.javab.ast.blck.AstBlock;
import org.javab.ast.expr.AstBinaryExpression;
import org.javab.ast.expr.AstExpression;
import org.javab.ast.expr.AstLiteralExpression;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AstIfStatementTest {

    @Test
    void testStoresConditionAndBracedBranches() {
        AstExpression condition = condition();
        AstBlock thenBlock = new AstBlock(List.of(new AstReturnStatement(null)));
        AstBlock elseBlock = new AstBlock(List.of(new AstReturnStatement(null)));

        AstIfStatement statement = new AstIfStatement(condition, thenBlock, elseBlock);

        assertSame(condition, statement.getCondition());
        assertSame(thenBlock, statement.getThenStatement());
        assertSame(elseBlock, statement.getElseStatement());
    }

    @Test
    void testAllowsMissingElseBranch() {
        AstBlock thenBlock = new AstBlock(List.of());

        AstIfStatement statement = new AstIfStatement(condition(), thenBlock, null);

        assertSame(thenBlock, statement.getThenStatement());
        assertNull(statement.getElseStatement());
    }

    @Test
    void testRequiresThenBlock() {
        assertThrows(NullPointerException.class, () -> new AstIfStatement(condition(), null, null));
    }

    @Test
    void testSupportsNestedIfInsideElseBlock() {
        AstIfStatement nestedIf = new AstIfStatement(condition(), new AstBlock(List.of()), null);
        AstBlock elseBlock = new AstBlock(List.of(nestedIf));

        AstIfStatement statement = new AstIfStatement(condition(), new AstBlock(List.of()), elseBlock);

        assertSame(nestedIf, statement.getElseStatement().getStatements().get(0));
    }

    private static AstExpression condition() {
        return new AstBinaryExpression(
                new AstLiteralExpression(1),
                AstBinaryExpression.Operator.GREATER_THAN,
                new AstLiteralExpression(0));
    }
}
