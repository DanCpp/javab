package org.javab.ast;

import org.javab.ast.blck.*;
import org.javab.ast.stmt.*;
import org.javab.ast.expr.*;

public interface AstVisitor {
    void visit(AstBlock node);

    // TODO create more types of statement
    void visit(AstReturnStatement node);
    void visit(AstIfStatement node);
    void visit(AstVariableDeclarationStatement node);

    // TODO create more types of expression
    void visit(AstArithmeticExpression node);
}