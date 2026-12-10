package nl.rijksoverheid.mgo.data.interoplab.auth

import nl.rijksoverheid.mgo.component.organization.MgoOrganization

interface GetInteroplabAuthUrl {
  suspend operator fun invoke(organization: MgoOrganization): Result<String>
}
