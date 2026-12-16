package org.javab.ssa.expr;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class SsaInvokeExpr extends SsaExpression {

    public enum InvokeKind {
        STATIC,
        VIRTUAL,
        SPECIAL
    }

    private final InvokeKind kind;
    private final String owner;
    private final String methodName;
    private final String descriptor;
    private final SsaExpression receiver; // null for STATIC
    private final List<SsaExpression> arguments;

    public SsaInvokeExpr(
            InvokeKind kind,
            String owner,
            String methodName,
            String descriptor,
            SsaExpression receiver,
            List<SsaExpression> arguments) {
        this.kind = Objects.requireNonNull(kind, "InvokeKind cannot be null");
        this.owner = Objects.requireNonNull(owner, "Owner cannot be null");
        this.methodName = Objects.requireNonNull(methodName, "Method name cannot be null");
        this.descriptor = Objects.requireNonNull(descriptor, "Descriptor cannot be null");
        if (kind != InvokeKind.STATIC && receiver == null) {
            throw new IllegalArgumentException("Non-static invoke requires a receiver");
        }
        if (kind == InvokeKind.STATIC && receiver != null) {
            throw new IllegalArgumentException("Static invoke must not have a receiver");
        }
        this.receiver = receiver;
        this.arguments = List.copyOf(Objects.requireNonNull(arguments, "Arguments cannot be null"));
    }

    public InvokeKind getKind() {
        return kind;
    }

    public String getOwner() {
        return owner;
    }

    public String getMethodName() {
        return methodName;
    }

    public String getDescriptor() {
        return descriptor;
    }

    public SsaExpression getReceiver() {
        return receiver;
    }

    public List<SsaExpression> getArguments() {
        return arguments;
    }

    @Override
    public boolean hasSideEffects() {
        return true;
    }

    @Override
    public List<SsaVariable> getUsedVariables() {
        List<SsaVariable> used = new ArrayList<>();
        if (receiver != null) {
            used.addAll(receiver.getUsedVariables());
        }
        for (SsaExpression arg : arguments) {
            used.addAll(arg.getUsedVariables());
        }
        return used;
    }

    @Override
    public SsaExpression replaceVariable(SsaVariable target, SsaExpression replacement) {
        SsaExpression newReceiver = receiver;
        boolean changed = false;
        if (receiver != null) {
            newReceiver = receiver.sameValueWith(target)
                    ? replacement
                    : receiver.replaceVariable(target, replacement);
            if (newReceiver != receiver) {
                changed = true;
            }
        }
        List<SsaExpression> newArgs = new ArrayList<>(arguments.size());
        for (SsaExpression arg : arguments) {
            SsaExpression newArg = arg.sameValueWith(target)
                    ? replacement
                    : arg.replaceVariable(target, replacement);
            if (newArg != arg) {
                changed = true;
            }
            newArgs.add(newArg);
        }
        if (!changed) {
            return this;
        }
        return new SsaInvokeExpr(kind, owner, methodName, descriptor, newReceiver, newArgs);
    }

    @Override
    public String toString() {
        String targetStr = receiver == null ? owner.replace('/', '.') : receiver.toString();
        String argsStr = arguments.stream()
                .map(SsaExpression::toString)
                .collect(Collectors.joining(", "));
        return targetStr + "." + methodName + "(" + argsStr + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SsaInvokeExpr that)) return false;
        return kind == that.kind
                && owner.equals(that.owner)
                && methodName.equals(that.methodName)
                && descriptor.equals(that.descriptor)
                && Objects.equals(receiver, that.receiver)
                && arguments.equals(that.arguments);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, owner, methodName, descriptor, receiver, arguments);
    }
}
