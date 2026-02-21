/**
 * Represents a shared vector that supports concurrent operations.
 * This class provides thread-safe access and modification of vector elements
 * and supports operations such as addition and negation.
 *
 * <p>Invariants:
 * - The vector is immutable in size after initialization.
 * - All read and write operations are thread-safe.
 *
 * <p>Implementation Details:
 * - The vector is backed by a double array.
 * - A ReadWriteLock is used to ensure thread safety for concurrent access.
 */
package memory;

import java.util.concurrent.locks.ReadWriteLock;

public class SharedVector {

    private double[] vector;
    private VectorOrientation orientation;
    private ReadWriteLock lock = new java.util.concurrent.locks.ReentrantReadWriteLock();

    public SharedVector(double[] vector, VectorOrientation orientation) {
        this.vector = vector.clone();
        this.orientation = orientation;
    }

    public double get(int index) {
        readLock();
        try {
            return vector[index];
        } finally {
            readUnlock();
        }
    }

    public int length() {
        readLock();
        try {
            return vector.length;
        } finally {
            readUnlock();
        }
    }

    public VectorOrientation getOrientation() {
  readLock();
        try {
            return orientation;
        } finally {
            readUnlock();
        }
    }

    public void writeLock() {
        lock.writeLock().lock();
    }

    public void writeUnlock() {
        lock.writeLock().unlock();
    }

    public void readLock() {
        lock.readLock().lock();
    }

    public void readUnlock() {
        lock.readLock().unlock();
    }

    public void transpose() {
    writeLock();
        try {
            if (orientation == VectorOrientation.ROW_MAJOR) {
                orientation = VectorOrientation.COLUMN_MAJOR;
            } else {
                orientation = VectorOrientation.ROW_MAJOR;
            }
        } finally {
            writeUnlock();
        }    }

    public void add(SharedVector other) {
        if (other == null) throw new IllegalArgumentException("other is null");
        if (this.length() != other.length()) {
            throw new IllegalArgumentException("Vector length mismatch");
        }
        if (this.orientation != other.orientation) {
            throw new IllegalArgumentException("Orientation mismatch");
        }
        int p1 = System.identityHashCode(this);
        int p2 = System.identityHashCode(other);
        if (p1 < p2) {
            this.writeLock();
            other.readLock();
            try {
                for (int i = 0; i < vector.length; i++) {
                    this.vector[i] += other.vector[i];
                }
            } finally {
                other.readUnlock();
                this.writeUnlock();
            }
        } else if (p1 > p2) {
            other.readLock();
            this.writeLock();
            try {
                for (int i = 0; i < vector.length; i++) {
                    this.vector[i] += other.vector[i];
                }
            } finally {
                this.writeUnlock();
                other.readUnlock();
            }
        } else {
            this.writeLock();
            try {
                for (int i = 0; i < vector.length; i++) {
                    this.vector[i] += other.vector[i];
                }
            } finally {
                this.writeUnlock();
            }
        }
    }

    public void negate() {
        writeLock();
        try {
            for (int i = 0; i < vector.length; i++) {
                vector[i] = -vector[i];
            }
        } finally {
            writeUnlock();
        }
    }

    public double dot(SharedVector other) {
        if (other == null) {
        throw new IllegalArgumentException("other is null");
    }

    if (this.orientation != VectorOrientation.ROW_MAJOR ||
        other.orientation != VectorOrientation.COLUMN_MAJOR) {
        throw new IllegalArgumentException("Dot product requires ROW · COLUMN");
    }

    if (this.length() != other.length()) {
        throw new IllegalArgumentException("Vector length mismatch");
    }

    // Same object: only one read lock is needed
    if (this == other) {
        this.readLock();
        try {
            double sum = 0.0;
            for (int i = 0; i < vector.length; i++) {
                sum += this.vector[i] * this.vector[i];
            }
            return sum;
        } finally {
            this.readUnlock();
        }
    }

    int p1 = System.identityHashCode(this);
    int p2 = System.identityHashCode(other);

    double sum = 0.0;

    if (p1 < p2) {
        this.readLock();
        other.readLock();
        try {
            for (int i = 0; i < vector.length; i++) {
                sum += this.vector[i] * other.vector[i];
            }
        } finally {
            other.readUnlock();
            this.readUnlock();
        }
    } else {
        // Covers both p1 > p2 and rare collision safely
        other.readLock();
        this.readLock();
        try {
            for (int i = 0; i < vector.length; i++) {
                sum += this.vector[i] * other.vector[i];
            }
        } finally {
            this.readUnlock();
            other.readUnlock();
        }
    }
    return sum;   
 }

    public void vecMatMul(SharedMatrix matrix) {
            if (matrix == null) {
        throw new IllegalArgumentException("matrix is null");
    }
    if (this.orientation != VectorOrientation.ROW_MAJOR) {
        throw new IllegalArgumentException("vecMatMul requires a ROW vector");
    }
    if (matrix.getOrientation() != VectorOrientation.COLUMN_MAJOR) {
        throw new IllegalArgumentException("vecMatMul expects COLUMN-major matrix");
    }

    int cols = matrix.length();
    int n = this.length();

    double[] resultMat = new double[cols];

    this.readLock();
    try {
        for (int j = 0; j < cols; j++) {
            SharedVector col = matrix.get(j);
            if (col == null) {
                throw new IllegalArgumentException("matrix column is null at index " + j);
            }
            if (col.getOrientation() != VectorOrientation.COLUMN_MAJOR) {
                throw new IllegalArgumentException("matrix contains non-COLUMN vector at index " + j);
            }
            if (col.length() != n) {
                throw new IllegalArgumentException("dimension mismatch at column " + j);
            }

            // Read lock on the column while reading it
            col.readLock();
            try {
                double sum = 0.0;
                for (int i = 0; i < n; i++) {
                    sum += this.vector[i] * col.vector[i];
                }
                resultMat[j] = sum;
            } finally {
                col.readUnlock();
            }
        }
    } finally {
        this.readUnlock();
    }

    // Write lock: in-place update 
    this.writeLock();
    try {
        this.vector = resultMat;
        this.orientation = VectorOrientation.ROW_MAJOR;
    } finally {
        this.writeUnlock();
    }
   
    }
}
