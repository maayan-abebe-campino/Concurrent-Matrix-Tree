package spl.lae;

import parser.*;
import memory.*;
import scheduling.*;

import java.util.List;

public class LinearAlgebraEngine {

    private SharedMatrix leftMatrix = new SharedMatrix();
    private SharedMatrix rightMatrix = new SharedMatrix();
    private TiredExecutor executor;

    public LinearAlgebraEngine(int numThreads) {
        this.executor = new TiredExecutor(numThreads);
    }

    public ComputationNode run(ComputationNode computationRoot) {
        // First ensure the tree is properly nested for binary operations
        computationRoot.associativeNesting();
        
        // Process tree until only one MATRIX node remains
        while (computationRoot.getNodeType() != ComputationNodeType.MATRIX) {
            // find a node that is not a MATRIX (operator with all MATRIX children)
            ComputationNode resolvable = computationRoot.findResolvable(); 
            
            if (resolvable == null) {
                throw new IllegalStateException("No resolvable node found in computation tree");
            }
            
            // Load matrices and compute the result
            loadAndCompute(resolvable);
            
            // The resolvable node is now resolved to a MATRIX
        }
        
        return computationRoot;
    }

    public void loadAndCompute(ComputationNode node) {
        // Load operand matrices from children
        List<ComputationNode> children = node.getChildren();
        ComputationNodeType nodeType = node.getNodeType();
        
        // Load left matrix (always exists)
        leftMatrix.loadRowMajor(children.get(0).getMatrix());
        
        // Load right matrix if binary operation
        if (nodeType == ComputationNodeType.ADD || nodeType == ComputationNodeType.MULTIPLY) {
            rightMatrix.loadRowMajor(children.get(1).getMatrix());
        }
        
        // Create tasks based on operation type
        List<Runnable> tasks;
        if (nodeType == ComputationNodeType.ADD) {
            tasks = createAddTasks();
        } else if (nodeType == ComputationNodeType.MULTIPLY) {
            tasks = createMultiplyTasks();
        } else if (nodeType == ComputationNodeType.NEGATE) {
            tasks = createNegateTasks();
        } else if (nodeType == ComputationNodeType.TRANSPOSE) {
            tasks = createTransposeTasks();
        } else {
            throw new IllegalStateException("Unknown operation type: " + nodeType);
        }
        
        // Submit all tasks and wait for completion using executor
        executor.submitAll(tasks);
        
        // Get result and resolve the node
        double[][] result = leftMatrix.readRowMajor();
        node.resolve(result);
    }

    public List<Runnable> createAddTasks() {
        // TODO: return tasks that perform row-wise addition
        return null;
    }

    public List<Runnable> createMultiplyTasks() {
        // TODO: return tasks that perform row × matrix multiplication
        return null;
    }

    // Tasks for negating each row of the left matrix
    public List<Runnable> createNegateTasks() {
        List<Runnable> tasks = new java.util.ArrayList<>();
        
        // Get number of rows to create tasks
        int numRows = leftMatrix.length();
        
        // Create a task for each row to negate
        for (int i = 0; i < numRows; i++) {
            final int rowIndex = i;
            tasks.add(() -> {
                SharedVector row = leftMatrix.get(rowIndex);
                row.negate();
            });
        }
        
        return tasks;
    }

    public List<Runnable> createTransposeTasks() {
        // TODO: return tasks that transpose rows
        return null;
    }

    public String getWorkerReport() {
        return executor.getWorkerReport();
    }
}
