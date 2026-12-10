package nl.rijksoverheid.mgo.feature.localisation.manual

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCard
import nl.rijksoverheid.mgo.component.mgo.MgoListItemCardPosition
import nl.rijksoverheid.mgo.component.organization.MgoOrganization
import nl.rijksoverheid.mgo.component.organization.TEST_MGO_ORGANIZATION
import nl.rijksoverheid.mgo.component.theme.CategoriesRijkslint
import nl.rijksoverheid.mgo.component.theme.LabelsInvert
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.component.theme.SeparatorsSecondary
import nl.rijksoverheid.mgo.component.theme.SymbolsPrimary
import androidx.compose.ui.graphics.lerp as lerpColor
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun ManualLocalisationScreenListItemCard(
  position: MgoListItemCardPosition,
  organization: MgoOrganization,
  onSelectOrganization: (organization: MgoOrganization, selected: Boolean) -> Unit,
  added: Boolean,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val trailing = organization.getTrailing()
  MgoListItemCard(
    modifier = modifier,
    position = position,
    headline = organization.name,
    supporting = organization.address,
    trailing = trailing?.let { stringResource(it) },
    trailingContent =
      if (trailing == null) {
        {
          PlusToCheckIcon(
            modifier =
              Modifier.semantics {
                role = Role.Checkbox
                toggleableState = if (added) ToggleableState.On else ToggleableState.Off
              },
            checked = added,
          )
        }
      } else {
        null
      },
    onClick =
      if (trailing == null) {
        {
          ViewCompat.performHapticFeedback(view, HapticFeedbackConstantsCompat.CLOCK_TICK)
          onSelectOrganization(organization, !added)
        }
      } else {
        null
      },
    disabled = trailing != null,
  )
}

@Composable
private fun PlusToCheckIcon(
  checked: Boolean,
  modifier: Modifier = Modifier,
) {
  val fill = MaterialTheme.colorScheme.CategoriesRijkslint()
  val check = MaterialTheme.colorScheme.LabelsInvert()
  val ring = MaterialTheme.colorScheme.SeparatorsSecondary()
  val plus = MaterialTheme.colorScheme.SymbolsPrimary()
  val transition = updateTransition(targetState = checked, label = "checkbox")
  val morph by transition.animateFloat(
    transitionSpec = { tween(durationMillis = 140, easing = FastOutSlowInEasing) },
    label = "morph",
  ) { selected -> if (selected) 1f else 0f }
  val fade by transition.animateFloat(
    transitionSpec = { tween(durationMillis = 100, easing = FastOutSlowInEasing) },
    label = "fade",
  ) { selected -> if (selected) 1f else 0f }
  val mark = lerpColor(plus, check, fade)
  val scale = remember { Animatable(1f) }
  var isInitialComposition by remember { mutableStateOf(true) }

  LaunchedEffect(checked) {
    if (isInitialComposition) {
      isInitialComposition = false
      return@LaunchedEffect
    }
    if (checked) {
      scale.snapTo(0.72f)
      scale.animateTo(
        targetValue = 1.22f,
        animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing),
      )
      scale.animateTo(
        targetValue = 1f,
        animationSpec =
          spring(
            dampingRatio = 0.38f,
            stiffness = 280f,
          ),
      )
    } else {
      scale.snapTo(0.86f)
      scale.animateTo(
        targetValue = 1f,
        animationSpec =
          spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
          ),
      )
    }
  }

  Box(
    modifier = modifier.size(40.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(
      modifier =
        Modifier
          .size(32.dp)
          .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
          },
    ) {
      val unit = size.minDimension / 32f
      val center = Offset(16f * unit, 16f * unit)
      drawCircle(color = fill.copy(alpha = morph), radius = 16f * unit, center = center)
      drawCircle(
        color = ring.copy(alpha = 1f - fade),
        radius = 15f * unit,
        center = center,
        style = Stroke(width = 2f * unit),
      )
      drawLine(
        color = mark,
        start = Offset(lerp(10f, 8.75f, morph) * unit, lerp(16f, 16.5f, morph) * unit),
        end = Offset(lerp(22f, 13.55f, morph) * unit, lerp(16f, 21.2f, morph) * unit),
        strokeWidth = 2f * unit,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = mark,
        start = Offset(lerp(16f, 13.55f, morph) * unit, lerp(10f, 21.2f, morph) * unit),
        end = Offset(lerp(16f, 23.15f, morph) * unit, lerp(22f, 10.9f, morph) * unit),
        strokeWidth = 2f * unit,
        cap = StrokeCap.Round,
      )
    }
  }
}

@StringRes
private fun MgoOrganization.getTrailing(): Int? {
  val dataServices = this.dataServices
  return when {
    dataServices == null ||
      dataServices.all { dataService ->
        !dataService.isSupported
      } -> CopyR.string.search_organization_not_participating

    else -> null
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationScreenListItemCardPreview() {
  MgoTheme {
    ManualLocalisationScreenListItemCard(
      position = MgoListItemCardPosition.SINGLE,
      organization = TEST_MGO_ORGANIZATION,
      onSelectOrganization = { _, _ -> },
      modifier = Modifier.padding(16.dp),
      added = false,
    )
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationScreenListItemCardAddedPreview() {
  MgoTheme {
    ManualLocalisationScreenListItemCard(
      position = MgoListItemCardPosition.SINGLE,
      organization = TEST_MGO_ORGANIZATION,
      onSelectOrganization = { _, _ -> },
      modifier = Modifier.padding(16.dp),
      added = true,
    )
  }
}

@PreviewLightDark
@Composable
internal fun ManualLocalisationScreenListItemCardNotSupportedPreview() {
  MgoTheme {
    ManualLocalisationScreenListItemCard(
      position = MgoListItemCardPosition.SINGLE,
      organization = TEST_MGO_ORGANIZATION.copy(dataServices = null),
      onSelectOrganization = { _, _ -> },
      modifier = Modifier.padding(16.dp),
      added = false,
    )
  }
}
