/**
 * Represents a shared matrix that supports concurrent operations.
 * This class provides methods to load matrices in row-major or column-major order
 * and ensures thread safety for matrix operations.
 *
 * <p>Invariants:
 * - The matrix is always represented as an array of SharedVector objects.
 * - Each SharedVector maintains its own thread safety.
 *
 * <p>Implementation Details:
 * - The matrix is loaded using the `loadRowMajor` or `loadColumnMajor` methods.
 * - Internally, the matrix is stored as an array of vectors, where each vector
 *   represents a row or column depending on the orientation.
 */
package memory;

public class SharedMatrix {

    private volatile SharedVector[] vectors = {}; // underlying vectors

    public SharedMatrix() {
        this.vectors = new SharedVector[0];
    }

    public SharedMatrix(double[][] matrix) {
        // a new empty matrix
        if (matrix == null || matrix.length == 0) {
            this.vectors = new SharedVector[0];
            return;
        }
        
        // copy the input matrix as row-major
        this.vectors = new SharedVector[matrix.length];
        for (int i = 0; i < matrix.length; i++) {
            this.vectors[i] = new SharedVector(matrix[i], VectorOrientation.ROW_MAJOR);
        }
    }

    // Load a new matrix in row-major order
    public void loadRowMajor(double[][] matrix) {
        //a new empty matrix
        if (matrix == null || matrix.length == 0) {
            this.vectors = new SharedVector[0];
            return;
        }
        //make a copy of the input matrix as row-major
        SharedVector[] newVectors = new SharedVector[matrix.length];
        for (int i = 0; i < matrix.length; i++) {
                // matrix[i] represents row i
                newVectors[i] = new SharedVector(matrix[i], VectorOrientation.ROW_MAJOR);
        }
        this.vectors = newVectors;
    }

    // Load a new matrix in column-major order
    public void loadColumnMajor(double[][] matrix) {
        if (matrix == null || matrix.length == 0) {
            this.vectors = new SharedVector[0];
            return;
        }
        
        // make a copy of the input matrix as column-major
        SharedVector[] newVectors = new SharedVector[matrix.length];
        for (int i = 0; i < matrix.length; i++) {
            // matrix[i] represents column i
            newVectors[i] = new SharedVector(matrix[i], VectorOrientation.COLUMN_MAJOR);
        }
        this.vectors = newVectors;
    }

    // Read the matrix in row-major order
    public double[][] readRowMajor() {
        SharedVector[] vecs = this.vectors;
        // return empty matrix if there are no vectors
        if (vecs.length == 0) {
            return new double[0][0];
        }
        
        acquireAllVectorReadLocks(vecs);
        try {
            // Determine orientation based on the first vector
            VectorOrientation orientation = vecs[0].getOrientation();
            
            if (orientation == VectorOrientation.ROW_MAJOR) {
                // Already row-major: just read each row
                double[][] result = new double[vecs.length][];
                for (int i = 0; i < vecs.length; i++) {
                    int len = vecs[i].length();
                    result[i] = new double[len];
                    for (int j = 0; j < len; j++) {
                        result[i][j] = vecs[i].get(j);
                    }
                }
                return result;
            } else {
                // Column-major: need to transpose
                int numCols = vecs.length;
                int numRows = vecs[0].length();
                double[][] result = new double[numRows][numCols];
                
                for (int j = 0; j < numCols; j++) {
                    for (int i = 0; i < numRows; i++) {
                        result[i][j] = vecs[j].get(i);
                    }
                }
                return result;
            }
        } finally {
            releaseAllVectorReadLocks(vecs);
        }
    }

    public SharedVector get(int index) {
        return vectors[index];
    }

    public int length() {
        return vectors.length;
    }

    public VectorOrientation getOrientation() {
        if (vectors.length == 0) {
            return VectorOrientation.ROW_MAJOR; // default for empty matrix
        }
        //determine orientation based on the first vector
        return vectors[0].getOrientation();
    }

    private void acquireAllVectorReadLocks(SharedVector[] vecs) {
        for (SharedVector vec : vecs) {
            vec.readLock();
        }
    }

    private void releaseAllVectorReadLocks(SharedVector[] vecs) {
        for (int i = vecs.length - 1; i >= 0; i--) {
            vecs[i].readUnlock();
        }
    }

    private void acquireAllVectorWriteLocks(SharedVector[] vecs) {
        for (SharedVector vec : vecs) {
            vec.writeLock();
        }
    }

    private void releaseAllVectorWriteLocks(SharedVector[] vecs) {
        for (int i = vecs.length - 1; i >= 0; i--) {
            vecs[i].writeUnlock();
        }
    }
}
