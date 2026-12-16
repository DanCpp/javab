package org.javab.ssa.stmt;

import org.javab.ssa.expr.SsaExpression;
import org.javab.ssa.expr.SsaVariable;

import java.util.List;
import java.util.Optional;

public class SsaReturnStatement extends SsaStatement {
  private SsaExpression value; // null = void return

  public SsaReturnStatement() {
    this.value = null;
  }

  public SsaReturnStatement(SsaExpression value) {
    this.value = value;
  }

  public Optional<SsaExpression> getValue() {
    return Optional.ofNullable(value);
  }

  public void setValue(SsaExpression value) {
    this.value = value;
  }

  @Override
  public List<SsaVariable> getUsedVariables() {
    return value == null ? List.of() : value.getUsedVariables();
  }

  @Override
  public void replaceUse(SsaVariable targetVar, SsaExpression replacement) {
    if (value == null) {
      return;
    }
    if (value.sameValueWith(targetVar)) {
      this.value = replacement;
    } else {
      this.value = value.replaceVariable(targetVar, replacement);
    }
  }

  @Override
  public boolean isTerminator() {
    return true;
  }

  @Override
  public String toString() {
    return value == null ? "return" : "return " + value;
  }
}
