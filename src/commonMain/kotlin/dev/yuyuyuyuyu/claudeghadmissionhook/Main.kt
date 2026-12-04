package dev.yuyuyuyuyu.claudeghadmissionhook

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.posix.EINTR
import platform.posix.STDIN_FILENO
import platform.posix.errno
import platform.posix.read

private const val READ_SIZE = 65536

fun main() {
    readStandardInput()?.let { respond(input = it) }?.let { print(it) }
}

@OptIn(ExperimentalForeignApi::class)
private fun readStandardInput(): ByteArray? {
    val chunks = mutableListOf<ByteArray>()
    val buffer = ByteArray(READ_SIZE)
    var count: Long
    do {
        count = buffer.usePinned { read(STDIN_FILENO, it.addressOf(0), READ_SIZE.toULong()) }
        if (count > 0) chunks += buffer.copyOf(count.toInt())
    } while (count > 0 || (count < 0 && errno == EINTR))
    return if (count < 0) null else join(chunks)
}

private fun join(chunks: List<ByteArray>): ByteArray {
    val all = ByteArray(chunks.sumOf { it.size })
    var offset = 0
    for (chunk in chunks) {
        chunk.copyInto(all, offset)
        offset += chunk.size
    }
    return all
}
