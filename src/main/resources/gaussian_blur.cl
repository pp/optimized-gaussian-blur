__kernel void gaussianBlur(
    __global const float* input,
    __global       float* output,
    const int width,
    const int height,
    __global const float* filter,
    const int filterSize,
    const int isVertical,
    __local  float* localCache
) {
  int gx = get_global_id(0);
  int gy = get_global_id(1);

  // Each pass loads one pixel per work item into local cache.
  // Horizontal: work group spans a full row   (local_id(0) = column)
  // Vertical:   work group spans a full column (local_id(1) = row)
  int localId    = isVertical ? get_local_id(1) : get_local_id(0);
  int globalPos  = isVertical ? gy              : gx;
  int lineLength = isVertical ? height           : width;

  int pixelIdx = (gy * width + gx) * 4;
  int cacheIdx = localId * 4;

  localCache[cacheIdx + 0] = input[pixelIdx + 0];
  localCache[cacheIdx + 1] = input[pixelIdx + 1];
  localCache[cacheIdx + 2] = input[pixelIdx + 2];
  localCache[cacheIdx + 3] = input[pixelIdx + 3];

  barrier(CLK_LOCAL_MEM_FENCE);

  int radius = filterSize / 2;
  float4 acc = (float4)(0.0f);

  for (int i = 0; i < filterSize; i++) {
    int samplePos = clamp(globalPos - radius + i, 0, lineLength - 1);
    int ci = samplePos * 4;
    float w = filter[i];
    acc.x += w * localCache[ci + 0];
    acc.y += w * localCache[ci + 1];
    acc.z += w * localCache[ci + 2];
    acc.w += w * localCache[ci + 3];
  }

  int outIdx = (gy * width + gx) * 4;
  output[outIdx + 0] = acc.x;
  output[outIdx + 1] = acc.y;
  output[outIdx + 2] = acc.z;
  output[outIdx + 3] = acc.w;
}
