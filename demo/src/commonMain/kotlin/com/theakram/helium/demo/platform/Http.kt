package com.theakram.helium.demo.platform

expect suspend fun download(url: String): String

expect suspend fun downloadBytes(url: String): ByteArray
