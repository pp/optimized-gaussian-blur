package at.fhtw;

public final class BlurConfig {

  private final String inputPath;
  private final String outputPath;
  private final int filterSize;

  public BlurConfig(String inputPath, String outputPath, int filterSize) {
    this.inputPath = inputPath;
    this.outputPath = outputPath;
    this.filterSize = filterSize;
  }

  public String getInputPath()  { return inputPath; }
  public String getOutputPath() { return outputPath; }
  public int    getFilterSize() { return filterSize; }
}
