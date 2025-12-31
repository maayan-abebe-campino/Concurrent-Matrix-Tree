package memory;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;


public class SharedVectorTest {
     @Test // Test for get method
    void get_returnsCorrectValue() {
        SharedVector v = new SharedVector(new double[]{1.0, 2.5, -3.0}, VectorOrientation.ROW_MAJOR);
        assertEquals(1.0, v.get(0), 1e-9);
        assertEquals(2.5, v.get(1), 1e-9);
        assertEquals(-3.0, v.get(2), 1e-9);
    }

    @Test // Test for length method
    void length_returnsArrayLength() {
        SharedVector v = new SharedVector(new double[]{1.0, 2.0, 3.0, 4.0}, VectorOrientation.ROW_MAJOR);
        assertEquals(4, v.length());
    }

    @Test // Test for getOrientation method
    void transpose_flipsOrientation() {
        SharedVector v = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);
        v.transpose();
        assertEquals(VectorOrientation.COLUMN_MAJOR, v.getOrientation());
        v.transpose();
        assertEquals(VectorOrientation.ROW_MAJOR, v.getOrientation());
    }

    @Test // Test for negate method
    void negate_changesSignInPlace() {
        SharedVector v = new SharedVector(new double[]{1.0, -2.0, 3.0}, VectorOrientation.ROW_MAJOR);
        v.negate();
        assertEquals(-1.0, v.get(0), 1e-9);
        assertEquals(2.0, v.get(1), 1e-9);
        assertEquals(-3.0, v.get(2), 1e-9);
    }

    @Test // Test for add method
    void add_addsInPlace() {
        SharedVector a = new SharedVector(new double[]{1.0, 2.0, 3.0}, VectorOrientation.ROW_MAJOR);
        SharedVector b = new SharedVector(new double[]{10.0, 20.0, 30.0}, VectorOrientation.ROW_MAJOR);
        a.add(b);
        assertEquals(11.0, a.get(0), 1e-9);
        assertEquals(22.0, a.get(1), 1e-9);
        assertEquals(33.0, a.get(2), 1e-9);
        // Ensure b was not modified
        assertEquals(10.0, b.get(0), 1e-9);
    }

    @Test // Test for add method- null exceptions
    void add_throwsOnNull() {
        SharedVector a = new SharedVector(new double[]{1.0}, VectorOrientation.ROW_MAJOR);
        assertThrows(IllegalArgumentException.class, () -> a.add(null));
    }

    @Test // Test for add method- Length exceptions
    void add_throwsOnDifferentLengths() {
        SharedVector a = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);
        SharedVector b = new SharedVector(new double[]{1.0}, VectorOrientation.ROW_MAJOR);
        assertThrows(IllegalArgumentException.class, () -> a.add(b));
    }

    @Test // Test for add method- Orientation exceptions
    void add_throwsOnDifferentOrientation() {
        SharedVector a = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);
        SharedVector b = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.COLUMN_MAJOR);
        assertThrows(IllegalArgumentException.class, () -> a.add(b));
    }

    @Test // Test for dot method
    void dot_rowDotColumn_returnsCorrectSum() {
        SharedVector row = new SharedVector(new double[]{1.0, 2.0, 3.0}, VectorOrientation.ROW_MAJOR);
        SharedVector col = new SharedVector(new double[]{10.0, 20.0, 30.0}, VectorOrientation.COLUMN_MAJOR);
        double res = row.dot(col);
        // 1*10 + 2*20 + 3*30 = 140
        assertEquals(140.0, res, 1e-9);
    }

    @Test // Test for dot method- null exception
    void dot_throwsOnWrongOrientation() {
        SharedVector a = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);
        SharedVector b = new SharedVector(new double[]{3.0, 4.0}, VectorOrientation.ROW_MAJOR); // not column
        assertThrows(IllegalArgumentException.class, () -> a.dot(b));
    }

    @Test // Test for dot method- length mismatch exception
    void dot_throwsOnDifferentLength() {
        SharedVector row = new SharedVector(new double[]{1.0, 2.0}, VectorOrientation.ROW_MAJOR);
        SharedVector col = new SharedVector(new double[]{3.0}, VectorOrientation.COLUMN_MAJOR);
        assertThrows(IllegalArgumentException.class, () -> row.dot(col));
    }

}
