package nl.rijksoverheid.mgo.component.healthCategories

import androidx.annotation.DrawableRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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
import nl.rijksoverheid.mgo.data.healthCategories.models.HealthCategoryIcon

@DrawableRes
fun HealthCategoryIcon.getDrawable() =
  when (this) {
    "health_cross" -> R.drawable.ic_category_problems
    "allergy" -> R.drawable.ic_category_allergies
    "emergency_home" -> R.drawable.ic_category_alerts
    "syringe" -> R.drawable.ic_category_vaccinations
    "nutrition" -> R.drawable.ic_category_lifestyle
    "psychology" -> R.drawable.ic_category_mental_wellbeing
    "vital_signs" -> R.drawable.ic_category_measurements
    "labs" -> R.drawable.ic_category_lab_results
    "medical_services" -> R.drawable.ic_category_treatments
    "pill" -> R.drawable.ic_category_medication
    "calendar_today" -> R.drawable.ic_category_appointments
    "folder" -> R.drawable.ic_category_documents
    "patient_list" -> R.drawable.ic_category_plans
    "health_and_safety" -> R.drawable.ic_category_medical_devices
    "medical_information" -> R.drawable.ic_category_patient
    "group" -> R.drawable.ic_category_care_team
    else -> R.drawable.ic_category_problems
  }

@Composable
fun HealthCategoryIcon.getColor() =
  when (this) {
    "health_cross" -> MaterialTheme.colorScheme.CategoriesProblems()
    "allergy" -> MaterialTheme.colorScheme.CategoriesAllergies()
    "emergency_home" -> MaterialTheme.colorScheme.CategoriesWarning()
    "syringe" -> MaterialTheme.colorScheme.CategoriesVaccinations()
    "nutrition" -> MaterialTheme.colorScheme.CategoriesLifestyle()
    "psychology" -> MaterialTheme.colorScheme.CategoriesMental()
    "vital_signs" -> MaterialTheme.colorScheme.CategoriesVitals()
    "labs" -> MaterialTheme.colorScheme.CategoriesLaboratory()
    "medical_services" -> MaterialTheme.colorScheme.CategoriesProcedures()
    "pill" -> MaterialTheme.colorScheme.CategoriesMedication()
    "calendar_today" -> MaterialTheme.colorScheme.CategoriesContacts()
    "folder" -> MaterialTheme.colorScheme.CategoriesDocuments()
    "patient_list" -> MaterialTheme.colorScheme.CategoriesPlan()
    "health_and_safety" -> MaterialTheme.colorScheme.CategoriesDevice()
    "medical_information" -> MaterialTheme.colorScheme.CategoriesAdministration()
    "group" -> MaterialTheme.colorScheme.CategoriesProviders()
    else -> MaterialTheme.colorScheme.CategoriesProblems()
  }
