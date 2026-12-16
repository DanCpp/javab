package org.javab.ast.blck;

import java.util.List;
import java.util.Objects;
import org.javab.ast.AstVisitor;
import org.javab.ast.stmt.AstStatement;

public class AstBlock extends AstStatement {
    private final List<AstStatement> statements;

    public AstBlock(List<AstStatement> statements) {
        this.statements = List.copyOf(Objects.requireNonNull(statements, "statements"));
    }

    public List<AstStatement> getStatements() {
        return statements;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}