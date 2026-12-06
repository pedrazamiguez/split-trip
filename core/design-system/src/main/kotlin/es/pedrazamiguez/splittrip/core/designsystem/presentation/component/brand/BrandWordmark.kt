package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.brand

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import es.pedrazamiguez.splittrip.core.designsystem.R
import es.pedrazamiguez.splittrip.core.designsystem.presentation.component.text.ScreenTitleText

internal const val BRAND_ACCENT_SUFFIX = "Trip"

/**
 * Builds a dual-tone [AnnotatedString] wordmark for [appName], styling the leading
 * portion in [leadingColor] and [BRAND_ACCENT_SUFFIX] in [accentColor] when present
 * after index 0.
 */
fun buildBrandWordmark(
    appName: String,
    leadingColor: Color,
    accentColor: Color
): AnnotatedString = buildAnnotatedString {
    val accentStart = appName.indexOf(BRAND_ACCENT_SUFFIX)
    if (accentStart > 0) {
        withStyle(SpanStyle(color = leadingColor)) {
            append(appName.substring(0, accentStart))
        }
        withStyle(SpanStyle(color = accentColor)) {
            append(appName.substring(accentStart))
        }
    } else {
        withStyle(SpanStyle(color = leadingColor)) {
            append(appName)
        }
    }
}

/**
 * Displays the dual-tone SplitTrip brand wordmark (`Split` in `onBackground`, `Trip` in
 * Horizon Blue `primary`) using the sealed [ScreenTitleText] typography contract.
 */
@Composable
fun BrandWordmark(
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center
) {
    val wordmark = buildBrandWordmark(
        appName = stringResource(id = R.string.app_name),
        leadingColor = MaterialTheme.colorScheme.onBackground,
        accentColor = MaterialTheme.colorScheme.primary
    )

    ScreenTitleText(
        text = wordmark,
        textAlign = textAlign,
        modifier = modifier
    )
}
