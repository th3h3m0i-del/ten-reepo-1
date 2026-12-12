package com.bosz.drawui.core.analysis_ocr

import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

fun createBundledOcrProbe() =
    TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
