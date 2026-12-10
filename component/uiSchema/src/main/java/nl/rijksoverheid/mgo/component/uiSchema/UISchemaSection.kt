package nl.rijksoverheid.mgo.component.uiSchema

sealed class UISchemaSection {
  data class UISchemaSectionCard(
    val heading: String?,
    val rows: List<UISchemaRows>,
  ) : UISchemaSection()

  data class UISchemaDicomViewer(
    val url: String,
  ) : UISchemaSection()
}
