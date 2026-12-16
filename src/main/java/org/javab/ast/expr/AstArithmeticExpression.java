package org.javab.ast.expr;

import java.util.Objects;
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

    public AstArithmeticExpression(AstExpression left, AstExpression right, Operator op) {
        this.left = Objects.requireNonNull(left, "left");
        this.right = Objects.requireNonNull(right, "right");
        this.operator = Objects.requireNonNull(op, "operator");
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
