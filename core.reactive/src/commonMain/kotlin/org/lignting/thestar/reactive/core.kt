package org.lignting.thestar.reactive

class TrackingContext {
    var batchDepth: Int = 0
}

val currentContext: TrackingContext? = lazy {
    null
}