package org.javab.ast.stmt;

import java.util.Objects;
import org.javab.ast.AstVisitor;
import org.javab.ast.expr.AstExpression;

public class AstVariableDeclarationStatement extends AstStatement {

    private final String type;
    private final String name;
    private final AstExpression initializer;

    public AstVariableDeclarationStatement(String type, String name, AstExpression initializer) {
        this.type = requireText(type, "type");
        this.name = requireText(name, "name");
        this.initializer = initializer;
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public AstExpression getInitializer() {
        return initializer;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}