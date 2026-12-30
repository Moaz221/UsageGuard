package com.example.usageguard

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.airbnb.lottie.LottieCompositionFactory
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.BufferedReader

/** أنيميشن اللودينج: موجود، بيتقرأ، ومفيهوش نص إنجليزي */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LoadingAssetTest {

    private val app: Application get() = RuntimeEnvironment.getApplication()

    @Test
    fun loadingAnimationLoadsAndHasNoEnglishText() {
        val result = LottieCompositionFactory.fromRawResSync(app, R.raw.loading)
        val composition = result.value
        assertNotNull("ملف اللودينج مش بيتقرأ", composition)
        assertTrue("الأنيميشن فاضي", composition!!.layers.isNotEmpty())

        val json = app.resources.openRawResource(R.raw.loading)
            .bufferedReader().use(BufferedReader::readText)
        assertTrue("لسه فيه كلمة LOADING جوه الأنيميشن", !json.contains("LOADING"))
    }
}
