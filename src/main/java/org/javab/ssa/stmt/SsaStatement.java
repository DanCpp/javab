package org.javab.ssa.stmt;

import org.javab.ssa.expr.SsaExpression;
import org.javab.ssa.expr.SsaVariable;

import java.util.List;
import java.util.Optional;

public abstract class SsaStatement {
    public Optional<SsaVariable> getDefinedVariable() {
        return Optional.empty();
    }

    public abstract List<SsaVariable> getUsedVariables();

    public abstract void replaceUse(SsaVariable target, SsaExpression replacement);

    public boolean isTerminator() {
        return false;
    }

    public boolean isJump() {
        return false;
    }

    public boolean hasSideEffects() {
        return false;
    }
}