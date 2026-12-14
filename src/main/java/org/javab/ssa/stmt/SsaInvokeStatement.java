package org.javab.ssa.stmt;

import org.javab.ssa.expr.SsaExpression;
import org.javab.ssa.expr.SsaInvokeExpr;
import org.javab.ssa.expr.SsaVariable;

import java.util.List;
import java.util.Objects;

public class SsaInvokeStatement extends SsaStatement {
    private SsaInvokeExpr invoke;

    public SsaInvokeStatement(SsaInvokeExpr invoke) {
        this.invoke = Objects.requireNonNull(invoke, "Invoke expression cannot be null");
    }

    public SsaInvokeExpr getInvoke() {
        return invoke;
    }

    public void setInvoke(SsaInvokeExpr invoke) {
        this.invoke = Objects.requireNonNull(invoke, "Invoke expression cannot be null");
    }

    @Override
    public List<SsaVariable> getUsedVariables() {
        return invoke.getUsedVariables();
    }

    @Override
    public void replaceUse(SsaVariable targetVar, SsaExpression replacement) {
        SsaExpression updated = invoke.replaceVariable(targetVar, replacement);
        if (updated instanceof SsaInvokeExpr updatedInvoke) {
            this.invoke = updatedInvoke;
        }
    }

    @Override
    public boolean hasSideEffects() {
        return true;
    }

    @Override
    public String toString() {
        return invoke.toString();
    }
}
