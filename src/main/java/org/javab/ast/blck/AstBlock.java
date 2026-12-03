package org.javab.ast.blck;

import java.util.List;
import org.javab.ast.AstNode;
import org.javab.ast.AstVisitor;
import org.javab.ast.expr.AstExpression;
import org.javab.ast.stmt.AstStatement;

public abstract class AstBlock extends AstStatement {
    private List<AstStatement> statements;
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}