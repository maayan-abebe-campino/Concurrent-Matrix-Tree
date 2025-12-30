package memory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

class SharedMatrixTest {

    @Test
    @DisplayName("Empty constructor - creates empty matrix")
    void testEmptyConstructor() {
        SharedMatrix matrix = new SharedMatrix();
        assertEquals(0, matrix.length());
        assertEquals(VectorOrientation.ROW_MAJOR, matrix.getOrientation());
    }

    @Test
    @DisplayName("Constructor with matrix - creates row-major matrix")
    void testConstructorWithMatrix() {
        double[][] data = {
            {1, 2, 3},
            {4, 5, 6}
        };
        
        SharedMatrix matrix = new SharedMatrix(data);
        
        assertEquals(2, matrix.length());
        assertEquals(VectorOrientation.ROW_MAJOR, matrix.getOrientation());
        
        // Verify data was stored correctly
        SharedVector row0 = matrix.get(0);
        assertEquals(3, row0.length());
        assertEquals(1.0, row0.get(0));
        assertEquals(2.0, row0.get(1));
        assertEquals(3.0, row0.get(2));
    }

    @Test
    @DisplayName("Constructor with null - creates empty matrix")
    void testConstructorWithNull() {
        SharedMatrix matrix = new SharedMatrix(null);
        assertEquals(0, matrix.length());
    }

    @Test
    @DisplayName("loadRowMajor - loads matrix as rows")
    void testLoadRowMajor() {
        double[][] data = {
            {1, 2},
            {3, 4},
            {5, 6}
        };
        
        SharedMatrix matrix = new SharedMatrix();
        matrix.loadRowMajor(data);
        
        assertEquals(3, matrix.length());
        assertEquals(VectorOrientation.ROW_MAJOR, matrix.getOrientation());
        
        // Verify each row was loaded correctly
        assertEquals(1.0, matrix.get(0).get(0));
        assertEquals(2.0, matrix.get(0).get(1));
        assertEquals(3.0, matrix.get(1).get(0));
        assertEquals(4.0, matrix.get(1).get(1));
    }

    @Test
    @DisplayName("loadColumnMajor - loads matrix as columns")
    void testLoadColumnMajor() {
        // Input: each array is a column
        double[][] data = {
            {1, 4},  // column 0
            {2, 5},  // column 1
            {3, 6}   // column 2
        };
        
        SharedMatrix matrix = new SharedMatrix();
        matrix.loadColumnMajor(data);
        
        assertEquals(3, matrix.length());
        assertEquals(VectorOrientation.COLUMN_MAJOR, matrix.getOrientation());
        
        // Verify each column was loaded correctly
        assertEquals(1.0, matrix.get(0).get(0));
        assertEquals(4.0, matrix.get(0).get(1));
        assertEquals(2.0, matrix.get(1).get(0));
        assertEquals(5.0, matrix.get(1).get(1));
    }

    @Test
    @DisplayName("readRowMajor - reading from row-major matrix")
    void testReadRowMajorFromRowMajor() {
        double[][] original = {
            {1, 2, 3},
            {4, 5, 6}
        };
        
        SharedMatrix matrix = new SharedMatrix(original);
        double[][] result = matrix.readRowMajor();
        
        // Verify result matches original
        assertEquals(2, result.length);
        assertEquals(3, result[0].length);
        
        assertArrayEquals(new double[]{1, 2, 3}, result[0]);
        assertArrayEquals(new double[]{4, 5, 6}, result[1]);
    }

    @Test
    @DisplayName("readRowMajor - reading from column-major matrix (with transpose)")
    void testReadRowMajorFromColumnMajor() {
        // Load as columns
        double[][] columns = {
            {1, 4},  // column 0
            {2, 5},  // column 1
            {3, 6}   // column 2
        };
        
        SharedMatrix matrix = new SharedMatrix();
        matrix.loadColumnMajor(columns);
        
        // Read as rows - should transpose
        double[][] result = matrix.readRowMajor();
        
        // Expected matrix:
        // 1  2  3
        // 4  5  6
        assertEquals(2, result.length);
        assertEquals(3, result[0].length);
        
        assertArrayEquals(new double[]{1, 2, 3}, result[0]);
        assertArrayEquals(new double[]{4, 5, 6}, result[1]);
    }

    @Test
    @DisplayName("readRowMajor - empty matrix")
    void testReadRowMajorEmpty() {
        SharedMatrix matrix = new SharedMatrix();
        double[][] result = matrix.readRowMajor();
        
        assertEquals(0, result.length);
    }

