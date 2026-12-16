package org.javab.ast.expr;

import java.util.Objects;
import org.javab.ast.AstVisitor;

public class AstAssignmentExpression extends AstExpression {
    public enum Operator {
        ASSIGN("="),
        ADD_ASSIGN("+="),
        SUBTRACT_ASSIGN("-="),
        MULTIPLY_ASSIGN("*="),
        DIVIDE_ASSIGN("/="),
        REMAINDER_ASSIGN("%=");

        private final String token;

        Operator(String token) {
            this.token = token;
        }

        public String getToken() {
            return token;
        }
    }

    private final AstVariableExpression target;
    private final Operator operator;
    private final AstExpression value;

    public AstAssignmentExpression(AstVariableExpression target, Operator operator, AstExpression value) {
        this.target = Objects.requireNonNull(target, "target");
        this.operator = Objects.requireNonNull(operator, "operator");
        this.value = Objects.requireNonNull(value, "value");
    }

    public AstVariableExpression getTarget() {
        return target;
    }

    public Operator getOperator() {
        return operator;
    }

    public AstExpression getValue() {
        return value;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}
