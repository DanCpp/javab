package org.javab.ast;

public abstract class AstNode {
    public abstract void accept(AstVisitor visitor);
}