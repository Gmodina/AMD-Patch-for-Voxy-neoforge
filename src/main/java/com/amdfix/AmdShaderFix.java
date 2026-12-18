package com.amdfix;

/**
 * Shared, idempotent GLSL rewrites for the AMD / Voxy compatibility fixes.
 *
 * <p>On AMD RX 500 series drivers {@code texelFetch} on the HiZ depth sampler
 * can return bogus values near zero, which makes whole regions of terrain fail
 * occlusion tests and disappear. Clamp such samples to 1.0 ("nothing there")
 * so the geometry is rendered instead.</p>
 *
 * <p>When GemRender is installed it also patches Voxy's LOD quads shaders.
 * That patch stores the packed Voxy light id in bits 16..23 of
 * {@code interData.w}, but Neo-Voxy stores its balanced-leaf hash in bits
 * 16..31 of the same word. The two values corrupt each other, which makes leaf
 * lighting (and leaf texture variation) wrong only in the LOD area. The
 * conflict fix moves the light id to a dedicated flat varying so the leaf hash
 * stays intact.</p>
 */
public final class AmdShaderFix {
    private static final String TARGET =
            "float sp = texelFetch(hizDepthSampler, ivec2(x, y), ml).r;";
    private static final String ALREADY_PATCHED = "if (sp <= 0.0001f)";
    private static final String REPLACEMENT = TARGET + "\n"
            + "if (sp <= 0.0001f) {\n"
            + "    sp = 1.0f;\n"
            + "}";

    private static final String VOXY_LIGHT_VARYING = "_amdfix_lightId";

    private static final String VOXY_VERTEX_SETUP_DECLARATION =
            "void setupQuad(";
    private static final String VOXY_VERTEX_GEM_ATTRIBUTES =
            "attributes.z = addin|(face<<8)|(lighting<<16);";
    private static final String VOXY_VERTEX_ATTRIBUTES =
            "attributes.z = addin|(face<<8);";
    private static final String VOXY_VERTEX_SETUP =
            "    uint face = extractFace(rawQuad);";

    private static final String VOXY_FRAGMENT_HEADER =
            "layout(location = 0) in flat uvec4 interData;";
    private static final String VOXY_FRAGMENT_GEM_LIGHT_ID =
            "uint _grl_id = interData.w >> 16;";

    private AmdShaderFix() {
    }

    /**
     * Returns {@code source} with the HiZ clamp applied. Safe to call several
     * times on the same source and never returns {@code null} for a non-null
     * input.
     */
    public static String apply(String source) {
        if (source == null || source.contains(ALREADY_PATCHED) || !source.contains(TARGET)) {
            return source;
        }
        return source.replace(TARGET, REPLACEMENT);
    }

    /**
     * Fixes the bit-packing conflict between GemRender's Voxy light patch and
     * Neo-Voxy's balanced-leaf hash in both stages of the quads shader.
     *
     * <p>Only sources that actually contain GemRender's Voxy patch are
     * touched, and every rewrite requires its anchor to occur exactly once so
     * unknown shader versions are left alone.</p>
     */
    public static String fixVoxyGemRenderLeafConflict(String source) {
        if (source == null || source.contains(VOXY_LIGHT_VARYING)) {
            return source;
        }
        if (source.contains(VOXY_VERTEX_GEM_ATTRIBUTES)) {
            return fixVoxyVertex(source);
        }
        if (source.contains(VOXY_FRAGMENT_GEM_LIGHT_ID)) {
            return fixVoxyFragment(source);
        }
        return source;
    }

    private static String fixVoxyVertex(String source) {
        String patched = replaceOnce(source, VOXY_VERTEX_SETUP_DECLARATION,
                "layout(location = 3) out flat uint " + VOXY_LIGHT_VARYING
                        + ";\n" + VOXY_VERTEX_SETUP_DECLARATION);
        if (patched == null) {
            return source;
        }
        patched = replaceOnce(patched, VOXY_VERTEX_SETUP,
                VOXY_VERTEX_SETUP + "\n    " + VOXY_LIGHT_VARYING
                        + " = extractLightId(rawQuad);");
        if (patched == null) {
            return source;
        }
        patched = replaceOnce(patched, VOXY_VERTEX_GEM_ATTRIBUTES, VOXY_VERTEX_ATTRIBUTES);
        return patched == null ? source : patched;
    }

    private static String fixVoxyFragment(String source) {
        String patched = replaceOnce(source, VOXY_FRAGMENT_HEADER,
                VOXY_FRAGMENT_HEADER + "\nlayout(location = 3) in flat uint "
                        + VOXY_LIGHT_VARYING + ";");
        if (patched == null) {
            return source;
        }
        patched = replaceOnce(patched, VOXY_FRAGMENT_GEM_LIGHT_ID,
                "uint _grl_id = " + VOXY_LIGHT_VARYING + ";");
        return patched == null ? source : patched;
    }

    private static String replaceOnce(String source, String target, String replacement) {
        int index = source.indexOf(target);
        if (index < 0) {
            return null;
        }
        if (source.indexOf(target, index + target.length()) >= 0) {
            return null;
        }
        return source.substring(0, index) + replacement
                + source.substring(index + target.length());
    }
}
