package org.javab.ast.stmt;

import org.javab.ast.stmt.AstStatement;
import org.javab.ast.expr.AstExpression;
import org.javab.ast.AstVisitor;


public class AstVariableDeclarationStatement extends AstStatement {

    private final String type;
    private final String name;
    private final AstExpression initializer;

    public AstVariableDeclarationStatement(String type, String name, AstExpression initializer) {
        this.type = type;
        this.name = name;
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

}