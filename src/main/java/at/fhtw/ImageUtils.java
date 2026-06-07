package at.fhtw;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public final class ImageUtils {

  private ImageUtils() {}

  /** Converts a BufferedImage to a flat RGBA float array with values in [0, 1]. */
  public static float[] toFloatArray(BufferedImage img) {
    int width = img.getWidth();
    int height = img.getHeight();
    float[] data = new float[width * height * 4];

    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        int argb = img.getRGB(x, y);
        int idx = (y * width + x) * 4;
        data[idx + 0] = ((argb >> 16) & 0xFF) / 255.0f; // R
        data[idx + 1] = ((argb >> 8)  & 0xFF) / 255.0f; // G
        data[idx + 2] = ( argb        & 0xFF) / 255.0f; // B
        data[idx + 3] = ((argb >> 24) & 0xFF) / 255.0f; // A
      }
    }
    return data;
  }

  /** Converts a flat RGBA float array back to a BufferedImage. */
  public static BufferedImage fromFloatArray(float[] data, int width, int height) {
    BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        int idx = (y * width + x) * 4;
        int r = clampToByte(data[idx + 0]);
        int g = clampToByte(data[idx + 1]);
        int b = clampToByte(data[idx + 2]);
        int a = clampToByte(data[idx + 3]);
        img.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
      }
    }
    return img;
  }

  public static BufferedImage load(String path) throws IOException {
    BufferedImage img = ImageIO.read(new File(path));
    if (img == null) {
      throw new IOException("Unsupported image format or file not found: " + path);
    }
    return img;
  }

  public static void save(BufferedImage img, String path) throws IOException {
    File out = new File(path);
    File parent = out.getParentFile();
    if (parent != null) {
      parent.mkdirs();
    }
    String format = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : "png";
    if (!ImageIO.write(img, format, out)) {
      throw new IOException("No suitable writer found for format: " + format);
    }
  }

  /** Generates a simple gradient + checkerboard test image. */
  public static BufferedImage generateTestImage(int width, int height) {
    BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    int tileSize = Math.max(width, height) / 16;

    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        boolean checker = ((x / tileSize) + (y / tileSize)) % 2 == 0;
        int r = (int) (255.0 * x / width);
        int g = (int) (255.0 * y / height);
        int b = checker ? 200 : 50;
        img.setRGB(x, y, new Color(r, g, b).getRGB());
      }
    }
    return img;
  }

  private static int clampToByte(float v) {
    return Math.min(255, Math.max(0, Math.round(v * 255.0f)));
  }
}
