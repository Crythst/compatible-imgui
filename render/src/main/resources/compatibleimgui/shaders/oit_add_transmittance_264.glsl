#ifndef MINECRAFT_OIT_ADD_TRANSMITTANCE_GLSL
#define MINECRAFT_OIT_ADD_TRANSMITTANCE_GLSL

layout(location = 0) out vec4 bins[OIT_TRANSMITTANCE_TARGET_COUNT];

void addTransmittance(float transmittance, float deviceDepth) {
    float absorbance = toAbsorbance(transmittance);

    float depthBinIndexF = normalizeDepth(deviceDepth) * float(OIT_NUMBER_OF_DEPTH_BINS - 1);
    int depthBinIndex = int(floor(depthBinIndexF));

    float absorbanceInThisBin = absorbance * (1.0 - fract(depthBinIndexF));

    // GLSL ES requires fragment output array indices to be constant integral
    // expressions. Unroll the write loop so every bins[...] index is a literal.
#if OIT_TRANSMITTANCE_TARGET_COUNT > 0
    bins[0] = vec4(
        (0 > depthBinIndex) ? absorbance : (0 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (1 > depthBinIndex) ? absorbance : (1 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (2 > depthBinIndex) ? absorbance : (2 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (3 > depthBinIndex) ? absorbance : (3 == depthBinIndex ? absorbanceInThisBin : 0.0)
    );
#endif
#if OIT_TRANSMITTANCE_TARGET_COUNT > 1
    bins[1] = vec4(
        (4 > depthBinIndex) ? absorbance : (4 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (5 > depthBinIndex) ? absorbance : (5 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (6 > depthBinIndex) ? absorbance : (6 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (7 > depthBinIndex) ? absorbance : (7 == depthBinIndex ? absorbanceInThisBin : 0.0)
    );
#endif
#if OIT_TRANSMITTANCE_TARGET_COUNT > 2
    bins[2] = vec4(
        (8 > depthBinIndex) ? absorbance : (8 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (9 > depthBinIndex) ? absorbance : (9 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (10 > depthBinIndex) ? absorbance : (10 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (11 > depthBinIndex) ? absorbance : (11 == depthBinIndex ? absorbanceInThisBin : 0.0)
    );
#endif
#if OIT_TRANSMITTANCE_TARGET_COUNT > 3
    bins[3] = vec4(
        (12 > depthBinIndex) ? absorbance : (12 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (13 > depthBinIndex) ? absorbance : (13 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (14 > depthBinIndex) ? absorbance : (14 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (15 > depthBinIndex) ? absorbance : (15 == depthBinIndex ? absorbanceInThisBin : 0.0)
    );
#endif
#if OIT_TRANSMITTANCE_TARGET_COUNT > 4
    bins[4] = vec4(
        (16 > depthBinIndex) ? absorbance : (16 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (17 > depthBinIndex) ? absorbance : (17 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (18 > depthBinIndex) ? absorbance : (18 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (19 > depthBinIndex) ? absorbance : (19 == depthBinIndex ? absorbanceInThisBin : 0.0)
    );
#endif
#if OIT_TRANSMITTANCE_TARGET_COUNT > 5
    bins[5] = vec4(
        (20 > depthBinIndex) ? absorbance : (20 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (21 > depthBinIndex) ? absorbance : (21 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (22 > depthBinIndex) ? absorbance : (22 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (23 > depthBinIndex) ? absorbance : (23 == depthBinIndex ? absorbanceInThisBin : 0.0)
    );
#endif
#if OIT_TRANSMITTANCE_TARGET_COUNT > 6
    bins[6] = vec4(
        (24 > depthBinIndex) ? absorbance : (24 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (25 > depthBinIndex) ? absorbance : (25 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (26 > depthBinIndex) ? absorbance : (26 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (27 > depthBinIndex) ? absorbance : (27 == depthBinIndex ? absorbanceInThisBin : 0.0)
    );
#endif
#if OIT_TRANSMITTANCE_TARGET_COUNT > 7
    bins[7] = vec4(
        (28 > depthBinIndex) ? absorbance : (28 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (29 > depthBinIndex) ? absorbance : (29 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (30 > depthBinIndex) ? absorbance : (30 == depthBinIndex ? absorbanceInThisBin : 0.0),
        (31 > depthBinIndex) ? absorbance : (31 == depthBinIndex ? absorbanceInThisBin : 0.0)
    );
#endif
#if OIT_TRANSMITTANCE_TARGET_COUNT < 1 || OIT_TRANSMITTANCE_TARGET_COUNT > 8
#error Unsupported OIT_TRANSMITTANCE_TARGET_COUNT
#endif

    #ifdef RENDERPEARL_EXPLICIT_DEPTH_INVARIANCE
    gl_FragDepth = deviceDepth;
    #endif
}

#endif
