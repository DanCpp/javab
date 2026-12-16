package org.javab.ssa.expr;

import java.util.List;
import java.util.Objects;

public class SsaConstant extends SsaExpression {
    private final Object value;

    public SsaConstant(Object value) {
        this.value = value;
    }

    public Object getValue() {
        return value;
    }

    @Override
    public List<SsaVariable> getUsedVariables() {
        return List.of();
    }

    @Override
    public SsaExpression replaceVariable(SsaVariable target, SsaExpression replacement) {
        return this;
    }

    @Override
    public String toString() {
        if (value instanceof String s) {
            return "\"" + s + "\"";
        }
        return String.valueOf(value);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SsaConstant that)) return false;
        return Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }
}
