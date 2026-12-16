package org.javab.ssa;

import java.util.*;
import org.javab.ssa.expr.SsaVariable;
import org.javab.ssa.stmt.SsaStatement;

public class SsaGraph {
    private SsaBasicBlock entryBlock;
    private SsaVariable thisVariable;
    private final List<SsaBasicBlock> blocks = new ArrayList<>();
    private final List<SsaVariable> parameters = new ArrayList<>();
    private int nextBlockId = 0;

    public SsaGraph() {
    }

    public Optional<SsaVariable> getThisVariable() {
        return Optional.ofNullable(thisVariable);
    }

    public void setThisVariable(SsaVariable thisVariable) {
        this.thisVariable = thisVariable;
    }

    public void addParameter(SsaVariable param) {
        parameters.add(Objects.requireNonNull(param, "Parameter cannot be null"));
    }

    public List<SsaVariable> getParameters() {
        return Collections.unmodifiableList(parameters);
    }

    public SsaBasicBlock createBlock() {
        SsaBasicBlock block = new SsaBasicBlock(nextBlockId++);
        blocks.add(block);
        if (entryBlock == null) {
            entryBlock = block;
        }
        return block;
    }

    public SsaBasicBlock getEntryBlock() {
        return entryBlock;
    }

    public void setEntryBlock(SsaBasicBlock entryBlock) {
        if (!blocks.contains(entryBlock)) {
            throw new IllegalArgumentException("Entry block must belong to this graph");
        }
        this.entryBlock = entryBlock;
    }

    public List<SsaBasicBlock> getBlocks() {
        return Collections.unmodifiableList(blocks);
    }

    public Optional<SsaBasicBlock> getBlockById(int id) {
        return blocks.stream().filter(b -> b.getId() == id).findFirst();
    }

    public void addEdge(SsaBasicBlock from, SsaBasicBlock to) {
        if (!from.getSuccessors().contains(to)) {
            from.addSuccessor(to);
        }
        if (!to.getPredecessors().contains(from)) {
            to.addPredecessor(from);
        }
    }

    public void removeEdge(SsaBasicBlock from, SsaBasicBlock to) {
        from.removeSuccessor(to);
        to.removePredecessor(from);
    }

    public void removeBlock(SsaBasicBlock block) {
        if (block == entryBlock) {
            throw new IllegalStateException("Cannot remove entry block directly");
        }
        for (SsaBasicBlock pred : new ArrayList<>(block.getPredecessors())) {
            removeEdge(pred, block);
        }
        for (SsaBasicBlock succ : new ArrayList<>(block.getSuccessors())) {
            removeEdge(block, succ);
        }
        blocks.remove(block);
    }


    public List<SsaBasicBlock> getReversePostOrder() {
        if (entryBlock == null) {
            return Collections.emptyList();
        }
        List<SsaBasicBlock> postOrder = new ArrayList<>();
        Set<SsaBasicBlock> visited = new HashSet<>();
        dfsPostOrder(entryBlock, visited, postOrder);
        Collections.reverse(postOrder);
        return postOrder;
    }

    private void dfsPostOrder(SsaBasicBlock current, Set<SsaBasicBlock> visited, List<SsaBasicBlock> postOrder) {
        visited.add(current);
        for (SsaBasicBlock succ : current.getSuccessors()) {
            if (!visited.contains(succ)) {
                dfsPostOrder(succ, visited, postOrder);
            }
        }
        postOrder.add(current);
    }

    public String dump() {
        StringBuilder sb = new StringBuilder();
        for (SsaBasicBlock block : blocks) {
            sb.append(block.toString());
            if (block == entryBlock) {
                sb.append(" [ENTRY]");
            }
            sb.append(" (preds: ").append(formatBlockIds(block.getPredecessors()))
                    .append(", succs: ").append(formatBlockIds(block.getSuccessors()))
                    .append(")\n");

            for (var phi : block.getPhis()) {
                sb.append("  ").append(phi).append("\n");
            }
            for (var stmt : block.getStatements()) {
                sb.append("  ").append(stmt).append("\n");
            }
        }
        return sb.toString();
    }

    private String formatBlockIds(List<SsaBasicBlock> list) {
        return list.stream().map(b -> "#" + b.getId()).toList().toString();
    }

    private Set<SsaBasicBlock> getLoopBody(SsaBasicBlock header, SsaBasicBlock block) {
        Set<SsaBasicBlock> loopBody = new HashSet<>();
        loopBody.add(header);

        if (header.equals(block)) {
            return loopBody;
        }

        Deque<SsaBasicBlock> stack = new ArrayDeque<>();
        loopBody.add(block);
        stack.push(block);

        while (!stack.isEmpty()) {
            SsaBasicBlock curr = stack.pop();
            for (SsaBasicBlock pred : curr.getPredecessors()) {
                if (loopBody.add(pred)) { // если ещё не посещали
                    stack.push(pred);
                }
            }
        }

        return loopBody;
    }

    public Optional<SsaBasicBlock> findLoopExit(SsaBasicBlock header, Set<SsaBasicBlock> loopBody) {
        for (SsaBasicBlock succ : header.getSuccessors()) {
            if (!loopBody.contains(succ)) {
                return Optional.of(succ);
            }
        }
        return Optional.empty();
    }


    public Map<SsaBasicBlock, Set<SsaBasicBlock>> findLoops() {
        List<SsaBasicBlock> rpo = getReversePostOrder();
        Map<SsaBasicBlock, Integer> rpoIndex = new HashMap<>();
        for (int i = 0; i < rpo.size(); i++) {
            rpoIndex.put(rpo.get(i), i);
        }

        Map<SsaBasicBlock, Set<SsaBasicBlock>> loops = new HashMap<>();

        for (SsaBasicBlock block : rpo) {
            for (SsaBasicBlock succ : block.getSuccessors()) {
                if (rpoIndex.get(succ) > rpoIndex.get(block)) {
                    continue;
                }


                Set<SsaBasicBlock> loopBody = getLoopBody(succ, block);
                loops.computeIfAbsent(succ, k -> new HashSet<>()).addAll(loopBody);
            }
        }

        return loops;
    }
}