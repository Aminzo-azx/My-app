package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
    assertEquals("My novels", appName)
  }

  @Test
  fun `split sentences handles Arabic and English punctuation`() {
    val sentences = com.example.data.local.splitSentences(
      "في البداية كان الصمت. ثم ظهر الضوء الأزرق؟\nAnd the journey began!"
    )
    assertEquals(3, sentences.size)
  }
}
