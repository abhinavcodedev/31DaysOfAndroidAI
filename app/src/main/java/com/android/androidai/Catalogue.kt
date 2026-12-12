package com.android.androidai

val catalogue = listOf(
    LocalModel("FunctionGemma 270M", 0.29, "not published"),
    LocalModel("Gemma 3 1B", 1.0, "33 tok/s · S24 Ultra"),
    LocalModel("Gemma 4 E2B", 2.58, "47 tok/s · S26 Ultra"),
    LocalModel("Gemma 4 E4B", 3.65, "18 tok/s · S26 Ultra"),
)

enum class Fit { FITS, TIGHT, NO_ROOM }

fun fitOf(model: LocalModel, device: DeviceFacts): Fit {
    if (model.fileGb * 1.2 > device.freeStorageGb) {
        return Fit.NO_ROOM
    }
    // weights + KV cache + engine ≈ 1.3 × the file
    val needGb = model.fileGb * 1.3
    return when {
        device.lowRam -> Fit.NO_ROOM
        needGb <= device.totalRamGb * 0.35 -> Fit.FITS
        needGb <= device.totalRamGb * 0.5 -> Fit.TIGHT
        else -> Fit.NO_ROOM
    }
}
