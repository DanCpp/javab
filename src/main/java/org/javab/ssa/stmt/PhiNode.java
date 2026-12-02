package org.javab.ssa.stmt;

import org.javab.ssa.expr.SsaExpression;
import org.javab.ssa.expr.SsaVariable;

import java.util.List;

public class PhiNode extends SsaStatement {

    @Override
    public List<SsaVariable> getUsedVariables() {
        return List.of();
    }

    @Override
    public void replaceUse(SsaVariable target, SsaExpression replacement) {

    }
}