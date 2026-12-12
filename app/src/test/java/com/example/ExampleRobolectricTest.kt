package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.creative.Primitive3DType
import com.example.creative.Scene3DSpec
import com.example.creative.Studio3DEngine
import com.example.system.AdbCommandDisposition
import com.example.system.AdbShellExecutor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Aextra AI", appName)
  }

  @Test
  fun `save 3d bundle writes obj and blender script into app filesDir`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val spec = Scene3DSpec(
      sceneTitle = "Robolectric Crystal",
      primitive = Primitive3DType.CRYSTAL_CORE,
      physicsBounceEnabled = true
    )
    val result = Studio3DEngine.save3DBundle(context, spec)
    assertTrue(result.isSuccess)
    val exportDir = File(context.filesDir, "exports_3d/robolectric_crystal")
    assertTrue(File(exportDir, "robolectric_crystal.obj").exists())
    assertTrue(File(exportDir, "robolectric_crystal_blender.py").exists())
  }

  @Test
  fun `adb validator works cleanly inside android runtime`() {
    val safe = AdbShellExecutor.validateCommand("getprop ro.product.model")
    assertEquals(AdbCommandDisposition.SAFE_LOCAL_SANDBOX, safe.disposition)
  }
}
