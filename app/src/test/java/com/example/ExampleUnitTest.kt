package com.example

import com.example.core.model.BreathingPatternConfig
import com.example.core.model.BreathingPatternType
import com.example.core.security.SecurityManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun testBreathingPatternCycles() {
    val box = BreathingPatternConfig.Box
    assertEquals(16, box.totalCycleSeconds)
    assertEquals(4, box.phases.size)

    val calm = BreathingPatternConfig.Calm
    assertEquals(10, calm.totalCycleSeconds)
    assertEquals(2, calm.phases.size)
  }

  @Test
  fun testSecurityManagerPinHash() {
    val pin = "1234"
    val hash = SecurityManager.hashPin(pin)
    assertTrue(SecurityManager.verifyPin("1234", hash))
    assertTrue(!SecurityManager.verifyPin("9999", hash))
  }
}

