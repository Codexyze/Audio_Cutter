package com.nutrino.audiocutter.presentation.Utils

import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbMatrix

enum class VideoFilter(val displayName: String) {
    NORMAL("Normal"),
    GRAYSCALE("B & W"),
    NOIR("Noir"),
    SEPIA("Sepia"),
    VINTAGE("Vintage"),
    WARM("Golden Hour"),
    COOL("Ice Cool"),
    VIVID("Vivid Pop"),
    CINEMATIC("Teal & Orange"),
    CYBERPUNK("Neon Cyber"),
    INVERT("X-Ray"),
    PASTEL("Soft Pastel"),
    EMERALD("Forest Green"),
    DRAMATIC("Dramatic"),
    FADED("Faded Film"),
    NIGHT_VISION("Night Vision"),
    // Additional Professional Filters
    CRIMSON("Crimson Red"),
    AQUAMARINE("Ocean Aqua"),
    PURPLE_HAZE("Cosmic Violet"),
    GOLDEN_GLOW("Amber Gold"),
    MATTE_BLACK("Matte Dark"),
    POLAROID("Polaroid Film"),
    HEAT_MAP("Thermal Map"),
    HIGH_KEY("Bright & Clean"),
    LOW_KEY("Moody Shadows"),
    SUNSET("Dusk Sunset"),
    NEON_MINT("Mint Electric"),
    SOLAR("Solarized")
}

@OptIn(UnstableApi::class)
object VideoFilterEngine {

    fun getFilterEffects(filter: VideoFilter): List<Effect> {
        return when (filter) {
            VideoFilter.NORMAL -> emptyList()

            // Pure True Black & White via HSL Desaturation (0% saturation = pure clean grayscale)
            VideoFilter.GRAYSCALE -> listOf(
                HslAdjustment.Builder().adjustSaturation(-100f).build()
            )

            // High-Contrast Film Noir B&W
            VideoFilter.NOIR -> listOf(
                HslAdjustment.Builder().adjustSaturation(-100f).build(),
                Contrast(0.45f)
            )

            // Vintage Sepia (Column-major OpenGL matrix)
            VideoFilter.SEPIA -> {
                val matrix = floatArrayOf(
                    0.393f, 0.349f, 0.272f, 0f,
                    0.769f, 0.686f, 0.534f, 0f,
                    0.189f, 0.168f, 0.131f, 0f,
                    0f,     0f,     0f,     1f
                )
                listOf(RgbMatrix { _, _ -> matrix })
            }

            // Muted Vintage Film
            VideoFilter.VINTAGE -> listOf(
                HslAdjustment.Builder().adjustSaturation(-30f).adjustLightness(5f).build(),
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        0.9f, 0.1f, 0.1f, 0f,
                        0.1f, 0.9f, 0.1f, 0f,
                        0.1f, 0.1f, 0.8f, 0f,
                        0f,   0f,   0f,   1f
                    )
                }
            )

