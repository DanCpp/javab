package org.javab.ssa.expr;

import java.util.List;
import java.util.Objects;

public class SsaFieldAccessExpr extends SsaExpression {
    private final SsaExpression receiver; // null for static field access
    private final String owner;
    private final String fieldName;
    private final String descriptor;

    public SsaFieldAccessExpr(SsaExpression receiver, String owner, String fieldName, String descriptor) {
        this.receiver = receiver;
        this.owner = Objects.requireNonNull(owner, "Owner cannot be null");
        this.fieldName = Objects.requireNonNull(fieldName, "Field name cannot be null");
        this.descriptor = Objects.requireNonNull(descriptor, "Descriptor cannot be null");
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

    public boolean isStatic() {
        return receiver == null;
    }

    @Override
    public List<SsaVariable> getUsedVariables() {
        return receiver == null ? List.of() : receiver.getUsedVariables();
    }

    @Override
    public SsaExpression replaceVariable(SsaVariable target, SsaExpression replacement) {
        if (receiver == null) {
            return this;
        }
        SsaExpression newReceiver = receiver.sameValueWith(target)
                ? replacement
                : receiver.replaceVariable(target, replacement);
        if (newReceiver == receiver) {
            return this;
        }
        return new SsaFieldAccessExpr(newReceiver, owner, fieldName, descriptor);
    }

    @Override
    public String toString() {
        String targetStr = receiver == null ? owner.replace('/', '.') : receiver.toString();
        return targetStr + "." + fieldName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SsaFieldAccessExpr that)) return false;
        return Objects.equals(receiver, that.receiver)
                && owner.equals(that.owner)
                && fieldName.equals(that.fieldName)
                && descriptor.equals(that.descriptor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(receiver, owner, fieldName, descriptor);
    }
}
