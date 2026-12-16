package org.javab.ast.expr;

import java.util.Objects;
import org.javab.ast.AstVisitor;

public class AstVariableExpression extends AstExpression {
    private final String name;

    public AstVariableExpression(String name) {
        this.name = Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
    }

    public String getName() {
        return name;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}
