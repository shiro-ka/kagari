package dev.dimension.flare.common

public object KagariTrace {
    public var sink: ((String) -> Unit)? = null

    internal inline fun log(message: () -> String) {
        sink?.invoke(message())
    }
}
