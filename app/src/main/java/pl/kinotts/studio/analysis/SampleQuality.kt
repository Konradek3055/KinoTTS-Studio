package pl.kinotts.studio.analysis

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Turns the real measurements from [AudioAnalyzer] into a simple 0–100 score
 * and four checks shown in the Studio screen. No values are invented.
 */
data class QualityMetric(
    val labelPl: String,
    val labelEn: String,
    val value: Float,      // 0..1, 1 = ideal for a voice reference
    val detail: String,
    val good: Boolean
)

data class QualityReport(val score: Int, val metrics: List<QualityMetric>)

object SampleQuality {
    fun evaluate(result: AudioAnalysisResult): QualityReport {
        val rms = result.rmsDbfs
        val loudness = when {
            rms < -26f -> 1f - (-26f - rms) / 14f
            rms > -14f -> 1f - (rms + 14f) / 10f
            else -> 1f
        }.coerceIn(0f, 1f)
        val silence = (1f - (result.silencePercent - 25f) / 45f).coerceIn(0f, 1f)
        val clipping = (1f - result.clippingPercent / 1f).coerceIn(0f, 1f)
        val d = result.durationSeconds.toFloat()
        val duration = when {
            d < 6f -> d / 6f
            d > 30f -> 1f - (d - 30f) / 60f
            else -> 1f
        }.coerceIn(0f, 1f)

        val metrics = listOf(
            QualityMetric("Głośność", "Loudness", loudness, "${fmt(rms)} dBFS", loudness >= 0.7f),
            QualityMetric("Cisza i pauzy", "Silence", silence, "${fmt(result.silencePercent)}%", silence >= 0.7f),
            QualityMetric("Przester", "Clipping", clipping, "${fmt(result.clippingPercent)}%", clipping >= 0.7f),
            QualityMetric("Długość", "Length", duration, "${fmt(d)} s", duration >= 0.7f)
        )
        val score = (100f * (0.3f * loudness + 0.2f * silence + 0.3f * clipping + 0.2f * duration)).roundToInt()
        return QualityReport(score.coerceIn(0, 100), metrics)
    }

    private fun fmt(v: Float) = String.format(Locale.US, "%.1f", v)
}