    @Test
    @DisplayName("get - access to single vector")
    void testGet() {
        double[][] data = {
            {1, 2, 3},
            {4, 5, 6}
        };
        
        SharedMatrix matrix = new SharedMatrix(data);
        
        SharedVector row0 = matrix.get(0);
        SharedVector row1 = matrix.get(1);
        
        assertNotNull(row0);
        assertNotNull(row1);
        assertEquals(1.0, row0.get(0));
        assertEquals(6.0, row1.get(2));
    }

    @Test
    @DisplayName("length - matrices of different sizes")
    void testLength() {
        SharedMatrix empty = new SharedMatrix();
        assertEquals(0, empty.length());
        
        SharedMatrix small = new SharedMatrix(new double[][]{{1, 2}});
        assertEquals(1, small.length());
        
        SharedMatrix large = new SharedMatrix(new double[][]{
            {1, 2}, {3, 4}, {5, 6}, {7, 8}, {9, 10}
        });
        assertEquals(5, large.length());
    }

    @Test
    @DisplayName("getOrientation - row-major")
    void testGetOrientationRowMajor() {
        SharedMatrix matrix = new SharedMatrix(new double[][]{{1, 2}});
        assertEquals(VectorOrientation.ROW_MAJOR, matrix.getOrientation());
    }

    @Test
    @DisplayName("getOrientation - column-major")
    void testGetOrientationColumnMajor() {
        SharedMatrix matrix = new SharedMatrix();
        matrix.loadColumnMajor(new double[][]{{1, 2}});
        assertEquals(VectorOrientation.COLUMN_MAJOR, matrix.getOrientation());
    }

    @Test
    @DisplayName("1x1 matrix")
    void testSingleElementMatrix() {
        double[][] data = {{42.0}};
        SharedMatrix matrix = new SharedMatrix(data);
        
        assertEquals(1, matrix.length());
        assertEquals(1, matrix.get(0).length());
        assertEquals(42.0, matrix.get(0).get(0));
        
        double[][] result = matrix.readRowMajor();
        assertEquals(1, result.length);
        assertEquals(1, result[0].length);
        assertEquals(42.0, result[0][0]);
    }

    @Test
    @DisplayName("Large matrix - basic performance test")
    void testLargeMatrix() {
        int size = 100;
        double[][] data = new double[size][size];
        
        // Fill matrix
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                data[i][j] = i * size + j;
            }
        }
        
        SharedMatrix matrix = new SharedMatrix(data);
        assertEquals(size, matrix.length());
        
        double[][] result = matrix.readRowMajor();
        assertEquals(size, result.length);
        assertEquals(size, result[0].length);
        
        // Verify some values
        assertEquals(0.0, result[0][0]);
        assertEquals(99.0, result[0][99]);
        assertEquals(9900.0, result[99][0]);
        assertEquals(9999.0, result[99][99]);
    }

    @Test
    @DisplayName("Switching between row and column major")
    void testSwitchingBetweenOrientations() {
        double[][] rowData = {{1, 2, 3}, {4, 5, 6}};
        double[][] colData = {{1, 4}, {2, 5}, {3, 6}};
        
        SharedMatrix matrix = new SharedMatrix();
        
        // Load as rows
        matrix.loadRowMajor(rowData);
        assertEquals(VectorOrientation.ROW_MAJOR, matrix.getOrientation());
        double[][] result1 = matrix.readRowMajor();
        assertArrayEquals(new double[]{1, 2, 3}, result1[0]);
        
        // Load as columns
        matrix.loadColumnMajor(colData);
        assertEquals(VectorOrientation.COLUMN_MAJOR, matrix.getOrientation());
        double[][] result2 = matrix.readRowMajor();
        assertArrayEquals(new double[]{1, 2, 3}, result2[0]);
        assertArrayEquals(new double[]{4, 5, 6}, result2[1]);
    }

    @Test
    @DisplayName("Matrix with negative and zero values")
    void testNegativeAndZeroValues() {
        double[][] data = {
            {-1, 0, 1},
            {-2.5, 0.0, 2.5}
        };
        
        SharedMatrix matrix = new SharedMatrix(data);
        double[][] result = matrix.readRowMajor();
        
        assertEquals(-1.0, result[0][0]);
        assertEquals(0.0, result[0][1]);
        assertEquals(1.0, result[0][2]);
        assertEquals(-2.5, result[1][0]);
        assertEquals(2.5, result[1][2]);
    }
}
