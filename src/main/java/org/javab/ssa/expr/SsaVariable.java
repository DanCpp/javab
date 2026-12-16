package org.javab.ssa.expr;

import java.util.List;
import java.util.Objects;

public class SsaVariable extends SsaExpression {
    private final String name;
    private final int version;

    public SsaVariable(String name, int version) {
        this.name = Objects.requireNonNull(name, "Variable name cannot be null");
        this.version = version;
    }

    public String getName() {
        return name;
    }

    public int getVersion() {
        return version;
    }

    @Override
    public List<SsaVariable> getUsedVariables() {
        return List.of(this);
    }

    @Override
    public SsaExpression replaceVariable(SsaVariable target, SsaExpression replacement) {
        return this.equals(target) ? replacement : this;
    }

    @Override
    public String toString() {
        return name + "_" + version;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SsaVariable that)) return false;
        return version == that.version && name.equals(that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, version);
    }
}
