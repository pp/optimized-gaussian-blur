# Optimized Gaussian Blur

Applies a separable Gaussian blur to an image using OpenCL via JOCL. The blur is implemented as a two-pass filter (horizontal then vertical), each pass loading an entire image row or column into local memory to minimize global memory reads.

## Requirements

- Java 25 JDK
- An OpenCL-capable device (GPU or CPU) with a compatible driver installed
- Gradle (wrapper included)

## How to Build

```bash
./gradlew build
```

## How to Run the Demo

```bash
./gradlew examples
```

This applies a Gaussian blur with filter size 5 to `images/input.png` and writes the result to `images/output.png`. If no input image is present, a 512×512 test image is generated automatically.

## How to Run with Custom Parameters

```bash
./gradlew run --args="<input> <output> [filterSize]"
```

Example:

```bash
./gradlew run --args="images/photo.png images/photo_blurred.png 7"
```

## Input Parameters

| Parameter    | Required | Description |
|-------------|----------|-------------|
| `input`     | Yes      | Path to the source image (PNG, JPEG, BMP, etc.) |
| `output`    | Yes      | Path for the blurred output image |
| `filterSize`| No       | Gaussian kernel size: `3`, `5`, `7`, or `9` (default: `5`) |

A larger filter size produces a stronger blur effect. All filter kernels are normalized so the overall image brightness is preserved.
