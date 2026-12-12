package org.javab.ssa.expr;

import java.util.List;
import java.util.Objects;

public class SsaUnaryExpr extends SsaExpression {

  public enum Op {
    NEG("-"),
    NOT("!"),
    BIT_NOT("~");

    private final String symbol;

    Op(String symbol) {
      this.symbol = symbol;
    }

    public String getSymbol() {
      return symbol;
    }
  }

  private final Op op;
  private final SsaExpression operand;

  public SsaUnaryExpr(Op op, SsaExpression operand) {
    this.op = Objects.requireNonNull(op, "Unary operator cannot be null");
    this.operand = Objects.requireNonNull(operand, "Operand cannot be null");
  }

  public Op getOp() {
    return op;
  }

  public SsaExpression getOperand() {
    return operand;
  }

  @Override
  public List<SsaVariable> getUsedVariables() {
    return operand.getUsedVariables();
  }

  @Override
  public SsaExpression replaceVariable(SsaVariable target, SsaExpression replacement) {
    SsaExpression newOperand = operand.replaceVariable(target, replacement);
    if (newOperand == operand) {
      return this;
    }
    return new SsaUnaryExpr(op, newOperand);
  }

  @Override
  public String toString() {
    return op.getSymbol() + operand;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof SsaUnaryExpr that)) return false;
    return op == that.op && operand.equals(that.operand);
  }

  @Override
  public int hashCode() {
    return Objects.hash(op, operand);
  }
}
