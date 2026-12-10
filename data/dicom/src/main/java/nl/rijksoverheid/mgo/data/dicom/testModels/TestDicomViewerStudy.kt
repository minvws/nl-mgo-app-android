package nl.rijksoverheid.mgo.data.dicom.testModels

import nl.rijksoverheid.mgo.data.dicom.models.DicomViewerStudy

val TEST_DICOM_VIEWER_STUDY_INSTANCE =
  DicomViewerStudy.Instance(
    uuid = "1",
    title = "Title",
    description = "Description",
    renderUrl = "https://www.google.com",
    thumbnailUrl = "https://www.google.com",
  )

val TEST_DICOM_VIEWER_STUDY_SERIE =
  DicomViewerStudy.Serie(
    uuid = "1",
    title = "Title",
    description = "Description",
    instances = listOf(TEST_DICOM_VIEWER_STUDY_INSTANCE),
  )

val TEST_DICOM_VIEWER_STUDY =
  DicomViewerStudy(
    uuid = "1",
    series =
      listOf(
        TEST_DICOM_VIEWER_STUDY_SERIE.copy(
          title = "Title 1",
          instances =
            listOf(
              TEST_DICOM_VIEWER_STUDY_INSTANCE.copy(
                title = "Title 1",
                description = "Description 1",
              ),
              TEST_DICOM_VIEWER_STUDY_INSTANCE.copy(
                title = "Title 2",
                description = "Description 2",
              ),
              TEST_DICOM_VIEWER_STUDY_INSTANCE.copy(
                title = "Title 3",
                description = "Description 3",
              ),
            ),
        ),
        TEST_DICOM_VIEWER_STUDY_SERIE.copy(
          title = "Title 2",
          instances =
            listOf(
              TEST_DICOM_VIEWER_STUDY_INSTANCE.copy(
                title = "Title 4",
                description = "Description 4",
              ),
              TEST_DICOM_VIEWER_STUDY_INSTANCE.copy(
                title = "Title 5",
                description = "Description 5",
              ),
              TEST_DICOM_VIEWER_STUDY_INSTANCE.copy(
                title = "Title 6",
                description = "Description 6",
              ),
            ),
        ),
      ),
  )

val TEST_DICOM_STUDY_MULTIPLE_FRAMES =
  TEST_DICOM_VIEWER_STUDY.copy(
    series = listOf(TEST_DICOM_VIEWER_STUDY_SERIE.copy(instances = listOf(TEST_DICOM_VIEWER_STUDY_INSTANCE.copy(numberOfFrames = 10.0)))),
  )
