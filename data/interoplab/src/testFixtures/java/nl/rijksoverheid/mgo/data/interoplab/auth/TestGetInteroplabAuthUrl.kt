package nl.rijksoverheid.mgo.data.interoplab.auth

import nl.rijksoverheid.mgo.component.organization.MgoOrganization

class TestGetInteroplabAuthUrl : GetInteroplabAuthUrl {
  override suspend fun invoke(organization: MgoOrganization): Result<String> = Result.success("https://www.google.com")
}
