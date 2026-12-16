package org.javab.ssa.expr;

import java.util.List;

public abstract class SsaExpression {

    public abstract List<SsaVariable> getUsedVariables();

    public abstract SsaExpression replaceVariable(SsaVariable target, SsaExpression replacement);

    public boolean sameValueWith(SsaExpression other) {
        return this.equals(other);
    }

    public boolean hasSideEffects() {
        return false;
    }

    @Override
    public abstract String toString();

    @Override
    public abstract boolean equals(Object o);

    @Override
    public abstract int hashCode();
}
