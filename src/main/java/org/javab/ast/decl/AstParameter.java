package org.javab.ast.decl;

import java.util.Objects;
import org.javab.ast.AstNode;
import org.javab.ast.AstVisitor;

public class AstParameter extends AstNode {
    private final String type;
    private final String name;

    public AstParameter(String type, String name) {
        this.type = requireText(type, "type");
        this.name = requireText(name, "name");
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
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
