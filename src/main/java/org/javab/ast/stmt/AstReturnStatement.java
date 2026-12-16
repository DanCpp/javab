package org.javab.ast.stmt;

import org.javab.ast.AstVisitor;
import org.javab.ast.expr.AstExpression;
import org.javab.ast.stmt.AstStatement;


public class AstReturnStatement extends AstStatement {

    private final AstExpression expression;

    public AstReturnStatement(AstExpression expression) {
        this.expression = expression;
    }

    public AstExpression getExpression() {
        return expression;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}
