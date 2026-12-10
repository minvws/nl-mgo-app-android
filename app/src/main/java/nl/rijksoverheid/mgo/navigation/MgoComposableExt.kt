package nl.rijksoverheid.mgo.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDeepLink
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import nl.rijksoverheid.mgo.component.mgo.navigation.mgoComposable
import nl.rijksoverheid.mgo.component.mgo.navigation.mgoComposableDialog
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup
import nl.rijksoverheid.mgo.feature.dashboard.uiSchema.JsonNavType
import kotlin.reflect.KType
import kotlin.reflect.typeOf

val mgoComposableExtTypeMap: Map<KType, @JvmSuppressWildcards NavType<*>>
  get() =
    mapOf(
      typeOf<MgoOrganization?>() to
        JsonNavType(
          MgoOrganization::class.java,
          MgoOrganization
            .serializer(),
        ),
      typeOf<MgoOrganization>() to
        JsonNavType(
          MgoOrganization::class.java,
          MgoOrganization
            .serializer(),
        ),
      typeOf<HealthCategoryGroup.HealthCategory>() to
        JsonNavType(HealthCategoryGroup.HealthCategory::class.java, HealthCategoryGroup.HealthCategory.serializer()),
      typeOf<DicomViewerStudy.Instance>() to
        JsonNavType(DicomViewerStudy.Instance::class.java, DicomViewerStudy.Instance.serializer()),
    )

/**
 * Use to show a screen in a navigation.
 */
inline fun <reified T : Any> NavGraphBuilder.mgoComposableExt(
  deepLinks: List<NavDeepLink> = emptyList(),
  animate: Boolean = true,
  noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) = mgoComposable<T>(
  deepLinks = deepLinks,
  animate = animate,
  typeMap = mgoComposableExtTypeMap,
  content = content,
)

/**
 * Use to show a screen as a dialog in a navigation. Unlike a regular screen, a dialog destination is rendered
 * in its own window, on top of the entire activity (including things like the dashboard's bottom bar) regardless
 * of where in the nav graph hierarchy it is registered.
 */
inline fun <reified T : Any> NavGraphBuilder.mgoComposableDialogExt(
  deepLinks: List<NavDeepLink> = emptyList(),
  noinline content: @Composable (NavBackStackEntry) -> Unit,
) = mgoComposableDialog<T>(
  deepLinks = deepLinks,
  typeMap = mgoComposableExtTypeMap,
  content = content,
)
