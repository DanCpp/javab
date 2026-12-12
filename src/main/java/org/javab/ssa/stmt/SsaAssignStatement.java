package org.javab.ssa.stmt;

import org.javab.ssa.expr.SsaExpression;
import org.javab.ssa.expr.SsaVariable;

import java.util.List;
import java.util.Optional;

public class SsaAssignStatement extends SsaStatement {
    private SsaVariable target;
    private SsaExpression value;

    public SsaAssignStatement(SsaVariable target, SsaExpression value) {
        this.target = target;
        this.value = value;
    }

    public SsaVariable getTarget() {
        return target;
    }

    public SsaExpression getValue() {
        return value;
    }

    public void setValue(SsaExpression value) {
        this.value = value;
    }

    @Override
    public Optional<SsaVariable> getDefinedVariable() {
        return Optional.of(target);
    }

    @Override
    public List<SsaVariable> getUsedVariables() {
        return value.getUsedVariables();
    }

    @Override
    public void replaceUse(SsaVariable targetVar, SsaExpression replacement) {
        if (value.sameValueWith(targetVar)) {
            this.value = replacement;
        } else {
            this.value = value.replaceVariable(targetVar, replacement);
        }
    }

    @Override
    public boolean hasSideEffects() {
        return value.hasSideEffects();
    }

    @Override
    public String toString() {
        return target + " = " + value;
    }
}