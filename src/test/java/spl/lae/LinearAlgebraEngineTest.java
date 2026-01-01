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
}
