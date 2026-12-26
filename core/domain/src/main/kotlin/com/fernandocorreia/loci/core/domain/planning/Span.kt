package com.fernandocorreia.loci.core.domain.planning

/** From one number to another. */
public data class Span(val from: Double, val to: Double) {
    /** Kept inside [bounds] and the right way round. A number that is none becomes the bound on its side. */
    public fun within(bounds: Span): Span {
        val low = (if (from.isFinite()) from else bounds.from).coerceIn(bounds.from, bounds.to)
        val high = (if (to.isFinite()) to else bounds.to).coerceIn(bounds.from, bounds.to)
        return Span(minOf(low, high), maxOf(low, high))
    }
}
