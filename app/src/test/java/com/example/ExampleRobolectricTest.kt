package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.location.LocationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Geo Reminders", appName)
  }

  @Test
  fun `calculate geographical distance handles range precisely`() {
    // Distance between Eiffel Tower (48.8584, 2.2945) and Louvre (48.8606, 2.3376) is roughly 3.16 km (3160 meters)
    val distance = LocationUtils.calculateDistance(48.8584, 2.2945, 48.8606, 2.3376)
    
    // Verify that the distance is calculated with within a reasonable threshold (approx 3100m to 3300m)
    assertTrue("Distance is $distance meters", distance in 3100f..3300f)
  }

  @Test
  fun `distance is zero for identical coordinates`() {
    val distance = LocationUtils.calculateDistance(48.8530, 2.3499, 48.8530, 2.3499)
    assertEquals(0f, distance, 0.01f)
  }
}
