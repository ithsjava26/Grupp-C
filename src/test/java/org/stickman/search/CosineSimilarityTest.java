package org.stickman.search;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests mathematical correctness and input validation
 * of cosine similarity calculations.
 */
class CosineSimilarityTest {

    // Tolerance for floating-point rounding differences
    private static final double DELTA = 0.000001;

    // Verify that identical vectors have maximum similarity
    @Test
    void identicalVectorsReturnOne() {
        float[] a = {1.0f, 2.0f, 3.0f};
        float[] b = {1.0f, 2.0f, 3.0f};

        assertEquals(1.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify that perpendicular vectors have no similarity
    @Test
    void orthogonalVectorsReturnZero() {
        float[] a = {1.0f, 0.0f};
        float[] b = {0.0f, 1.0f};

        assertEquals(0.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify that vectors pointing in opposite directions return -1
    @Test
    void oppositeVectorsReturnNegativeOne() {
        float[] a = {1.0f, 2.0f, 3.0f};
        float[] b = {-1.0f, -2.0f, -3.0f};

        assertEquals(-1.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify that vector magnitude does not affect directional similarity
    @Test
    void scaledVectorsReturnOne() {
        float[] a = {1.0f, 2.0f, 3.0f};
        float[] b = {2.0f, 4.0f, 6.0f};

        assertEquals(1.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify a calculation against a known mathematical result
    @Test
    void partiallySimilarVectorsReturnExpectedScore() {
        float[] a = {1.0f, 2.0f, 3.0f};
        float[] b = {4.0f, 5.0f, 6.0f};

        assertEquals(0.974631846, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify that partially opposing vectors produce a negative score
    @Test
    void partiallyOpposingVectorsReturnNegativeScore() {
        float[] a = {1.0f, 0.0f};
        float[] b = {-1.0f, 1.0f};

        assertEquals(-0.707106781, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify that argument order does not affect similarity
    @Test
    void similarityIsSymmetric() {
        float[] a = {1.0f, 2.0f, 3.0f};
        float[] b = {4.0f, 5.0f, 6.0f};

        assertEquals(
                CosineSimilarity.calculate(a, b),
                CosineSimilarity.calculate(b, a),
                DELTA
        );
    }

    // Verify support for single-dimensional vectors
    @Test
    void singleDimensionVectorsAreSupported() {
        float[] a = {2.0f};
        float[] b = {5.0f};

        assertEquals(1.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Reject a null first vector
    @Test
    void rejectsNullFirstVector() {
        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(null, new float[]{1.0f}));
    }

    // Reject a null second vector
    @Test
    void rejectsNullSecondVector() {
        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(new float[]{1.0f}, null));
    }

    // Reject empty vectors
    @Test
    void rejectsEmptyVectors() {
        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(new float[0], new float[0]));
    }

    // Reject vectors with different dimensions
    @Test
    void rejectsDifferentDimensions() {
        float[] a = {1.0f, 2.0f};
        float[] b = {1.0f, 2.0f, 3.0f};

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }

    // Verify that double-precision calculations prevent float overflow
    @Test
    void handlesLargeFiniteValues() {
        float[] a = {Float.MAX_VALUE, Float.MAX_VALUE};
        float[] b = {Float.MAX_VALUE, Float.MAX_VALUE};

        assertEquals(1.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify that double-precision calculations prevent float underflow
    @Test
    void handlesSmallNonZeroValues() {
        float[] a = {Float.MIN_VALUE, Float.MIN_VALUE};
        float[] b = {Float.MIN_VALUE, Float.MIN_VALUE};

        assertEquals(1.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Reject undefined numeric values
    @Test
    void rejectsNaNValues() {
        float[] a = {1.0f, Float.NaN};
        float[] b = {1.0f, 2.0f};

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }

    // Reject positive infinity
    @Test
    void rejectsPositiveInfinity() {
        float[] a = {1.0f, Float.POSITIVE_INFINITY};
        float[] b = {1.0f, 2.0f};

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }

    // Reject negative infinity
    @Test
    void rejectsNegativeInfinity() {
        float[] a = {1.0f, 2.0f};
        float[] b = {1.0f, Float.NEGATIVE_INFINITY};

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }

    // Prevent division by zero when the first vector has zero magnitude
    @Test
    void rejectsZeroMagnitudeFirstVector() {
        float[] a = {0.0f, 0.0f};
        float[] b = {1.0f, 2.0f};

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }

    // Prevent division by zero when the second vector has zero magnitude
    @Test
    void rejectsZeroMagnitudeSecondVector() {
        float[] a = {1.0f, 2.0f};
        float[] b = {0.0f, 0.0f};

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }
}