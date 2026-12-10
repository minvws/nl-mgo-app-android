package nl.rijksoverheid.mgo.component.pdf

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.DetailsLink
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.HealthUiGroupChildren
import nl.rijksoverheid.mgo.data.hcimParser.uiSchema.models.UiElement
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(sdk = [34])
@RunWith(RobolectricTestRunner::class)
class MgoPdfTest {
  private val context = ApplicationProvider.getApplicationContext<Context>()
  private val detailsLink = DetailsLink(id = "1", label = "Bekijk alle gegevens")

  @Test
  fun testDetailsLinkIsNotAddedAsGroup() {
    // Then: A link to the details is not shown in a pdf
    assertNull((detailsLink as HealthUiGroupChildren).toGroups(context))
  }

  @Test
  fun testDetailsLinkIsNotAddedAsRow() {
    // Then: A link to the details is not shown in a pdf
    assertNull((detailsLink as UiElement).toGroups(context))
  }
}
