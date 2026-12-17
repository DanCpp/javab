package org.javab.codegen;

import java.util.Objects;
import org.javab.ast.AstVisitor;
import org.javab.ast.blck.AstBlock;
import org.javab.ast.decl.AstClass;
import org.javab.ast.decl.AstMethod;
import org.javab.ast.decl.AstParameter;
import org.javab.ast.expr.AstAssignmentExpression;
import org.javab.ast.expr.AstBinaryExpression;
import org.javab.ast.expr.AstExpression;
import org.javab.ast.expr.AstLiteralExpression;
import org.javab.ast.expr.AstUnaryExpression;
import org.javab.ast.expr.AstVariableExpression;
import org.javab.ast.stmt.AstExpressionStatement;
import org.javab.ast.stmt.AstForStatement;
import org.javab.ast.stmt.AstIfStatement;
import org.javab.ast.stmt.AstReturnStatement;
import org.javab.ast.stmt.AstStatement;
import org.javab.ast.stmt.AstVariableDeclarationStatement;
import org.javab.ast.stmt.AstWhileStatement;

public class JavaSourcePrinter implements AstVisitor {
    private final StringBuilder source = new StringBuilder();
    private int indentLevel;

    public String print(AstClass node) {
        Objects.requireNonNull(node, "node");
        source.setLength(0);
        indentLevel = 0;
        node.accept(this);
        return source.toString();
    }

    @Override
    public void visit(AstClass node) {
        source.append("class ").append(node.getName()).append(" {\n");
        indentLevel++;
        for (AstMethod method : node.getMethods()) {
            method.accept(this);
        }
        indentLevel--;
        source.append("}\n");
    }

    @Override
    public void visit(AstMethod node) {
        appendIndent();
        source.append(node.getReturnType()).append(' ').append(node.getName()).append('(');
        for (int i = 0; i < node.getParameters().size(); i++) {
            if (i > 0) {
                source.append(", ");
            }
            node.getParameters().get(i).accept(this);
        }
        source.append(") ");
        node.getBody().accept(this);
        source.append('\n');
    }

    @Override
    public void visit(AstParameter node) {
        source.append(node.getType()).append(' ').append(node.getName());
    }

    @Override
    public void visit(AstBlock node) {
        source.append("{\n");
        indentLevel++;
        for (var statement : node.getStatements()) {
            appendIndent();
            statement.accept(this);
        }
        indentLevel--;
        appendIndent();
        source.append('}');
    }

    @Override
    public void visit(AstExpressionStatement node) {
        appendStatementExpression(node.getExpression());
        source.append(";\n");
    }

    @Override
    public void visit(AstForStatement node) {
        source.append("for (");
        if (node.getInitializer() != null) {
            appendForInitializer(node.getInitializer());
        }
        source.append("; ");
        if (node.getCondition() != null) {
            node.getCondition().accept(this);
        }
        source.append("; ");
        for (int i = 0; i < node.getUpdates().size(); i++) {
            if (i > 0) {
                source.append(", ");
            }
            appendStatementExpression(node.getUpdates().get(i));
        }
        source.append(") ");
        node.getBody().accept(this);
        source.append('\n');
    }

    @Override
    public void visit(AstReturnStatement node) {
        source.append("return");
        if (node.getExpression() != null) {
            source.append(' ');
            node.getExpression().accept(this);
        }
        source.append(";\n");
    }

    @Override
    public void visit(AstIfStatement node) {
        source.append("if ");
        appendCondition(node.getCondition());
        source.append(' ');
        node.getThenStatement().accept(this);
        if (node.getElseStatement() != null) {
            source.append(" else ");
            node.getElseStatement().accept(this);
        }
        source.append('\n');
    }

    @Override
    public void visit(AstVariableDeclarationStatement node) {
        appendVariableDeclaration(node);
        source.append(";\n");
    }

    @Override
    public void visit(AstWhileStatement node) {
        source.append("while ");
        appendCondition(node.getCondition());
        source.append(' ');
        node.getBody().accept(this);
        source.append('\n');
    }

