package org.stickman.search;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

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
        List<Double> a = List.of(1.0, 2.0, 3.0);
        List<Double> b = List.of(1.0, 2.0, 3.0);

        assertEquals(1.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify that perpendicular vectors have no similarity
    @Test
    void orthogonalVectorsReturnZero() {
        List<Double> a = List.of(1.0, 0.0);
        List<Double> b = List.of(0.0, 1.0);

        assertEquals(0.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify that vectors pointing in opposite directions return -1
    @Test
    void oppositeVectorsReturnNegativeOne() {
        List<Double> a = List.of(1.0, 2.0, 3.0);
        List<Double> b = List.of(-1.0, -2.0, -3.0);

        assertEquals(-1.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify that vector magnitude does not affect directional similarity
    @Test
    void scaledVectorsReturnOne() {
        List<Double> a = List.of(1.0, 2.0, 3.0);
        List<Double> b = List.of(2.0, 4.0, 6.0);

        assertEquals(1.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify a calculation against a known mathematical result
    @Test
    void partiallySimilarVectorsReturnExpectedScore() {
        List<Double> a = List.of(1.0, 2.0, 3.0);
        List<Double> b = List.of(4.0, 5.0, 6.0);

        assertEquals(0.974631846, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify that partially opposing vectors produce a negative score
    @Test
    void partiallyOpposingVectorsReturnNegativeScore() {
        List<Double> a = List.of(1.0, 0.0);
        List<Double> b = List.of(-1.0, 1.0);

        assertEquals(-0.707106781, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Verify that argument order does not affect similarity
    @Test
    void similarityIsSymmetric() {
        List<Double> a = List.of(1.0, 2.0, 3.0);
        List<Double> b = List.of(4.0, 5.0, 6.0);

        assertEquals(
                CosineSimilarity.calculate(a, b),
                CosineSimilarity.calculate(b, a),
                DELTA
        );
    }

    // Verify support for single-dimensional vectors
    @Test
    void singleDimensionVectorsAreSupported() {
        List<Double> a = List.of(2.0);
        List<Double> b = List.of(5.0);

        assertEquals(1.0, CosineSimilarity.calculate(a, b), DELTA);
    }

    // Reject a null first vector
    @Test
    void rejectsNullFirstVector() {
        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(null, List.of(1.0)));
    }

    // Reject a null second vector
    @Test
    void rejectsNullSecondVector() {
        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(List.of(1.0), null));
    }

    // Reject empty vectors
    @Test
    void rejectsEmptyVectors() {
        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(List.of(), List.of()));
    }

    // Reject vectors with different dimensions
    @Test
    void rejectsDifferentDimensions() {
        List<Double> a = List.of(1.0, 2.0);
        List<Double> b = List.of(1.0, 2.0, 3.0);

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }

    // Reject null elements inside a vector
    @Test
    void rejectsNullElements() {
        List<Double> a = Arrays.asList(1.0, null);
        List<Double> b = List.of(1.0, 2.0);

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }

    // Reject undefined numeric values
    @Test
    void rejectsNaNValues() {
        List<Double> a = List.of(1.0, Double.NaN);
        List<Double> b = List.of(1.0, 2.0);

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }

    // Reject positive infinity
    @Test
    void rejectsPositiveInfinity() {
        List<Double> a = List.of(1.0, Double.POSITIVE_INFINITY);
        List<Double> b = List.of(1.0, 2.0);

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }

    // Reject negative infinity
    @Test
    void rejectsNegativeInfinity() {
        List<Double> a = List.of(1.0, 2.0);
        List<Double> b = List.of(1.0, Double.NEGATIVE_INFINITY);

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }

    // Prevent division by zero when the first vector has zero magnitude
    @Test
    void rejectsZeroMagnitudeFirstVector() {
        List<Double> a = List.of(0.0, 0.0);
        List<Double> b = List.of(1.0, 2.0);

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }

    // Prevent division by zero when the second vector has zero magnitude
    @Test
    void rejectsZeroMagnitudeSecondVector() {
        List<Double> a = List.of(1.0, 2.0);
        List<Double> b = List.of(0.0, 0.0);

        assertThrows(IllegalArgumentException.class,
                () -> CosineSimilarity.calculate(a, b));
    }
}