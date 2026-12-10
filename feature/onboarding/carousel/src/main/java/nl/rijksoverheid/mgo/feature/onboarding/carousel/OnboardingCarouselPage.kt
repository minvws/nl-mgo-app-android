package nl.rijksoverheid.mgo.feature.onboarding.carousel

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import nl.rijksoverheid.mgo.component.mgo.R as MgoR
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

internal data class OnboardingCarouselPage(
  @StringRes val headingRes: Int,
  @StringRes val subheadingRes: Int,
  @DrawableRes val illustrationRes: Int,
)

internal val onboardingCarouselPages =
  listOf(
    OnboardingCarouselPage(
      headingRes = CopyR.string.onboarding_heading_1,
      subheadingRes = CopyR.string.onboarding_subheading_1,
      illustrationRes = MgoR.drawable.illustration_search_process,
    ),
    OnboardingCarouselPage(
      headingRes = CopyR.string.onboarding_heading_2,
      subheadingRes = CopyR.string.onboarding_subheading_2,
      illustrationRes = MgoR.drawable.illustration_emptystate,
    ),
    OnboardingCarouselPage(
      headingRes = CopyR.string.onboarding_heading_3,
      subheadingRes = CopyR.string.onboarding_subheading_3,
      illustrationRes = MgoR.drawable.illustration_providers,
    ),
  )
