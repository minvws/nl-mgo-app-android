package nl.rijksoverheid.mgo.navigation.dashboard

import kotlinx.serialization.Serializable
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy
import nl.rijksoverheid.mgo.data.hcimParser.mgoResource.MgoResourceReferenceId
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryGroup

/**
 * Represents all navigation destinations in the dashboard (the screen that shows the bottom bar).
 */
sealed class DashboardNavigation {
  @Serializable
  data object Root

  @Serializable
  data object BottomBar

  @Serializable
  sealed class Overview {
    @Serializable
    data object Root : Overview()

    @Serializable
    data object Home : Overview()

    @Serializable
    data class HealthCareCategory(
      val category: HealthCategoryGroup.HealthCategory,
    ) : Overview()

    @Serializable
    data class UiSchema(
      val organization: MgoOrganization,
      val referenceId: MgoResourceReferenceId,
      val isSummary: Boolean,
    ) : Overview()

    @Serializable
    data class DicomViewerFullScreen(
      val organization: MgoOrganization,
      val selectedInstance: DicomViewerStudy.Instance,
      val dataServiceId: String,
    ) : Overview()
  }

  @Serializable
  sealed class MedicalRecord {
    @Serializable
    data object Root : MedicalRecord()

    @Serializable
    data object Home : MedicalRecord()

    @Serializable
    data class HealthCareCategory(
      val category: HealthCategoryGroup.HealthCategory,
    ) : MedicalRecord()

    @Serializable
    data class UiSchema(
      val organization: MgoOrganization,
      val referenceId: MgoResourceReferenceId,
      val isSummary: Boolean,
    ) : MedicalRecord()

    @Serializable
    data class DicomViewerFullScreen(
      val organization: MgoOrganization,
      val selectedInstance: DicomViewerStudy.Instance,
      val dataServiceId: String,
    ) : MedicalRecord()
  }

  @Serializable
  sealed class Profile {
    @Serializable
    data object Root : Profile()

    @Serializable
    data object Home : Profile()

    @Serializable
    data object Organizations : Profile()

    @Serializable
    data class Organization(
      val organization: MgoOrganization,
    ) : Profile()

    @Serializable
    data object Display : Profile()

    @Serializable
    data object Security : Profile()

    @Serializable
    data object Advanced : Profile()

    @Serializable
    sealed class About : Profile() {
      @Serializable
      data object Home : About()

      @Serializable
      data object Versions : About()

      @Serializable
      data object Safety : About()

      @Serializable
      data object OpenSource : About()

      @Serializable
      data object Accessibility : About()
    }
  }
}
