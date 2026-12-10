package nl.rijksoverheid.mgo.data.healthCategories.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

typealias HealthCategoryStringResource = String
typealias HealthCategoryProfile = String
typealias HealthCategoryId = String
typealias HealthCategoryIcon = String
typealias HealthSubcategoryId = String

@Serializable
data class HealthCategoryGroup(
  val id: String,
  val heading: HealthCategoryStringResource,
  val categories: List<HealthCategory>,
) {
  @Serializable
  @Parcelize
  data class HealthCategory(
    val id: HealthCategoryId,
    val icon: HealthCategoryIcon,
    val heading: HealthCategoryStringResource,
    val description: HealthCategoryStringResource,
    @SerialName("short_description") val shortDescription: HealthCategoryStringResource,
    val subcategories: List<Subcategory>,
  ) : Parcelable {
    val profiles: List<String>
      get() = subcategories.flatMap { subcategory -> subcategory.profiles }

    @Serializable
    @Parcelize
    data class Subcategory(
      val id: HealthSubcategoryId,
      val heading: HealthCategoryStringResource,
      val profiles: List<String>,
    ) : Parcelable
  }
}

val TEST_HEALTH_CATEGORY_PROBLEMS =
  HealthCategoryGroup.HealthCategory(
    id = "problems",
    icon = "health_cross",
    heading = "hc_problems.heading",
    description = "hc_problems.description",
    shortDescription = "hc_problems.short_description",
    subcategories =
      listOf(
        HealthCategoryGroup.HealthCategory.Subcategory(
          id = "medical_complaints",
          heading = "zib_problem.heading",
          profiles = listOf("http://nictiz.nl/fhir/StructureDefinition/zib-Problem"),
        ),
      ),
  )

val TEST_HEALTH_CATEGORY_ALLERGIES =
  HealthCategoryGroup.HealthCategory(
    id = "allergies",
    icon = "allergy",
    heading = "hc_allergies.heading",
    description = "hc_allergies.description",
    shortDescription = "hc_allergies.short_description",
    subcategories =
      listOf(
        HealthCategoryGroup.HealthCategory.Subcategory(
          id = "allergies_intolerances",
          heading = "zib_allergy_intolerance.heading",
          profiles = listOf("http://nictiz.nl/fhir/StructureDefinition/zib-AllergyIntolerance"),
        ),
      ),
  )

val TEST_HEALTH_CATEGORY_LIFESTYLE =
  HealthCategoryGroup.HealthCategory(
    id = "lifestyle",
    icon = "nutrition",
    heading = "hc_lifestyle.heading",
    description = "hc_lifestyle.description",
    shortDescription = "hc_lifestyle.short_description",
    subcategories =
      listOf(
        HealthCategoryGroup.HealthCategory.Subcategory(
          id = "living_conditions",
          heading = "zib_living_situation.heading",
          profiles = listOf("http://nictiz.nl/fhir/StructureDefinition/zib-LivingSituation"),
        ),
        HealthCategoryGroup.HealthCategory.Subcategory(
          id = "drug_use",
          heading = "zib_drug_use.heading",
          profiles = listOf("http://nictiz.nl/fhir/StructureDefinition/zib-DrugUse"),
        ),
        HealthCategoryGroup.HealthCategory.Subcategory(
          id = "alcohol_use",
          heading = "zib_alcohol_use.heading",
          profiles = listOf("http://nictiz.nl/fhir/StructureDefinition/zib-AlcoholUse"),
        ),
        HealthCategoryGroup.HealthCategory.Subcategory(
          id = "tobacco_use",
          heading = "zib_tobacco_use.heading",
          profiles = listOf("http://nictiz.nl/fhir/StructureDefinition/zib-TobaccoUse"),
        ),
        HealthCategoryGroup.HealthCategory.Subcategory(
          id = "nutrition_advice",
          heading = "zib_nutrition_advice.heading",
          profiles = listOf("http://nictiz.nl/fhir/StructureDefinition/zib-NutritionAdvice"),
        ),
      ),
  )

val TEST_HEALTH_CATEGORY_MEDICATION =
  HealthCategoryGroup.HealthCategory(
    id = "medication",
    icon = "pill",
    heading = "hc_medication.heading",
    description = "hc_medication.description",
    shortDescription = "hc_medication.short_description",
    subcategories =
      listOf(
        HealthCategoryGroup.HealthCategory.Subcategory(
          id = "current_medication",
          heading = "zib_medication_use.heading",
          profiles = listOf("http://nictiz.nl/fhir/StructureDefinition/zib-MedicationUse"),
        ),
        HealthCategoryGroup.HealthCategory.Subcategory(
          id = "medication_agreements",
          heading = "zib_medication_agreement.heading",
          profiles = listOf("http://nictiz.nl/fhir/StructureDefinition/zib-MedicationAgreement"),
        ),
        HealthCategoryGroup.HealthCategory.Subcategory(
          id = "medication_administration_plan",
          heading = "zib_administration_agreement.heading",
          profiles = listOf("http://nictiz.nl/fhir/StructureDefinition/zib-AdministrationAgreement"),
        ),
      ),
  )

val TEST_HEALTH_CATEGORY_GROUP_HEALTH =
  HealthCategoryGroup(
    id = "health",
    heading = "mhc_health.heading",
    categories =
      listOf(
        TEST_HEALTH_CATEGORY_PROBLEMS,
        TEST_HEALTH_CATEGORY_ALLERGIES,
      ),
  )
