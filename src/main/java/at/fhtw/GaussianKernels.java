package at.fhtw;

import java.util.Map;

public final class GaussianKernels {

  // 1D separable Gaussian weights, all normalized to sum = 1.0
  private static final Map<Integer, float[]> KERNELS = Map.of(
    3, new float[]{0.274069f, 0.451863f, 0.274069f},
    5, new float[]{0.06136f,  0.24477f,  0.38774f,  0.24477f,  0.06136f},
    7, new float[]{0.00598f,  0.060626f, 0.241843f, 0.383103f, 0.241843f, 0.060626f, 0.00598f},
    9, new float[]{0.000229f, 0.005977f, 0.060598f, 0.241732f, 0.382928f, 0.241732f, 0.060598f, 0.005977f, 0.000229f}
  );

  private GaussianKernels() {}

  public static float[] get(int size) {
    float[] kernel = KERNELS.get(size);
    if (kernel == null) {
      throw new IllegalArgumentException("Unsupported filter size: " + size + ". Valid sizes: 3, 5, 7, 9");
    }
    return kernel;
  }
}
