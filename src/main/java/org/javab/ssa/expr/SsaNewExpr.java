package org.javab.ssa.expr;

import java.util.List;
import java.util.Objects;

public class SsaNewExpr extends SsaExpression {
    private final String className;

    public SsaNewExpr(String className) {
        this.className = Objects.requireNonNull(className, "Class name cannot be null");
    }

    public String getClassName() {
        return className;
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
        return "new " + className.replace('/', '.');
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SsaNewExpr that)) return false;
        return className.equals(that.className);
    }

    @Override
    public int hashCode() {
        return className.hashCode();
    }
}
