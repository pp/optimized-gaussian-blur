package at.fhtw;

import java.awt.image.BufferedImage;
import java.io.File;

public class Main {

  public static void main(String[] args) {
    if (args.length < 2) {
      System.err.println("Usage: gaussianblur <input> <output> [filterSize]");
      System.err.println("  filterSize: 3, 5, 7, or 9 (default: 5)");
      System.exit(1);
    }

    BlurConfig config = new BlurConfig(
      args[0],
      args[1],
      args.length >= 3 ? parseFilterSize(args[2]) : 5
    );

    try {
      GaussianBlurProcessor processor = new GaussianBlurProcessor();
      long maxWGSize = processor.queryDeviceMaxWorkGroupSize();

      BufferedImage inputImage = loadOrGenerateInput(config.getInputPath(), (int) maxWGSize);

      int width  = inputImage.getWidth();
      int height = inputImage.getHeight();

      if (width > maxWGSize || height > maxWGSize) {
        System.err.printf(
          "Error: image dimensions (%dx%d) exceed the device's maximum work-group size (%d).%n" +
          "Please use an image no larger than %dx%d on this system.%n",
          width, height, maxWGSize, (int) maxWGSize, (int) maxWGSize
        );
        System.exit(1);
      }

      System.out.printf("Input:  %s (%dx%d)%n", config.getInputPath(), width, height);
      System.out.printf("Output: %s%n", config.getOutputPath());
      System.out.printf("Filter size: %d%n", config.getFilterSize());

      float[] pixelData = ImageUtils.toFloatArray(inputImage);
      float[] filter    = GaussianKernels.get(config.getFilterSize());

      float[] result = processor.process(pixelData, width, height, filter);

      BufferedImage outputImage = ImageUtils.fromFloatArray(result, width, height);
      ImageUtils.save(outputImage, config.getOutputPath());
      System.out.println("Done.");

    } catch (Exception e) {
      System.err.println("Error: " + e.getMessage());
      System.exit(1);
    }
  }

  private static BufferedImage loadOrGenerateInput(String path, int maxSize) throws Exception {
    File file = new File(path);
    if (file.exists()) {
      return ImageUtils.load(path);
    }
    // Non-square dimensions to exercise the width != height path
    int w = Math.min(maxSize, 256);
    int h = Math.min(maxSize, 160);
    System.out.printf("Input file not found — generating a %dx%d test image at: %s%n", w, h, path);
    BufferedImage generated = ImageUtils.generateTestImage(w, h);
    ImageUtils.save(generated, path);
    return generated;
  }

  private static int parseFilterSize(String s) {
    int size = Integer.parseInt(s);
    if (size != 3 && size != 5 && size != 7 && size != 9) {
      System.err.println("Invalid filter size: " + size + ". Must be 3, 5, 7, or 9.");
      System.exit(1);
    }
    return size;
  }
}
