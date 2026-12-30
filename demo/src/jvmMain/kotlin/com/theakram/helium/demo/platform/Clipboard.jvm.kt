package com.theakram.helium.demo.platform

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

actual suspend fun writeClipboard(text: String) {
    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
}
