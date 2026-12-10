package nl.rijksoverheid.mgo.component.mgo

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults.contentColor
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import nl.rijksoverheid.mgo.component.theme.ActionsGhostText
import nl.rijksoverheid.mgo.component.theme.ActionsSolidBackground
import nl.rijksoverheid.mgo.component.theme.ActionsSolidText
import nl.rijksoverheid.mgo.component.theme.ActionsTonalBackground
import nl.rijksoverheid.mgo.component.theme.ActionsTonalText
import nl.rijksoverheid.mgo.component.theme.BackgroundsTertiary
import nl.rijksoverheid.mgo.component.theme.LabelsSecondary
import nl.rijksoverheid.mgo.component.theme.MgoTheme
import nl.rijksoverheid.mgo.framework.copy.R as CopyR

@Composable
fun MgoButton(
  buttonText: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  buttonTheme: MgoButtonTheme = MgoButtonTheme.SOLID,
  buttonSize: MgoButtonSize = MgoButtonSize.MEDIUM,
  isLoading: Boolean = false,
  @DrawableRes icon: Int? = null,
  iconSize: Dp = 22.dp,
  tintIcon: Boolean = true,
) {
  val backgroundColor = buttonTheme.getBackgroundColor()
  val buttonColors =
    ButtonDefaults.buttonColors(
      containerColor = backgroundColor,
      contentColor = buttonTheme.getContentColor(),
    )
  val verticalPadding = buttonSize.getVerticalPadding()
  val buttonHeight = buttonSize.getButtonHeight()
  val horizontalPadding = buttonSize.getHorizontalPadding()
  if (backgroundColor == Color.Transparent) {
    TextButton(
      modifier = modifier.heightIn(min = buttonSize.getButtonHeight()),
      contentPadding = PaddingValues(vertical = verticalPadding, horizontal = horizontalPadding),
      content = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (isLoading) {
            LoadingButtonContent(contentColor)
          } else {
            IdleButtonContent(
              buttonText = buttonText,
              icon = icon,
              iconSize = iconSize,
              tintIcon = tintIcon,
            )
          }
        }
      },
      onClick = {
        if (!isLoading) {
          onClick()
        }
      },
      colors = buttonColors,
    )
  } else {
    Button(
      modifier = modifier.heightIn(min = buttonHeight),
      contentPadding = PaddingValues(vertical = verticalPadding, horizontal = horizontalPadding),
      content = {
        if (isLoading) {
          LoadingButtonContent(buttonTheme.getContentColor())
        } else {
          IdleButtonContent(
            buttonText = buttonText,
            icon = icon,
            iconSize = iconSize,
            tintIcon = tintIcon,
          )
        }
      },
      onClick = {
        if (!isLoading) {
          onClick()
        }
      },
      colors = buttonColors,
    )
  }
}

