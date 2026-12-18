package io.github.prateekthakur272.xenora.data.telegram

import org.drinkless.tdlib.TdApi
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.jar.JarFile

/** Fails when the bundled TDLib has an `Update*` class that is neither handled nor listed as passthrough. */
class UpdateCoverageTest {
    @Test
    fun everyTdlibUpdateIsAccountedFor() {
        val jarPath = TdApi::class.java.protectionDomain.codeSource.location.toURI()
        val all = JarFile(java.io.File(jarPath)).use { jar ->
            jar.entries().asSequence()
                .map { it.name }
                .filter { it.startsWith("org/drinkless/tdlib/TdApi\$Update") && it.endsWith(".class") }
                .map { it.removeSuffix(".class").replace('/', '.') }
                .filter { !it.endsWith("\$Updates") }
                .map { Class.forName(it) }
                .filter { it != TdApi.Update::class.java && TdApi.Update::class.java.isAssignableFrom(it) }
                .toList()
        }
        assertTrue("TDLib jar scan found no updates", all.size > 100)

        val known = TelegramStore().handledUpdateClasses + PASSTHROUGH_UPDATES
        val missing = all.filter { it !in known }.map { it.simpleName }
        assertTrue("Unhandled TDLib updates: $missing", missing.isEmpty())

        val both = TelegramStore().handledUpdateClasses.intersect(PASSTHROUGH_UPDATES)
        assertTrue("Both handled and passthrough: $both", both.isEmpty())
    }
}
