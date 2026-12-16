package org.javab.ast.stmt;

import java.util.Objects;
import org.javab.ast.AstVisitor;
import org.javab.ast.blck.AstBlock;
import org.javab.ast.expr.AstExpression;

public class AstWhileStatement extends AstStatement {
    private final AstExpression condition;
    private final AstBlock body;

    public AstWhileStatement(AstExpression condition, AstBlock body) {
        this.condition = Objects.requireNonNull(condition, "condition");
        this.body = Objects.requireNonNull(body, "body");
    }

    public AstExpression getCondition() {
        return condition;
    }

    public AstBlock getBody() {
        return body;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}
