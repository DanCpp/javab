package org.javab.ast.stmt;

import java.util.List;
import java.util.Objects;
import org.javab.ast.AstVisitor;
import org.javab.ast.blck.AstBlock;
import org.javab.ast.expr.AstExpression;

public class AstForStatement extends AstStatement {
    private final AstStatement initializer;
    private final AstExpression condition;
    private final List<AstExpression> updates;
    private final AstBlock body;

    public AstForStatement(
            AstStatement initializer,
            AstExpression condition,
            List<AstExpression> updates,
            AstBlock body) {
        if (initializer != null
                && !(initializer instanceof AstVariableDeclarationStatement)
                && !(initializer instanceof AstExpressionStatement)) {
            throw new IllegalArgumentException(
                    "initializer must be a variable declaration or expression statement");
        }
        this.initializer = initializer;
        this.condition = condition;
        this.updates = List.copyOf(Objects.requireNonNull(updates, "updates"));
        this.body = Objects.requireNonNull(body, "body");
    }

    public AstStatement getInitializer() {
        return initializer;
    }

    public AstExpression getCondition() {
        return condition;
    }

    public List<AstExpression> getUpdates() {
        return updates;
    }

    public AstBlock getBody() {
        return body;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}