@Composable
private fun LoadingButtonContent(
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    CircularProgressIndicator(
      modifier = Modifier.size(22.dp),
      strokeWidth = 3.dp,
      trackColor = contentColor.copy(alpha = 0.5f),
      color = contentColor,
    )
    Text(
      modifier = Modifier.padding(start = 8.dp),
      text = stringResource(CopyR.string.common_loading),
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun IdleButtonContent(
  buttonText: String,
  @DrawableRes icon: Int?,
  iconSize: Dp,
  tintIcon: Boolean,
  modifier: Modifier = Modifier,
) {
  Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    if (icon != null) {
      // Use a fixed size, so the icon never changes the height of the button
      Icon(
        modifier = Modifier.padding(end = 8.dp).size(iconSize),
        painter = painterResource(icon),
        contentDescription = null,
        // Use the color of the button text, unless the icon has its own colors (like a logo)
        tint = if (tintIcon) LocalContentColor.current else Color.Unspecified,
      )
    }

    Text(
      text = buttonText,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Bold,
    )
  }
}

enum class MgoButtonTheme {
  SOLID,
  TONAL,
  GHOST,
  DISABLED,
}

enum class MgoButtonSize {
  SMALL,
  MEDIUM,
}

@Composable
private fun MgoButtonTheme.getBackgroundColor(): Color =
  when (this) {
    MgoButtonTheme.SOLID -> MaterialTheme.colorScheme.ActionsSolidBackground()
    MgoButtonTheme.TONAL -> MaterialTheme.colorScheme.ActionsTonalBackground()
    MgoButtonTheme.GHOST -> Color.Transparent
    MgoButtonTheme.DISABLED -> MaterialTheme.colorScheme.BackgroundsTertiary()
  }

@Composable
private fun MgoButtonTheme.getContentColor(): Color =
  when (this) {
    MgoButtonTheme.SOLID -> MaterialTheme.colorScheme.ActionsSolidText()
    MgoButtonTheme.TONAL -> MaterialTheme.colorScheme.ActionsTonalText()
    MgoButtonTheme.GHOST -> MaterialTheme.colorScheme.ActionsGhostText()
    MgoButtonTheme.DISABLED -> MaterialTheme.colorScheme.LabelsSecondary()
  }

@Composable
private fun MgoButtonSize.getButtonHeight(): Dp =
  when (this) {
    MgoButtonSize.SMALL -> 40.dp
    MgoButtonSize.MEDIUM -> 56.dp
  }

@Composable
private fun MgoButtonSize.getVerticalPadding(): Dp = getButtonHeight() / 4

private fun MgoButtonSize.getHorizontalPadding(): Dp =
  when (this) {
    MgoButtonSize.SMALL -> 16.dp
    MgoButtonSize.MEDIUM -> 24.dp
  }

@PreviewLightDark
@Composable
internal fun MgoButtonPrimarySolidPreview() {
  MgoTheme {
    MgoButton(modifier = Modifier.padding(16.dp), buttonText = "Click me", onClick = {
    }, buttonTheme = MgoButtonTheme.SOLID)
  }
}

@PreviewLightDark
@Composable
internal fun MgoButtonPrimarySolidWithIconPreview() {
  MgoTheme {
    MgoButton(modifier = Modifier.padding(16.dp), buttonText = "Click me", onClick = {
    }, buttonTheme = MgoButtonTheme.SOLID, icon = R.drawable.ic_digid, tintIcon = false)
  }
}

@PreviewLightDark
@Composable
internal fun MgoButtonPrimarySolidLoadingPreview() {
  MgoTheme {
    MgoButton(
      modifier = Modifier.padding(16.dp),
      buttonText = "Click me",
      onClick = { },
      buttonTheme = MgoButtonTheme.SOLID,
      isLoading = true,
    )
  }
}

@PreviewLightDark
@Composable
internal fun MgoButtonPrimaryTonalPreview() {
  MgoTheme {
    MgoButton(modifier = Modifier.padding(16.dp), buttonText = "Click me", onClick = {
    }, buttonTheme = MgoButtonTheme.TONAL)
  }
}

@PreviewLightDark
@Composable
internal fun MgoButtonPrimaryGhostPreview() {
  MgoTheme {
    MgoButton(modifier = Modifier.padding(16.dp), buttonText = "Click me", onClick = {
    }, buttonTheme = MgoButtonTheme.GHOST)
  }
}

@PreviewLightDark
@Composable
internal fun MgoButtonPrimaryDisabledPreview() {
  MgoTheme {
    MgoButton(modifier = Modifier.padding(16.dp), buttonText = "Click me", onClick = {
    }, buttonTheme = MgoButtonTheme.DISABLED)
  }
}

@Composable
@PreviewLightDark
internal fun MgoButtonSmallSolidPreview() {
  MgoTheme {
    MgoButton(modifier = Modifier.padding(16.dp), buttonSize = MgoButtonSize.SMALL, buttonText = "Click me", onClick = {
    }, buttonTheme = MgoButtonTheme.SOLID)
  }
}

@Composable
@PreviewLightDark
internal fun MgoButtonSmallGhostPreview() {
  MgoTheme {
    MgoButton(modifier = Modifier.padding(16.dp), buttonSize = MgoButtonSize.SMALL, buttonText = "Click me", onClick = {
    }, buttonTheme = MgoButtonTheme.GHOST)
  }
}
