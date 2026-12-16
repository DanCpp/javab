package org.javab.ast.stmt;

import java.util.Objects;
import org.javab.ast.AstVisitor;
import org.javab.ast.blck.AstBlock;
import org.javab.ast.expr.AstExpression;

public class AstIfStatement extends AstStatement {

    private final AstExpression condition;
    private final AstBlock thenStatement;
    private final AstBlock elseStatement;

    public AstIfStatement(AstExpression condition, AstBlock thenStatement, AstBlock elseStatement) {
        this.condition = Objects.requireNonNull(condition, "condition");
        this.thenStatement = Objects.requireNonNull(thenStatement, "thenStatement");
        this.elseStatement = elseStatement;
    }

    public AstExpression getCondition() {
        return condition;
    }

    public AstBlock getThenStatement() {
        return thenStatement;
    }

    public AstBlock getElseStatement() {
        return elseStatement;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}
