package org.javab.ast.expr;

import org.javab.ast.AstVisitor;

public class AstArithmeticExpression extends AstExpression {

    public enum Operator {
        ADD,
        SUB,
        MULT,
        DIV,
        MOD,
    }
    private final AstExpression left;
    private final AstExpression right;
    private final Operator operator;

    public AstArithmeticExpression(AstArithmeticExpression left, AstArithmeticExpression right, Operator op) {
        this.left = left;
        this.right = right;
        this.operator = op;
    }

    public AstExpression getLeft() {
        return left;
    }

    public AstExpression getRight() {
        return right;
    }

    public Operator getOperator() {
        return operator;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }

}
