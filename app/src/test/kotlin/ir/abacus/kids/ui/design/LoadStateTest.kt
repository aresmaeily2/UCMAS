package ir.abacus.kids.ui.design

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class LoadStateTest {
    @Test
    fun success_wraps_value() = runTest {
        assertEquals(LoadState.Success(42), loadCatching { 42 })
    }

    @Test
    fun success_allows_null_value() = runTest {
        val s = loadCatching<String?> { null }
        assertTrue(s is LoadState.Success)
        assertEquals(null, (s as LoadState.Success).value)
    }

    @Test
    fun exception_becomes_failure() = runTest {
        val s = loadCatching<Int> { throw IllegalStateException("db closed") }
        assertTrue(s is LoadState.Failure)
        assertEquals("db closed", (s as LoadState.Failure).cause.message)
    }

    @Test
    fun cancellation_is_rethrown_not_failure() = runTest {
        try {
            loadCatching<Int> { throw CancellationException("left screen") }
            fail("cancellation must propagate")
        } catch (e: CancellationException) {
            assertEquals("left screen", e.message)
        }
    }
}
