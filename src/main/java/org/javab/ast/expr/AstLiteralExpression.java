package org.javab.ast.expr;

import org.javab.ast.AstVisitor;

public class AstLiteralExpression extends AstExpression {
    private final Object value;

    public AstLiteralExpression(Object value) {
        if (value != null
                && !(value instanceof String
                || value instanceof Character
                || value instanceof Boolean
                || value instanceof Byte
                || value instanceof Short
                || value instanceof Integer
                || value instanceof Long
                || value instanceof Float
                || value instanceof Double)) {
            throw new IllegalArgumentException("Unsupported Java literal type: " + value.getClass().getName());
        }
        if ((value instanceof Float floatValue && !Float.isFinite(floatValue))
                || (value instanceof Double doubleValue && !Double.isFinite(doubleValue))) {
            throw new IllegalArgumentException("Floating-point literal must be finite");
        }
        this.value = value;
    }

    public Object getValue() {
        return value;
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visit(this);
    }
}
