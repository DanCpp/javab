package org.javab.ast.stmt;

import java.util.Objects;
import org.javab.ast.AstVisitor;
import org.javab.ast.expr.AstExpression;

public class AstExpressionStatement extends AstStatement {
    private final AstExpression expression;

    public AstExpressionStatement(AstExpression expression) {
        this.expression = Objects.requireNonNull(expression, "expression");
    }

    public AstExpression getExpression() {
        return expression;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}
