package nl.rijksoverheid.mgo.feature.profile.home.organization

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.theme.CategoriesAdministration
import nl.rijksoverheid.mgo.component.theme.CategoriesAllergies
import nl.rijksoverheid.mgo.component.theme.CategoriesContacts
import nl.rijksoverheid.mgo.component.theme.CategoriesDevice
import nl.rijksoverheid.mgo.component.theme.CategoriesDocuments
import nl.rijksoverheid.mgo.component.theme.CategoriesLaboratory
import nl.rijksoverheid.mgo.component.theme.CategoriesLifestyle
import nl.rijksoverheid.mgo.component.theme.CategoriesMedication
import nl.rijksoverheid.mgo.component.theme.CategoriesMental
import nl.rijksoverheid.mgo.component.theme.CategoriesPlan
import nl.rijksoverheid.mgo.component.theme.CategoriesProblems
import nl.rijksoverheid.mgo.component.theme.CategoriesProcedures
import nl.rijksoverheid.mgo.component.theme.CategoriesProviders
import nl.rijksoverheid.mgo.component.theme.CategoriesVaccinations
import nl.rijksoverheid.mgo.component.theme.CategoriesVitals
import nl.rijksoverheid.mgo.component.theme.CategoriesWarning
import kotlin.math.abs

/**
 * Get the monogram of an organization name. If the name is one word, the first two letters are used.
 * If the name has multiple words, the first letter of the first two words is used.
 */
internal fun getMonogram(name: String): String {
  val words =
    name
      .split(Regex("\\s+"))
      .map { word -> word.filter { char -> char.isLetterOrDigit() } }
      .filter { word -> word.isNotEmpty() }
  val monogram =
    when {
      words.isEmpty() -> ""
      words.size == 1 -> words.first().take(2)
      else -> "${words[0].first()}${words[1].first()}"
    }
  return monogram.uppercase()
}

/**
 * Get a color from the category set for an organization. The color is based on the id, so it stays the same for an
 * organization and does not change every time the screen is shown.
 */
@Composable
internal fun MgoOrganization.getMonogramColor(): Color {
  val colors =
    with(MaterialTheme.colorScheme) {
      listOf(
        CategoriesProblems(),
        CategoriesAllergies(),
        CategoriesWarning(),
        CategoriesVaccinations(),
        CategoriesLifestyle(),
        CategoriesMental(),
        CategoriesVitals(),
        CategoriesLaboratory(),
        CategoriesProcedures(),
        CategoriesMedication(),
        CategoriesContacts(),
        CategoriesDocuments(),
        CategoriesPlan(),
        CategoriesDevice(),
        CategoriesAdministration(),
        CategoriesProviders(),
      )
    }
  return colors[abs(id.hashCode() % colors.size)]
}