    @Override
    public void visit(AstAssignmentExpression node) {
        source.append('(');
        node.getTarget().accept(this);
        source.append(' ').append(node.getOperator().getToken()).append(' ');
        node.getValue().accept(this);
        source.append(')');
    }

    @Override
    public void visit(AstBinaryExpression node) {
        source.append('(');
        appendBinaryExpression(node);
        source.append(')');
    }

    @Override
    public void visit(AstLiteralExpression node) {
        Object value = node.getValue();
        if (value == null) {
            source.append("null");
        } else if (value instanceof String stringValue) {
            appendEscaped(stringValue, '"');
        } else if (value instanceof Character charValue) {
            appendEscaped(charValue.toString(), '\'');
        } else if (value instanceof Long) {
            source.append(value).append('L');
        } else if (value instanceof Float) {
            source.append(value).append('F');
        } else {
            source.append(value);
        }
    }

    @Override
    public void visit(AstUnaryExpression node) {
        source.append('(');
        if (node.getOperator().isPrefix()) {
            source.append(node.getOperator().getToken());
            node.getOperand().accept(this);
        } else {
            node.getOperand().accept(this);
            source.append(node.getOperator().getToken());
        }
        source.append(')');
    }

    @Override
    public void visit(AstVariableExpression node) {
        source.append(node.getName());
    }

    private void appendCondition(AstExpression condition) {
        source.append('(');
        if (condition instanceof AstBinaryExpression binary) {
            appendBinaryExpression(binary);
        } else {
            condition.accept(this);
        }
        source.append(')');
    }

    private void appendBinaryExpression(AstBinaryExpression node) {
        node.getLeft().accept(this);
        source.append(' ').append(node.getOperator().getToken()).append(' ');
        node.getRight().accept(this);
    }

    private void appendForInitializer(AstStatement initializer) {
        if (initializer instanceof AstVariableDeclarationStatement declaration) {
            appendVariableDeclaration(declaration);
        } else if (initializer instanceof AstExpressionStatement expressionStatement) {
            appendStatementExpression(expressionStatement.getExpression());
        } else {
            throw new IllegalArgumentException("Unsupported for-loop initializer: " + initializer.getClass().getName());
        }
    }

    private void appendStatementExpression(AstExpression expression) {
        if (expression instanceof AstAssignmentExpression assignment) {
            assignment.getTarget().accept(this);
            source.append(' ').append(assignment.getOperator().getToken()).append(' ');
            assignment.getValue().accept(this);
        } else if (expression instanceof AstBinaryExpression binary) {
            binary.getLeft().accept(this);
            source.append(' ').append(binary.getOperator().getToken()).append(' ');
            binary.getRight().accept(this);
        } else if (expression instanceof AstUnaryExpression unary && unary.isStatementExpression()) {
            if (unary.getOperator().isPrefix()) {
                source.append(unary.getOperator().getToken());
                unary.getOperand().accept(this);
            } else {
                unary.getOperand().accept(this);
                source.append(unary.getOperator().getToken());
            }
        } else {
            throw new IllegalArgumentException("Expression is not a valid Java statement expression: "
                    + expression.getClass().getName());
        }
    }

    private void appendVariableDeclaration(AstVariableDeclarationStatement node) {
        source.append(node.getType()).append(' ').append(node.getName());
        if (node.getInitializer() != null) {
            source.append(" = ");
            node.getInitializer().accept(this);
        }
    }

    private void appendIndent() {
        source.append("    ".repeat(indentLevel));
    }

    private void appendEscaped(String value, char quote) {
        source.append(quote);
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character == '\\' || character == quote) {
                source.append('\\').append(character);
            } else {
                switch (character) {
                    case '\b' -> source.append("\\b");
                    case '\t' -> source.append("\\t");
                    case '\n' -> source.append("\\n");
                    case '\f' -> source.append("\\f");
                    case '\r' -> source.append("\\r");
                    default -> {
                        if (character < 0x20 || character == 0x7f) {
                            source.append('\\').append(String.format("%03o", (int) character));
                        } else {
                            source.append(character);
                        }
                    }
                }
            }
        }
        source.append(quote);
    }
}