            // Golden Hour Warm Sunset
            VideoFilter.WARM -> listOf(
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        1.15f, 0.05f, 0.00f, 0f,
                        0.05f, 1.05f, 0.00f, 0f,
                        0.00f, 0.00f, 0.85f, 0f,
                        0f,    0f,    0f,    1f
                    )
                }
            )

            // Ice Cool Winter Blue
            VideoFilter.COOL -> listOf(
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        0.85f, 0.00f, 0.05f, 0f,
                        0.00f, 1.00f, 0.05f, 0f,
                        0.05f, 0.05f, 1.20f, 0f,
                        0f,    0f,    0f,    1f
                    )
                }
            )

            // Vivid Color Pop
            VideoFilter.VIVID -> listOf(
                HslAdjustment.Builder().adjustSaturation(65f).build(),
                Contrast(0.15f)
            )

            // Hollywood Teal & Orange
            VideoFilter.CINEMATIC -> listOf(
                HslAdjustment.Builder().adjustHue(10f).adjustSaturation(25f).build(),
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        1.15f, 0.00f, 0.00f, 0f,
                        0.00f, 1.05f, 0.05f, 0f,
                        0.00f, 0.10f, 1.15f, 0f,
                        0f,    0f,    0f,    1f
                    )
                },
                Contrast(0.25f)
            )

            // Neon Cyberpunk Magenta & Cyan
            VideoFilter.CYBERPUNK -> listOf(
                HslAdjustment.Builder().adjustHue(60f).adjustSaturation(50f).build(),
                Contrast(0.3f)
            )

            // X-Ray Color Inversion
            VideoFilter.INVERT -> listOf(
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        -1f,  0f,  0f, 0f,
                         0f, -1f,  0f, 0f,
                         0f,  0f, -1f, 0f,
                         1f,  1f,  1f, 1f
                    )
                }
            )

            // Soft Pastel
            VideoFilter.PASTEL -> listOf(
                HslAdjustment.Builder().adjustSaturation(-25f).adjustLightness(12f).build(),
                Contrast(-0.15f)
            )

            // Emerald Forest Green
            VideoFilter.EMERALD -> listOf(
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        0.8f, 0.0f,  0.0f, 0f,
                        0.1f, 1.25f, 0.1f, 0f,
                        0.0f, 0.0f,  0.85f, 0f,
                        0f,   0f,    0f,   1f
                    )
                }
            )

            // Dramatic Contrast & Saturation
            VideoFilter.DRAMATIC -> listOf(
                Contrast(0.45f),
                HslAdjustment.Builder().adjustSaturation(35f).build()
            )

            // Matte Faded Film
            VideoFilter.FADED -> listOf(
                Contrast(-0.2f),
                HslAdjustment.Builder().adjustLightness(6f).adjustSaturation(-20f).build()
            )

            // Night Vision Green Phosphor
            VideoFilter.NIGHT_VISION -> listOf(
                HslAdjustment.Builder().adjustSaturation(-100f).build(),
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        0.1f, 0.2f, 0.1f, 0f,
                        0.8f, 1.3f, 0.8f, 0f,
                        0.1f, 0.2f, 0.1f, 0f,
                        0f,   0f,   0f,   1f
                    )
                },
                Contrast(0.35f)
            )

            // Crimson Red
            VideoFilter.CRIMSON -> listOf(
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        1.4f, 0.1f, 0.1f, 0f,
                        0.1f, 0.7f, 0.1f, 0f,
                        0.1f, 0.1f, 0.7f, 0f,
                        0f,   0f,   0f,   1f
                    )
                },
                Contrast(0.2f)
            )

            // Ocean Aqua
            VideoFilter.AQUAMARINE -> listOf(
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        0.7f, 0.1f,  0.1f,  0f,
                        0.1f, 1.25f, 0.2f,  0f,
                        0.1f, 0.25f, 1.35f, 0f,
                        0f,   0f,    0f,    1f
                    )
                }
            )

            // Cosmic Violet
            VideoFilter.PURPLE_HAZE -> listOf(
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        1.2f, 0.1f, 0.2f, 0f,
                        0.1f, 0.7f, 0.1f, 0f,
                        0.2f, 0.1f, 1.3f, 0f,
                        0f,   0f,   0f,   1f
                    )
                }
            )

            // Amber Gold Sheen
            VideoFilter.GOLDEN_GLOW -> listOf(
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        1.3f, 0.1f,  0.0f, 0f,
                        0.1f, 1.15f, 0.0f, 0f,
                        0.0f, 0.0f,  0.7f, 0f,
                        0f,   0f,    0f,   1f
                    )
                },
                HslAdjustment.Builder().adjustLightness(5f).build()
            )

            // Matte Dark Shadows
            VideoFilter.MATTE_BLACK -> listOf(
                Contrast(-0.25f),
                HslAdjustment.Builder().adjustSaturation(-40f).adjustLightness(-5f).build()
            )

            // Polaroid Instant Film
            VideoFilter.POLAROID -> listOf(
                Contrast(-0.1f),
                HslAdjustment.Builder().adjustLightness(10f).adjustSaturation(15f).build(),
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        1.1f,  0.05f, 0.0f, 0f,
                        0.05f, 1.05f, 0.05f, 0f,
                        0.0f,  0.05f, 0.9f, 0f,
                        0f,    0f,    0f,   1f
                    )
                }
            )

            // Thermal Heat Map
            VideoFilter.HEAT_MAP -> listOf(
                HslAdjustment.Builder().adjustHue(120f).adjustSaturation(70f).build(),
                Contrast(0.4f)
            )

            // Bright & Clean High Key
            VideoFilter.HIGH_KEY -> listOf(
                HslAdjustment.Builder().adjustLightness(20f).adjustSaturation(15f).build(),
                Contrast(-0.2f)
            )

            // Moody Shadows Low Key
            VideoFilter.LOW_KEY -> listOf(
                HslAdjustment.Builder().adjustLightness(-15f).build(),
                Contrast(0.35f)
            )

            // Dusk Sunset
            VideoFilter.SUNSET -> listOf(
                HslAdjustment.Builder().adjustHue(-20f).adjustSaturation(40f).build(),
                RgbMatrix { _, _ ->
                    floatArrayOf(
                        1.25f, 0.1f, 0.0f, 0f,
                        0.1f,  0.9f, 0.1f, 0f,
                        0.0f,  0.1f, 0.8f, 0f,
                        0f,    0f,   0f,   1f
                    )
                }
            )

            // Electric Mint
            VideoFilter.NEON_MINT -> listOf(
                HslAdjustment.Builder().adjustHue(-50f).adjustSaturation(50f).build(),
                Contrast(0.2f)
            )

            // Solarized
            VideoFilter.SOLAR -> listOf(
                HslAdjustment.Builder().adjustHue(180f).adjustSaturation(30f).build(),
                Contrast(0.3f)
            )
        }
    }
}
