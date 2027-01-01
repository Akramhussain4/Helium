package com.theakram.helium.benchmarks

import java.lang.management.ManagementFactory

private val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean

internal actual fun allocatedBytes(): Long = threads.getThreadAllocatedBytes(Thread.currentThread().id)
