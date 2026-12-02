package org.javab.ssa;

import org.javab.ssa.stmt.PhiNode;
import org.javab.ssa.stmt.SsaStatement;

import java.util.*;

public class SsaBasicBlock {
    private final int id;
    private final List<SsaBasicBlock> predecessors = new ArrayList<>();
    private final List<SsaBasicBlock> successors = new ArrayList<>();

    private final List<PhiNode> phis = new ArrayList<>();
    private final List<SsaStatement> statements = new ArrayList<>();

    SsaBasicBlock(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }


    public List<SsaBasicBlock> getPredecessors() {
        return Collections.unmodifiableList(predecessors);
    }

    public List<SsaBasicBlock> getSuccessors() {
        return Collections.unmodifiableList(successors);
    }

    void addPredecessor(SsaBasicBlock block) {
        predecessors.add(block);
    }

    void removePredecessor(SsaBasicBlock block) {
        predecessors.remove(block);
    }

    void addSuccessor(SsaBasicBlock block) {
        successors.add(block);
    }

    void removeSuccessor(SsaBasicBlock block) {
        successors.remove(block);
    }


    public List<PhiNode> getPhis() {
        return Collections.unmodifiableList(phis);
    }

    public void addPhi(PhiNode phi) {
        phis.add(phi);
    }

    public void removePhi(PhiNode phi) {
        phis.remove(phi);
    }


    public List<SsaStatement> getStatements() {
        return Collections.unmodifiableList(statements);
    }

    public void addStatement(SsaStatement stmt) {
        statements.add(stmt);
    }

    public void addStatement(int index, SsaStatement stmt) {
        statements.add(index, stmt);
    }

    public void insertBeforeTerminator(SsaStatement stmt) {
        if (!statements.isEmpty() && getTerminator().map(SsaStatement::isTerminator).orElse(false)) {
            statements.add(statements.size() - 1, stmt);
        } else {
            statements.add(stmt);
        }
    }

    public void removeStatement(SsaStatement stmt) {
        statements.remove(stmt);
    }

    public void replaceStatement(SsaStatement oldStmt, SsaStatement newStmt) {
        int idx = statements.indexOf(oldStmt);
        if (idx == -1) {
            throw new IllegalArgumentException("Statement does not belong to block #" + id);
        }
        statements.set(idx, newStmt);
    }

    public Optional<SsaStatement> getTerminator() {
        if (statements.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(statements.get(statements.size() - 1));
    }

    public boolean isEmptyJumpBlock() {
        if (!phis.isEmpty()) {
            return false;
        }
        if (statements.isEmpty()) {
            return true;
        }
        return statements.size() == 1 && statements.get(0).isJump();
    }

    @Override
    public String toString() {
        return "Block#" + id;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SsaBasicBlock that)) return false;
        return id == that.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}