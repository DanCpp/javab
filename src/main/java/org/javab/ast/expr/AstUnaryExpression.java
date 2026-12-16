package org.javab.ast.expr;

import java.util.Objects;
import org.javab.ast.AstVisitor;

public class AstUnaryExpression extends AstExpression {
    public enum Operator {
        PREFIX_INCREMENT("++", true),
        PREFIX_DECREMENT("--", true),
        POSTFIX_INCREMENT("++", false),
        POSTFIX_DECREMENT("--", false),
        NOT("!", true),
        NEGATE("-", true);

        private final String token;
        private final boolean prefix;

        Operator(String token, boolean prefix) {
            this.token = token;
            this.prefix = prefix;
        }

        public String getToken() {
            return token;
        }

        public boolean isPrefix() {
            return prefix;
        }
    }

    private final Operator operator;
    private final AstExpression operand;

    public AstUnaryExpression(Operator operator, AstExpression operand) {
        this.operator = Objects.requireNonNull(operator, "operator");
        this.operand = Objects.requireNonNull(operand, "operand");
        if (isIncrementOrDecrement(operator) && !(operand instanceof AstVariableExpression)) {
            throw new IllegalArgumentException("Increment and decrement require a variable operand");
        }
    }

    public Operator getOperator() {
        return operator;
    }

    public AstExpression getOperand() {
        return operand;
    }

    public boolean isStatementExpression() {
        return isIncrementOrDecrement(operator);
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }

    private static boolean isIncrementOrDecrement(Operator operator) {
        return operator == Operator.PREFIX_INCREMENT
                || operator == Operator.PREFIX_DECREMENT
                || operator == Operator.POSTFIX_INCREMENT
                || operator == Operator.POSTFIX_DECREMENT;
    }
}
