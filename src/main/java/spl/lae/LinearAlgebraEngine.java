/**
 * Core engine for performing linear algebra computations.
 * This class processes computation trees and executes matrix operations using a thread pool.
 *
 * <p>Invariants:
 * - The computation tree must be properly nested before execution.
 * - The executor is properly shut down after computations.
 *
 * <p>Implementation Details:
 * - Uses a TiredExecutor to manage task execution.
 * - Resolves computation nodes by performing matrix operations in parallel.
 */
package spl.lae;

import parser.*;
import memory.*;
import scheduling.*;

import java.util.ArrayList;
import java.util.List;

public class LinearAlgebraEngine {

    private SharedMatrix leftMatrix = new SharedMatrix();
    private SharedMatrix rightMatrix = new SharedMatrix();
    private TiredExecutor executor;

    public LinearAlgebraEngine(int numThreads) {
        this.executor = new TiredExecutor(numThreads);
    }

    public ComputationNode run(ComputationNode computationRoot) {
        try {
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
        } finally {
            try {
                executor.shutdown();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }   
     }


    public void loadAndCompute(ComputationNode node) {
        // Validity checks
        int numOfChildren = node.getChildren().size();
        if (node.getNodeType() == ComputationNodeType.ADD || node.getNodeType() == ComputationNodeType.MULTIPLY) {
            if (numOfChildren < 2) {
                throw new IllegalArgumentException("Illegal operation: Binary operation expects at least two operands");
            }
        } else if (node.getNodeType() == ComputationNodeType.NEGATE || node.getNodeType() == ComputationNodeType.TRANSPOSE) {
            if (numOfChildren != 1) {
                throw new IllegalArgumentException("Illegal operation: Unary operation expects exactly one operand");
            }
        }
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
            throw new IllegalStateException("Illegal operation: Unknown operation type: " + nodeType);
        }
        
        // Submit all tasks and wait for completion using executor
        executor.submitAll(tasks);
        
        // Get result and resolve the node
        double[][] result = leftMatrix.readRowMajor();
        node.resolve(result);
    }

    public List<Runnable> createAddTasks() {       
    List<Runnable> tasks = new ArrayList<>();
    int rowsA = leftMatrix.length();
    int rowsB = rightMatrix.length();
    if (rowsA != rowsB) {
        throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
    }
    if (rowsA == 0) return tasks;

    int colsA = leftMatrix.get(0).length();
    int colsB = rightMatrix.get(0).length();
    if (colsA != colsB) {
        throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
    }

    for (int i = 0; i < rowsA; i++) {
        final int rowIndex = i;
        tasks.add(() -> {
            SharedVector aRow = leftMatrix.get(rowIndex);
            SharedVector bRow = rightMatrix.get(rowIndex);
            aRow.add(bRow); // in-place into left
        });
    }
    return tasks;
    }

    public List<Runnable> createMultiplyTasks() {
    List<Runnable> tasks = new ArrayList<>();
    int rowsA = leftMatrix.length();
    int rowsB = rightMatrix.length();
    if (rowsA == 0 || rowsB == 0) return tasks;
    int colsA = leftMatrix.get(0).length();
    int colsB = rightMatrix.get(0).length();
    // A is rowsA x colsA, B is rowsB x colsB
    if (colsA != rowsB) {
        throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
    }

    // Convert B from row-major to column-major using transpose into a temporary matrix
    double[][] bRowMajor = rightMatrix.readRowMajor();      // rowsB x colsB
    double[][] bColMajorAsRows = new double[colsB][rowsB];  // each "row" is a column of original B

    for (int i = 0; i < rowsB; i++) {
        for (int j = 0; j < colsB; j++) {
            bColMajorAsRows[j][i] = bRowMajor[i][j];
        }
    }

    // Load B as column-major (each vector is a column)
    rightMatrix.loadColumnMajor(bColMajorAsRows);

    // Now each row of A can do row.vecMatMul(B)
    for (int i = 0; i < rowsA; i++) {
        final int rowIndex = i; // Capture the current loop index in a final variable so each task uses a stable value
        tasks.add(() -> {
            SharedVector row = leftMatrix.get(rowIndex); // ROW_MAJOR
            row.vecMatMul(rightMatrix);                  // in-place result row of length colsB
        });
    }
    return tasks;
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
        if (leftMatrix == null) 
            throw new NullPointerException("leftMatrix is null");
        List<Runnable> tasks = new ArrayList<>(); 
        int rows = leftMatrix.length();
        if (rows == 0) return tasks;
        for (int i = 0; i < rows; i++) {
            final int rowIndex = i;
            tasks.add(() -> {
                SharedVector row = leftMatrix.get(rowIndex);
                row.transpose();
        });
    }
    return tasks;
    }

    public String getWorkerReport() {
        return executor.getWorkerReport();
    }
}
