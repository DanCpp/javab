package org.javab.ssa.expr;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SsaBinaryExpr extends SsaExpression {

    public enum Op {
        ADD("+"), SUB("-"), MUL("*"), DIV("/"), MOD("%"),
        EQ("=="), NE("!="), LT("<"), LE("<="), GT(">"), GE(">="),
        AND("&&"), OR("||");

        private final String symbol;

        Op(String symbol) {
            this.symbol = symbol;
        }

        public String getSymbol() {
            return symbol;
        }

        public Op invert() {
            return switch (this) {
                case EQ -> NE;
                case NE -> EQ;
                case LT -> GE;
                case LE -> GT;
                case GT -> LE;
                case GE -> LT;
                default -> throw new UnsupportedOperationException("Cannot invert operator: " + this);
            };
        }
    }

    private final SsaExpression left;
    private final SsaExpression right;
    private final Op op;

    public SsaBinaryExpr(SsaExpression left, Op op, SsaExpression right) {
        this.left = Objects.requireNonNull(left);
        this.op = Objects.requireNonNull(op);
        this.right = Objects.requireNonNull(right);
    }

    public SsaExpression getLeft() {
        return left;
    }

    public SsaExpression getRight() {
        return right;
    }

    public Op getOp() {
        return op;
    }

    @Override
    public List<SsaVariable> getUsedVariables() {
        List<SsaVariable> used = new ArrayList<>(left.getUsedVariables());
        used.addAll(right.getUsedVariables());
        return used;
    }

    @Override
    public SsaExpression replaceVariable(SsaVariable target, SsaExpression replacement) {
        SsaExpression newLeft = left.replaceVariable(target, replacement);
        SsaExpression newRight = right.replaceVariable(target, replacement);
        if (newLeft == left && newRight == right) {
            return this;
        }
        return new SsaBinaryExpr(newLeft, op, newRight);
    }

    @Override
    public String toString() {
        return "(" + left + " " + op.getSymbol() + " " + right + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SsaBinaryExpr that)) return false;
        return op == that.op && left.equals(that.left) && right.equals(that.right);
    }

    @Override
    public int hashCode() {
        return Objects.hash(left, op, right);
    }
}
