package nl.rijksoverheid.mgo.data.organization

import androidx.annotation.VisibleForTesting
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.db.SqlDriver
import jakarta.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.decodeToSequence
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_BGZ_DATA_SERVICE
import nl.rijksoverheid.mgo.data.organization.api.OrganizationApiClient
import timber.log.Timber
import java.io.InputStream
import javax.inject.Named
import javax.inject.Singleton
import kotlin.coroutines.CoroutineContext

@Singleton
class OrganizationRepository
  @Inject
  constructor(
    driver: SqlDriver,
    private val apiClient: OrganizationApiClient,
    @Named("supportedDataServiceIds") private val supportedDataServiceIds: List<String>,
  ) {
    private val json = Json { ignoreUnknownKeys = true }
    private val database = OrganizationsDatabase(driver)
    private val _organizationsSynced = MutableStateFlow(Result.success(false))
    val organizationsSynced = _organizationsSynced.asStateFlow()

    suspend fun sync(): Result<Unit> =
      coroutineScope {
        val organizationsJob = async { syncOrganizations() }
        val endpointsJob = async { syncEndpoints() }

        val organizationsResult = organizationsJob.await()
        val endpointsResult = endpointsJob.await()

        val result =
          runCatching {
            organizationsResult.getOrThrow()
            endpointsResult.getOrThrow()
          }
        _organizationsSynced.value = result.map { true }
        result
      }

    private fun syncOrganizations(): Result<Unit> =
      apiClient.getOrganizations().fold(
        onSuccess = { (organizations, cached) ->
          if (cached) {
            Timber.v("Got organizations from cache")
            Result.success(Unit)
          } else {
            Timber.v("Got organizations from remote")
            runCatching {
              insertOrganisationsInDb(organizations)
            }
          }
        },
        onFailure = { Result.failure(it) },
      )

    private fun syncEndpoints(): Result<Unit> =
      apiClient.getEndpoints().fold(
        onSuccess = { (endpoints, cached) ->
          if (cached) {
            Timber.v("Got endpoints from cache")
            Result.success(Unit)
          } else {
            Timber.v("Got endpoints from remote")
            runCatching {
              insertEndpointsInDb(endpoints)
            }
          }
        },
        onFailure = { Result.failure(it) },
      )

    @OptIn(ExperimentalSerializationApi::class)
    private fun insertOrganisationsInDb(organizations: InputStream) {
      var total = 0
      organizations.use { stream ->
        database.organizationQueries.transaction {
          database.organizationQueries.deleteAllOrganizations()
          json.decodeToSequence<OrganizationInsert>(stream).forEach { organization ->
            database.organizationQueries.insertOrganization(
              id = organization.id,
              displayName = organization.displayName,
              medmijId = organization.medmijId,
              addressLine = organization.addressLine,
              city = organization.city,
              dataServicesJson = json.encodeToString(organization.dataServices.orEmpty()),
              searchBlob = organization.searchBlob.normalizeText(),
            )
            total++
          }
        }
        Timber.v("Done inserting: $total organizations in the database")
      }
    }

    @OptIn(ExperimentalSerializationApi::class)
    private fun insertEndpointsInDb(endpoints: InputStream) {
      database.organizationQueries.transaction {
        database.organizationQueries.deleteAllEndpoints()
        val decodedEndpoints: Map<String, String> = json.decodeFromStream(endpoints)
        for ((id, url) in decodedEndpoints) {
          database.organizationQueries.insertEndpoint(
            id = id,
            url = url,
          )
        }
        Timber.v("Done inserting: ${decodedEndpoints.size} endpoints in the database")
      }
    }

    fun search(
      query: String,
      context: CoroutineContext,
    ): Flow<List<MgoOrganization>> =
      database.organizationQueries
        .searchOrganizations(query.toFts5Query())
        .asFlow()
        .mapToList(context)
        .map { searchResults ->
          searchResults.map { searchResult ->
            Organization(
              id = searchResult.id ?: "",
              medmijId = searchResult.medmijId,
              displayName = searchResult.displayName ?: "",
              searchBlob = searchResult.searchBlob ?: "",
              addressLine = searchResult.addressLine ?: "",
              city = searchResult.city,
              added = searchResult.added != 0L,
              dataServices = searchResult.dataServicesJson?.let { json.decodeFromString(it) },
              permission = searchResult.permission != 0L,
            )
          }
        }.map { organizations ->
          organizations.map { organization ->
            organization.toMgoOrganization(
              supportedDataServiceIds = supportedDataServiceIds,
              getEndpoint = { id ->
                database
                  .organizationQueries
                  .getEndpointById(id)
                  .executeAsOneOrNull()
                  ?.url
              },
            )
          }
        }

    fun hasSavedOrganizations(): Boolean =
      database.organizationQueries
        .getSavedOrganizations()
        .executeAsList()
        .isNotEmpty()

    fun getSaved(context: CoroutineContext): Flow<List<MgoOrganization>> =
      database.organizationQueries
        .getSavedOrganizations()
        .asFlow()
        .mapToList(context)
        .map { searchResults ->
          searchResults.map { searchResult ->
            Organization(
              id = searchResult.id ?: "",
              medmijId = searchResult.medmijId,
              displayName = searchResult.displayName ?: "",
              searchBlob = searchResult.searchBlob ?: "",
              addressLine = searchResult.addressLine ?: "",
              city = searchResult.city,
              added = searchResult.added != 0L,
              dataServices = searchResult.dataServicesJson?.let { json.decodeFromString(it) },
              permission = searchResult.permission != 0L,
            )
          }
        }.map { organizations ->
          organizations.map { organization ->
            organization.toMgoOrganization(
              supportedDataServiceIds = supportedDataServiceIds,
              getEndpoint = { id ->
                database
                  .organizationQueries
                  .getEndpointById(id)
                  .executeAsOneOrNull()
                  ?.url
              },
            )
          }
        }

    fun save(organizationId: String) {
      database.organizationQueries.insertSavedOrganization(organizationId)
    }

    fun updatePermission(
      organizationName: String,
      permission: Boolean,
    ) {
      database.organizationQueries.updateOrganizationPermission(
        permission = if (permission) 1L else 0L,
        displayName = organizationName,
      )
    }

    fun delete(organizationId: String) {
      database.organizationQueries.deleteSavedOrganization(organizationId)
    }

    fun deleteAllSaved() {
      database.organizationQueries.deleteAllSavedOrganizations()
    }

    /**
     * Only for testing purposes so we can quickly add and save a organization to the database.
     */
    @VisibleForTesting
    fun addAndSave(organization: MgoOrganization) {
      val dataService = listOf(Organization.DataService(id = TEST_BGZ_DATA_SERVICE.id, authEndpointId = "1", tokenEndpointId = "1", resourceEndpointId = "1"))
      database.organizationQueries.insertOrganization(
        id = organization.id,
        medmijId = organization.medMijId,
        displayName = organization.name,
        addressLine = organization.address,
        city = organization.city,
        dataServicesJson = json.encodeToString(dataService),
        searchBlob = null,
      )
      database.organizationQueries.insertEndpoint(id = "1", url = "")
      save(organization.id)
    }
  }
