package org.javab.ast.expr;

import java.util.Objects;
import org.javab.ast.AstVisitor;

public class AstBinaryExpression extends AstExpression {
    public enum Operator {
        ADD("+"),
        SUBTRACT("-"),
        MULTIPLY("*"),
        DIVIDE("/"),
        REMAINDER("%"),
        EQUAL("=="),
        NOT_EQUAL("!="),
        LESS_THAN("<"),
        LESS_THAN_OR_EQUAL("<="),
        GREATER_THAN(">"),
        GREATER_THAN_OR_EQUAL(">="),
        AND("&&"),
        OR("||");

        private final String token;

        Operator(String token) {
            this.token = token;
        }

        public String getToken() {
            return token;
        }
    }

    private final AstExpression left;
    private final AstExpression right;
    private final Operator operator;

    public AstBinaryExpression(AstExpression left, Operator operator, AstExpression right) {
        this.left = Objects.requireNonNull(left, "left");
        this.right = Objects.requireNonNull(right, "right");
        this.operator = Objects.requireNonNull(operator, "operator");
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
