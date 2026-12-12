package org.javab.ssa.stmt;

import org.javab.ssa.SsaBasicBlock;
import org.javab.ssa.expr.SsaExpression;
import org.javab.ssa.expr.SsaVariable;

import java.util.List;
import java.util.Objects;

public class SsaJumpStatement extends SsaStatement {
  private SsaBasicBlock target;

  public SsaJumpStatement(SsaBasicBlock target) {
    this.target = Objects.requireNonNull(target, "Jump target cannot be null");
  }

  public SsaBasicBlock getTarget() {
    return target;
  }

  public void setTarget(SsaBasicBlock target) {
    this.target = Objects.requireNonNull(target, "Jump target cannot be null");
  }

  @Override
  public List<SsaVariable> getUsedVariables() {
    return List.of();
  }

  @Override
  public void replaceUse(SsaVariable targetVar, SsaExpression replacement) {
  }

  @Override
  public boolean isTerminator() {
    return true;
  }

  @Override
  public boolean isJump() {
    return true;
  }

  @Override
  public String toString() {
    return "goto " + target;
  }
}
