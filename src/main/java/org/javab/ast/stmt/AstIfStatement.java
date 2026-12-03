package org.javab.ast.stmt;
import org.javab.ast.AstNode;
import org.javab.ast.AstVisitor;
import org.javab.ast.expr.AstExpression;
import org.javab.ast.stmt.AstStatement;

public class AstIfStatement extends AstStatement {

    private final AstExpression condition;
    private final AstStatement thenStatement;
    private final AstStatement elseStatement;

    public AstIfStatement(AstExpression condition, AstStatement thenStatement, AstStatement elseStatement) {
        this.condition = condition;
        this.thenStatement = thenStatement;
        this.elseStatement = elseStatement;
    }

    public AstExpression getCondition() {
        return condition;
    }

    public AstStatement getThenStatement() {
        return thenStatement;
    }

    public AstStatement getElseStatement() {
        return elseStatement;
    }

    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}
