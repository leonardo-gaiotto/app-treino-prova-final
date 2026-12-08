package com.leonardo.apptreino.ui.format

import android.content.res.Resources
import com.leonardo.apptreino.R
import com.leonardo.apptreino.domain.EvolutionMetric
import kotlin.math.abs
import kotlin.math.roundToInt

/** Textos da evolução (carga, repetições ou tempo), compartilhados pelas telas do coach. */
object EvolutionFormat {

    /** Nome da métrica. Ex.: "Carga máxima". */
    fun metricLabel(res: Resources, metric: EvolutionMetric): String = res.getString(
        when (metric) {
            EvolutionMetric.LOAD -> R.string.metric_load
            EvolutionMetric.REPS -> R.string.metric_reps
            EvolutionMetric.SECONDS -> R.string.metric_seconds
        },
    )

    /** Valor da métrica. Ex.: "42,5 kg", "12 reps" ou "45 s". */
    fun value(res: Resources, metric: EvolutionMetric, value: Double): String = when (metric) {
        EvolutionMetric.LOAD -> Formatters.kilograms(res, value)
        EvolutionMetric.REPS -> value.roundToInt().let { res.getQuantityString(R.plurals.reps_value, it, it) }
        EvolutionMetric.SECONDS -> Formatters.duration(res, value.roundToInt())
    }

    /** Variação com sinal. Ex.: "+5 kg", "−2 reps" ou "Sem variação". */
    fun delta(res: Resources, metric: EvolutionMetric, delta: Double): String {
        val amount = value(res, metric, abs(delta))
        return when {
            delta > 0 -> res.getString(R.string.delta_positive, amount)
            delta < 0 -> res.getString(R.string.delta_negative, amount)
            else -> res.getString(R.string.delta_none)
        }
    }
}
