package org.javab.ast.decl;

import java.util.List;
import java.util.Objects;
import org.javab.ast.AstNode;
import org.javab.ast.AstVisitor;

public class AstClass extends AstNode {
    private final String name;
    private final List<AstMethod> methods;

    public AstClass(String name, List<AstMethod> methods) {
        this.name = Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.methods = List.copyOf(Objects.requireNonNull(methods, "methods"));
    }

    public String getName() {
        return name;
    }

    public List<AstMethod> getMethods() {
        return methods;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}
