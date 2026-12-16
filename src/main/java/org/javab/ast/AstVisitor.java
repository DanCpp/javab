package org.javab.ast;

import org.javab.ast.blck.AstBlock;
import org.javab.ast.decl.AstClass;
import org.javab.ast.decl.AstMethod;
import org.javab.ast.decl.AstParameter;
import org.javab.ast.expr.AstArithmeticExpression;
import org.javab.ast.expr.AstAssignmentExpression;
import org.javab.ast.expr.AstBinaryExpression;
import org.javab.ast.expr.AstLiteralExpression;
import org.javab.ast.expr.AstUnaryExpression;
import org.javab.ast.expr.AstVariableExpression;
import org.javab.ast.stmt.AstExpressionStatement;
import org.javab.ast.stmt.AstForStatement;
import org.javab.ast.stmt.AstIfStatement;
import org.javab.ast.stmt.AstReturnStatement;
import org.javab.ast.stmt.AstVariableDeclarationStatement;
import org.javab.ast.stmt.AstWhileStatement;

public interface AstVisitor {
    void visit(AstClass node);
    void visit(AstMethod node);
    void visit(AstParameter node);

    void visit(AstBlock node);

    void visit(AstExpressionStatement node);
    void visit(AstForStatement node);
    void visit(AstReturnStatement node);
    void visit(AstIfStatement node);
    void visit(AstVariableDeclarationStatement node);
    void visit(AstWhileStatement node);

    void visit(AstArithmeticExpression node);
    void visit(AstAssignmentExpression node);
    void visit(AstBinaryExpression node);
    void visit(AstLiteralExpression node);
    void visit(AstUnaryExpression node);
    void visit(AstVariableExpression node);
}