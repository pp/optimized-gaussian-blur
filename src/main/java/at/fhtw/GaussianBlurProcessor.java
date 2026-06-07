package at.fhtw;

import org.jocl.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.jocl.CL.*;

@SuppressWarnings("deprecation")
public class GaussianBlurProcessor {

  private static final String KERNEL_RESOURCE = "/gaussian_blur.cl";

  /** Returns the device's CL_DEVICE_MAX_WORK_GROUP_SIZE so callers can adjust input dimensions. */
  public long queryDeviceMaxWorkGroupSize() {
    CL.setExceptionsEnabled(true);
    cl_platform_id[] platforms = new cl_platform_id[1];
    clGetPlatformIDs(1, platforms, null);
    cl_device_id device = selectDevice(platforms[0]);
    return queryMaxWorkGroupSize(device);
  }

  public float[] process(float[] inputData, int width, int height, float[] filter) {
    CL.setExceptionsEnabled(true);

    // --- Platform and device setup ---
    cl_platform_id[] platforms = new cl_platform_id[1];
    clGetPlatformIDs(1, platforms, null);
    cl_platform_id platform = platforms[0];

    cl_device_id device = selectDevice(platform);

    long maxWGSize = queryMaxWorkGroupSize(device);
    if (width > maxWGSize || height > maxWGSize) {
      System.err.printf(
        "Error: image dimensions (%dx%d) exceed maximum work-group size (%d) of this device.%n",
        width, height, maxWGSize
      );
      System.exit(1);
    }

    cl_context context = clCreateContext(null, 1, new cl_device_id[]{device}, null, null, null);
    cl_command_queue queue = clCreateCommandQueue(context, device, 0, null);

    String source = loadKernelSource();
    cl_program program = clCreateProgramWithSource(context, 1, new String[]{source}, null, null);
    try {
      clBuildProgram(program, 1, new cl_device_id[]{device}, null, null, null);
    } catch (CLException e) {
      printBuildLog(program, device);
      throw new RuntimeException("OpenCL program build failed.", e);
    }
    cl_kernel kernel = clCreateKernel(program, "gaussianBlur", null);

    // --- Buffers ---
    long pixelBytes = (long) width * height * 4 * Sizeof.cl_float;
    long filterBytes = (long) filter.length * Sizeof.cl_float;

    cl_mem inputBuf = clCreateBuffer(context, CL_MEM_READ_ONLY | CL_MEM_COPY_HOST_PTR,
      pixelBytes, Pointer.to(inputData), null);
    cl_mem intermBuf = clCreateBuffer(context, CL_MEM_READ_WRITE, pixelBytes, null, null);
    cl_mem outputBuf = clCreateBuffer(context, CL_MEM_WRITE_ONLY, pixelBytes, null, null);
    cl_mem filterBuf = clCreateBuffer(context, CL_MEM_READ_ONLY | CL_MEM_COPY_HOST_PTR,
      filterBytes, Pointer.to(filter), null);

    try {
      // --- Horizontal pass (isVertical = 0) ---
      long horizLocalMem = (long) width * 4 * Sizeof.cl_float;
      setBlurArgs(kernel, inputBuf, intermBuf, width, height, filterBuf, filter.length, 0, horizLocalMem);
      clEnqueueNDRangeKernel(queue, kernel, 2, null,
        new long[]{width, height}, new long[]{width, 1}, 0, null, null);

      // --- Vertical pass (isVertical = 1) ---
      long vertLocalMem = (long) height * 4 * Sizeof.cl_float;
      setBlurArgs(kernel, intermBuf, outputBuf, width, height, filterBuf, filter.length, 1, vertLocalMem);
      clEnqueueNDRangeKernel(queue, kernel, 2, null,
        new long[]{width, height}, new long[]{1, height}, 0, null, null);

      // --- Read result ---
      float[] result = new float[width * height * 4];
      clEnqueueReadBuffer(queue, outputBuf, CL_TRUE, 0, pixelBytes, Pointer.to(result), 0, null, null);
      return result;

    } finally {
      clReleaseMemObject(inputBuf);
      clReleaseMemObject(intermBuf);
      clReleaseMemObject(outputBuf);
      clReleaseMemObject(filterBuf);
      clReleaseKernel(kernel);
      clReleaseProgram(program);
      clReleaseCommandQueue(queue);
      clReleaseContext(context);
    }
  }

  private void setBlurArgs(cl_kernel kernel, cl_mem input, cl_mem output,
      int width, int height, cl_mem filter, int filterSize, int isVertical, long localMemBytes) {
    int a = 0;
    clSetKernelArg(kernel, a++, Sizeof.cl_mem,  Pointer.to(input));
    clSetKernelArg(kernel, a++, Sizeof.cl_mem,  Pointer.to(output));
    clSetKernelArg(kernel, a++, Sizeof.cl_int,  Pointer.to(new int[]{width}));
    clSetKernelArg(kernel, a++, Sizeof.cl_int,  Pointer.to(new int[]{height}));
    clSetKernelArg(kernel, a++, Sizeof.cl_mem,  Pointer.to(filter));
    clSetKernelArg(kernel, a++, Sizeof.cl_int,  Pointer.to(new int[]{filterSize}));
    clSetKernelArg(kernel, a++, Sizeof.cl_int,  Pointer.to(new int[]{isVertical}));
    clSetKernelArg(kernel, a,   localMemBytes, null); // dynamic local memory
  }

  private cl_device_id selectDevice(cl_platform_id platform) {
    int[] count = new int[1];
    int err = clGetDeviceIDs(platform, CL_DEVICE_TYPE_GPU, 0, null, count);
    if (err == CL_SUCCESS && count[0] > 0) {
      cl_device_id[] devices = new cl_device_id[1];
      clGetDeviceIDs(platform, CL_DEVICE_TYPE_GPU, 1, devices, null);
      return devices[0];
    }
    // Fall back to any available device
    clGetDeviceIDs(platform, CL_DEVICE_TYPE_ALL, 0, null, count);
    cl_device_id[] devices = new cl_device_id[1];
    clGetDeviceIDs(platform, CL_DEVICE_TYPE_ALL, 1, devices, null);
    return devices[0];
  }

  private long queryMaxWorkGroupSize(cl_device_id device) {
    long[] value = new long[1];
    clGetDeviceInfo(device, CL_DEVICE_MAX_WORK_GROUP_SIZE, Sizeof.cl_long, Pointer.to(value), null);
    return value[0];
  }

  private String loadKernelSource() {
    try (InputStream is = getClass().getResourceAsStream(KERNEL_RESOURCE)) {
      if (is == null) {
        throw new RuntimeException("Kernel resource not found: " + KERNEL_RESOURCE);
      }
      return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new RuntimeException("Failed to load kernel source", e);
    }
  }

  private void printBuildLog(cl_program program, cl_device_id device) {
    long[] logSize = new long[1];
    clGetProgramBuildInfo(program, device, CL_PROGRAM_BUILD_LOG, 0, null, logSize);
    byte[] log = new byte[(int) logSize[0]];
    clGetProgramBuildInfo(program, device, CL_PROGRAM_BUILD_LOG, log.length, Pointer.to(log), null);
    System.err.println("Build log:\n" + new String(log, StandardCharsets.UTF_8));
  }
}
