package com.evandev.under_the_weather.compat;

//? if <26.1 {
import com.evandev.under_the_weather.Constants;

public class CirrusShaders {
    private static final String DISCARD = """
                if (color.a < 0.1) {
                    discard;
                }
            """;
    private static final String FADED_DISCARD = """
                float cover = cloudSample.a;
                if (cover < 0.004 || color.a < 0.1 * cover) {
                    discard;
                }
                gl_FragDepth = cover > 0.999 ? gl_FragCoord.z : 1.0 - 0.000001 * cover;
            """;
    private static final String SUN_BOOST = "color.a = mix(color.a, 1.0, sunIllumination * CirrusSunWeight);";
    private static final String FADED_SUN_BOOST = "color.a = mix(color.a, 1.0, sunIllumination * CirrusSunWeight * cover);";

    private static final String MASK_DISCARD = "if (cloudAlpha * CirrusLayerOpacity < 0.1) {";
    private static final String FADED_MASK_DISCARD = """
            vec2 cell = abs(fract(texCoord0 * vec2(textureSize(Sampler0, 0))) - 0.5) * 2.0;
                if (CirrusLayerOpacity < 0.1 || cloudAlpha < 0.004 || max(cell.x, cell.y) > cloudAlpha) {""";

    public static String patch(String name, String source) {
        return switch (name) {
            case "cirrus:cirrus_clouds" -> replace(name, source, DISCARD, FADED_DISCARD, SUN_BOOST, FADED_SUN_BOOST);
            case "cirrus:cirrus_cloud_mask" -> replace(name, source, MASK_DISCARD, FADED_MASK_DISCARD);
            default -> source;
        };
    }

    private static String replace(String name, String source, String... pairs) {
        String patched = source.replace("\r\n", "\n");
        for (int i = 0; i < pairs.length; i += 2) {
            if (!patched.contains(pairs[i])) {
                Constants.LOG.warn("Cirrus shader {} has changed, its clouds won't fade smoothly", name);
                return source;
            }
            patched = patched.replace(pairs[i], pairs[i + 1]);
        }
        return patched;
    }
}
//?}
