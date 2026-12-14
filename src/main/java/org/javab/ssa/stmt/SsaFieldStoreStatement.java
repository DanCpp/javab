package org.javab.ssa.stmt;

import org.javab.ssa.expr.SsaExpression;
import org.javab.ssa.expr.SsaVariable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SsaFieldStoreStatement extends SsaStatement {
    private SsaExpression receiver; // null for putstatic
    private final String owner;
    private final String fieldName;
    private final String descriptor;
    private SsaExpression value;

    public SsaFieldStoreStatement(
            SsaExpression receiver,
            String owner,
            String fieldName,
            String descriptor,
            SsaExpression value) {
        this.receiver = receiver;
        this.owner = Objects.requireNonNull(owner, "Owner cannot be null");
        this.fieldName = Objects.requireNonNull(fieldName, "Field name cannot be null");
        this.descriptor = Objects.requireNonNull(descriptor, "Descriptor cannot be null");
        this.value = Objects.requireNonNull(value, "Value cannot be null");
    }

    public SsaExpression getReceiver() {
        return receiver;
    }

    public String getOwner() {
        return owner;
    }

    public String getFieldName() {
        return fieldName;
    }

    public String getDescriptor() {
        return descriptor;
    }

    public SsaExpression getValue() {
        return value;
    }

    public boolean isStatic() {
        return receiver == null;
    }

    @Override
    public List<SsaVariable> getUsedVariables() {
        List<SsaVariable> used = new ArrayList<>();
        if (receiver != null) {
            used.addAll(receiver.getUsedVariables());
        }
        used.addAll(value.getUsedVariables());
        return used;
    }

    @Override
    public void replaceUse(SsaVariable targetVar, SsaExpression replacement) {
        if (receiver != null) {
            if (receiver.sameValueWith(targetVar)) {
                this.receiver = replacement;
            } else {
                this.receiver = receiver.replaceVariable(targetVar, replacement);
            }
        }
        if (value.sameValueWith(targetVar)) {
            this.value = replacement;
        } else {
            this.value = value.replaceVariable(targetVar, replacement);
        }
    }

    @Override
    public boolean hasSideEffects() {
        return true;
    }

    @Override
    public String toString() {
        String targetStr = receiver == null ? owner.replace('/', '.') : receiver.toString();
        return targetStr + "." + fieldName + " = " + value;
    }
}
