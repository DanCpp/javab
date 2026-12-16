package org.javab.ssa.stmt;

import org.javab.ssa.SsaBasicBlock;
import org.javab.ssa.expr.SsaExpression;
import org.javab.ssa.expr.SsaVariable;

import java.util.List;
import java.util.Objects;

public class SsaBranchStatement extends SsaStatement {
  private SsaExpression condition;
  private SsaBasicBlock trueTarget;
  private SsaBasicBlock falseTarget;

  public SsaBranchStatement(SsaExpression condition, SsaBasicBlock trueTarget, SsaBasicBlock falseTarget) {
    this.condition = Objects.requireNonNull(condition, "Condition cannot be null");
    this.trueTarget = Objects.requireNonNull(trueTarget, "True target cannot be null");
    this.falseTarget = Objects.requireNonNull(falseTarget, "False target cannot be null");
  }

  public SsaExpression getCondition() {
    return condition;
  }

  public void setCondition(SsaExpression condition) {
    this.condition = Objects.requireNonNull(condition, "Condition cannot be null");
  }

  public SsaBasicBlock getTrueTarget() {
    return trueTarget;
  }

  public void setTrueTarget(SsaBasicBlock trueTarget) {
    this.trueTarget = Objects.requireNonNull(trueTarget, "True target cannot be null");
  }

  public SsaBasicBlock getFalseTarget() {
    return falseTarget;
  }

  public void setFalseTarget(SsaBasicBlock falseTarget) {
    this.falseTarget = Objects.requireNonNull(falseTarget, "False target cannot be null");
  }

  @Override
  public List<SsaVariable> getUsedVariables() {
    return condition.getUsedVariables();
  }

  @Override
  public void replaceUse(SsaVariable targetVar, SsaExpression replacement) {
    if (condition.sameValueWith(targetVar)) {
      this.condition = replacement;
    } else {
      this.condition = condition.replaceVariable(targetVar, replacement);
    }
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
    return "if (" + condition + ") goto " + trueTarget + " else goto " + falseTarget;
  }
}
