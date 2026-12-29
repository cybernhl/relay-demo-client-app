package demo.core

import kotlin.test.Test
import kotlin.test.assertTrue

class ScenariosTest {
    @Test fun scenariosCoverLoginAndWeird() {
        assertTrue(Scenarios.all.size >= 12)
        assertTrue(Scenarios.all.any { it.plain.contains("login") && it.plain.contains("password") })
        assertTrue(Scenarios.all.any { it.name.contains("怪異") })
        assertTrue(Scenarios.all.all { it.plain.isNotBlank() })
    }
}
