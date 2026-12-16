package org.stickman.search;

import java.util.List;

/**
 * Calculates cosine similarity between embedding vectors.
 */
public final class CosineSimilarity {

    // Prevent instantiation of utility class
    private CosineSimilarity() {
    }

    public static double calculate(
            List<Double> vectorA, List<Double> vectorB) {

        // Validate input
        if (vectorA == null || vectorB == null) {
            throw new IllegalArgumentException("Vectors cannot be null");
        }
        if (vectorA.isEmpty() || vectorB.isEmpty()) {
            throw new IllegalArgumentException("Vectors cannot be empty.");
        }
        if (vectorA.size() != vectorB.size()) {
            throw new IllegalArgumentException("Vectors must have same dimensions.");
        }

        // Dot product: the sum of multiplied corresponding vector values.
        // Used to measure how closely two vectors align.
        double dotProduct = 0.0;

        // Accumulators for calculating vector magnitudes
        double sumSquaresA = 0.0;
        double sumSquaresB = 0.0;

        for (int i = 0; i < vectorA.size(); i++) {

            // Retrieve corresponding vector values
            Double a = vectorA.get(i);
            Double b = vectorB.get(i);

            // Reject null, NaN and infinite values
            if (a == null || b == null || !Double.isFinite(a) || !Double.isFinite(b)) {
                throw new IllegalArgumentException("Vectors contain invalid numeric values.");
            }

            // Calculate dot product
            dotProduct += a * b;

            // Accumulate squared values for magnitude calculation
            sumSquaresA += a * a;
            sumSquaresB += b * b;
        }
        // Calculate the length of each vector
        double magnitudeA = Math.sqrt(sumSquaresA);
        double magnitudeB = Math.sqrt(sumSquaresB);

        if (magnitudeA == 0.0 || magnitudeB == 0.0) {
            throw new IllegalArgumentException("Magnitudes cannot be zero.");
        }
        // Calculate cosine similarity
        return dotProduct / (magnitudeA * magnitudeB);

    }
}