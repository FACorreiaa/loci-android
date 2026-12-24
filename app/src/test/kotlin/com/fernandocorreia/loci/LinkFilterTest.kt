package com.fernandocorreia.loci

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.domain.link.OpenedLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The manifest must name every host the parser knows, or the link opens nothing. */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class LinkFilterTest {
    @Test
    fun theAppAnswersEveryLinkItCanRead() {
        val links =
            listOf(
                    "itinerary?sessionId=s hotels?sessionId=s restaurants?sessionId=s activities?sessionId=s",
                    "lists/a packs/a trips/a recents contribute t/a invite/a j/a auth/reset-password?token=t",
                    "share/a u/a friends friends/trips/a achievements profile recap/trip/a recap/year/2026 r/a",
                    "plan?q=x nearby",
                )
                .flatMap { it.split(" ") }
                .map { "loci://$it" }
        for (link in links) {
            assertNotNull("read $link", OpenedLink.parse(link))
            assertEquals(link, 1, answers(link))
        }
    }

    @Test
    fun signInsOwnReturnIsNotAPage() {
        assertEquals(0, answers("loci://oauth2redirect/apple?code=x"))
    }

    private fun answers(link: String): Int {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).addCategory(Intent.CATEGORY_BROWSABLE)
        val app = ApplicationProvider.getApplicationContext<Application>()
        return app.packageManager.queryIntentActivities(intent.setPackage(app.packageName), 0).size
    }
}
