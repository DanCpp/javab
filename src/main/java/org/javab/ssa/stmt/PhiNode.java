package org.javab.ssa.stmt;

import org.javab.ssa.SsaBasicBlock;
import org.javab.ssa.expr.SsaExpression;
import org.javab.ssa.expr.SsaVariable;

import java.util.*;
import java.util.stream.Collectors;

public class PhiNode extends SsaStatement {
    private final SsaVariable target;
    private final Map<SsaBasicBlock, SsaExpression> operands = new LinkedHashMap<>();

    public PhiNode(SsaVariable target) {
        this.target = Objects.requireNonNull(target, "Phi target cannot be null");
    }

    public SsaVariable getTarget() {
        return target;
    }

    public void addOperand(SsaBasicBlock pred, SsaExpression value) {
        operands.put(pred, value);
    }

    public void removeOperand(SsaBasicBlock pred) {
        operands.remove(pred);
    }

    public Map<SsaBasicBlock, SsaExpression> getOperands() {
        return Collections.unmodifiableMap(operands);
    }

    @Override
    public Optional<SsaVariable> getDefinedVariable() {
        return Optional.of(target);
    }

    @Override
    public List<SsaVariable> getUsedVariables() {
        List<SsaVariable> used = new ArrayList<>();
        for (SsaExpression expr : operands.values()) {
            used.addAll(expr.getUsedVariables());
        }
        return used;
    }

    @Override
    public void replaceUse(SsaVariable targetVar, SsaExpression replacement) {
        for (Map.Entry<SsaBasicBlock, SsaExpression> entry : operands.entrySet()) {
            SsaExpression val = entry.getValue();
            if (val.sameValueWith(targetVar)) {
                entry.setValue(replacement);
            } else {
                entry.setValue(val.replaceVariable(targetVar, replacement));
            }
        }
    }

    @Override
    public String toString() {
        String args = operands.entrySet().stream()
                .map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining(", "));
        return target + " = phi(" + args + ")";
    }
}
