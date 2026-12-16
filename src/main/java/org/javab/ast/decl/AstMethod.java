package org.javab.ast.decl;

import java.util.List;
import java.util.Objects;
import org.javab.ast.AstNode;
import org.javab.ast.AstVisitor;
import org.javab.ast.blck.AstBlock;

public class AstMethod extends AstNode {
    private final String returnType;
    private final String name;
    private final List<AstParameter> parameters;
    private final AstBlock body;

    public AstMethod(String returnType, String name, List<AstParameter> parameters, AstBlock body) {
        this.returnType = requireText(returnType, "returnType");
        this.name = requireText(name, "name");
        this.parameters = List.copyOf(Objects.requireNonNull(parameters, "parameters"));
        this.body = Objects.requireNonNull(body, "body");
    }

    public String getReturnType() {
        return returnType;
    }

    public String getName() {
        return name;
    }

    public List<AstParameter> getParameters() {
        return parameters;
    }

    public AstBlock getBody() {
        return body;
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
