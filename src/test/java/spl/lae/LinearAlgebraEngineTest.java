package spl.lae;

import memory.SharedMatrix;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class LinearAlgebraEngineTest {

    // ---------- Reflection helpers ----------
    private static SharedMatrix getMatrixField(LinearAlgebraEngine lae, String fieldName) {
        try {
            Field f = LinearAlgebraEngine.class.getDeclaredField(fieldName);
            f.setAccessible(true);
            return (SharedMatrix) f.get(lae);
        } catch (Exception e) {
            throw new RuntimeException("Failed to access field: " + fieldName, e);
        }
    }

    private static void loadLeft(LinearAlgebraEngine lae, double[][] a) {
        getMatrixField(lae, "leftMatrix").loadRowMajor(a);
    }

    private static void loadRight(LinearAlgebraEngine lae, double[][] b) {
        getMatrixField(lae, "rightMatrix").loadRowMajor(b);
    }

    private static double[][] readLeft(LinearAlgebraEngine lae) {
        return getMatrixField(lae, "leftMatrix").readRowMajor();
    }

    private static void runAll(List<Runnable> tasks) {
        for (Runnable r : tasks) {
            r.run(); // run sequentially (deterministic)
        }
    }

    // ---------- ADD ----------
    @Test
    void add_twoMatrices_sameSize_producesCorrectSum() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        double[][] A = {
                {1, 2, 3},
                {4, 5, 6}
        };
        double[][] B = {
                {10, 20, 30},
                {40, 50, 60}
        };

        loadLeft(lae, A);
        loadRight(lae, B);

        runAll(lae.createAddTasks());

        double[][] out = readLeft(lae);
        assertArrayEquals(new double[]{11, 22, 33}, out[0], 1e-9);
        assertArrayEquals(new double[]{44, 55, 66}, out[1], 1e-9);
    }

    @Test
    void add_dimensionMismatch_throwsException() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        double[][] A = {{1, 2}};
        double[][] B = {{1, 2}, {3, 4}}; // different number of rows

        loadLeft(lae, A);
        loadRight(lae, B);

        assertThrows(IllegalArgumentException.class, lae::createAddTasks);
    }

    // ---------- MULTIPLY ----------
    @Test
    void multiply_rectangularMatrices_producesCorrectResultAndShape() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        // A: 2x3
        double[][] A = {
                {1, 2, 3},
                {4, 5, 6}
        };

        // B: 3x2
        double[][] B = {
                {7, 8},
                {9, 10},
                {11, 12}
        };

        // Expected: 2x2
        // [ 1*7+2*9+3*11 , 1*8+2*10+3*12 ] = [ 58, 64 ]
        // [ 4*7+5*9+6*11 , 4*8+5*10+6*12 ] = [ 139, 154 ]
        loadLeft(lae, A);
        loadRight(lae, B);

        runAll(lae.createMultiplyTasks());

        double[][] out = readLeft(lae);
        assertEquals(2, out.length);
        assertEquals(2, out[0].length);

        assertArrayEquals(new double[]{58, 64}, out[0], 1e-9);
        assertArrayEquals(new double[]{139, 154}, out[1], 1e-9);
    }

    @Test
    void multiply_dimensionMismatch_throwsException() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        // A: 2x2
        double[][] A = {
                {1, 2},
                {3, 4}
        };

        // B: 3x1 (rows(B)=3) -> mismatch with cols(A)=2
        double[][] B = {
                {1},
                {2},
                {3}
        };

        loadLeft(lae, A);
        loadRight(lae, B);

        assertThrows(IllegalArgumentException.class, lae::createMultiplyTasks);
    }

    // ---------- TRANSPOSE ----------
    @Test
    void transpose_rectangularMatrix_producesCorrectTranspose() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        // 2x3
        double[][] A = {
                {1, 2, 3},
                {4, 5, 6}
        };

        // Expected 3x2
        double[][] expected = {
                {1, 4},
                {2, 5},
                {3, 6}
        };

        loadLeft(lae, A);

        runAll(lae.createTransposeTasks());

        double[][] out = readLeft(lae);
        assertEquals(3, out.length);
        assertEquals(2, out[0].length);

        assertArrayEquals(expected[0], out[0], 1e-9);
        assertArrayEquals(expected[1], out[1], 1e-9);
        assertArrayEquals(expected[2], out[2], 1e-9);
    }

    @Test
    void transpose_emptyMatrix_staysEmpty() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        double[][] empty = new double[0][0];
        loadLeft(lae, empty);

        runAll(lae.createTransposeTasks());

        double[][] out = readLeft(lae);
        assertEquals(0, out.length);
    }

    // ---------- NEGATE ----------
    @Test
    void negate_mixedValues_producesCorrectNegation() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        double[][] A = {
                {1, -2, 0},
                {10.5, -0.5, 0}
        };
        // Expected: signs flipped. 0 stays 0 (or -0.0, which is equal)
        double[][] expected = {
                {-1, 2, 0},
                {-10.5, 0.5, 0}
        };

        loadLeft(lae, A);

        runAll(lae.createNegateTasks());

        double[][] out = readLeft(lae);
        assertArrayEquals(expected[0], out[0], 1e-9);
        assertArrayEquals(expected[1], out[1], 1e-9);
    }

    // ---------- ADD (Edge Cases) ----------
    @Test
    void add_columnMismatch_throwsException() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        // Rows match (1 row each), but columns differ (2 vs 3)
        double[][] A = {{1, 2}};
        double[][] B = {{1, 2, 3}};

        loadLeft(lae, A);
        loadRight(lae, B);

        // This checks the second validation inside createAddTasks
        assertThrows(IllegalArgumentException.class, lae::createAddTasks);
    }

    @Test
    void add_zeroMatrix_resultsInIdentity() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        double[][] A = {{5, 5}, {2, 2}};
        double[][] B = {{0, 0}, {0, 0}};

        loadLeft(lae, A);
        loadRight(lae, B);

        runAll(lae.createAddTasks());

        double[][] out = readLeft(lae);
        assertArrayEquals(A[0], out[0], 1e-9);
        assertArrayEquals(A[1], out[1], 1e-9);
    }

    // ---------- MULTIPLY (Edge Cases) ----------
    @Test
    void multiply_byIdentityMatrix_returnsOriginal() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        // Matrix A (2x2)
        double[][] A = {
                {1, 2},
                {3, 4}
        };
        // Identity Matrix I (2x2)
        double[][] I = {
                {1, 0},
                {0, 1}
        };

        loadLeft(lae, A);
        loadRight(lae, I);

        runAll(lae.createMultiplyTasks());

        double[][] out = readLeft(lae);
        assertArrayEquals(A[0], out[0], 1e-9);
        assertArrayEquals(A[1], out[1], 1e-9);
    }

    @Test
    void multiply_vectors_dotProduct() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        // Row vector (1x3)
        double[][] A = {{1, 2, 3}};

        // Column vector (3x1)
        double[][] B = {
                {4},
                {5},
                {6}
        };

        // Result should be (1*4 + 2*5 + 3*6) = 4 + 10 + 18 = 32
        // Result dimensions: 1x1
        loadLeft(lae, A);
        loadRight(lae, B);

        runAll(lae.createMultiplyTasks());

        double[][] out = readLeft(lae);
        assertEquals(1, out.length);
        assertEquals(1, out[0].length);
        assertEquals(32.0, out[0][0], 1e-9);
    }

    @Test
    void multiply_singletMatrices_1x1() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        double[][] A = {{2.0}};
        double[][] B = {{3.0}};

        loadLeft(lae, A);
        loadRight(lae, B);

        runAll(lae.createMultiplyTasks());

        double[][] out = readLeft(lae);
        assertEquals(6.0, out[0][0], 1e-9);
    }

    // ---------- TRANSPOSE (Edge Cases) ----------
    @Test
    void transpose_rowVectorToColumnVector() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        // 1x3 Row Vector
        double[][] A = {{1, 2, 3}};

        loadLeft(lae, A);

        runAll(lae.createTransposeTasks());

        double[][] out = readLeft(lae);

        // Expect 3x1 Column Vector
        assertEquals(3, out.length);
        assertEquals(1, out[0].length);

        assertEquals(1.0, out[0][0], 1e-9);
        assertEquals(2.0, out[1][0], 1e-9);
        assertEquals(3.0, out[2][0], 1e-9);
    }

    @Test
    void transpose_1x1_staysSame() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(2);

        double[][] A = {{99.9}};
        loadLeft(lae, A);

        runAll(lae.createTransposeTasks());

        double[][] out = readLeft(lae);
        assertEquals(1, out.length);
        assertEquals(1, out[0].length);
        assertEquals(99.9, out[0][0], 1e-9);
    }
}
