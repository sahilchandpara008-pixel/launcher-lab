package com.reelhome.app.designsystem.components

import com.reelhome.app.designsystem.theme.*
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineAccentSecondary
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary

private val ButtonShape = RoundedCornerShape(17.dp)
private val ButtonHeight = 54.dp

@Composable
fun CinePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val fill: Brush = if (enabled) {
        CineAction
    } else {
        SolidColor(CineCard)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ButtonHeight)
            .clip(ButtonShape)
            .background(fill)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (enabled) CineBackground else CineTextSecondary
        )
    }
}

/** Outlined companion button for secondary actions. */
@Composable
fun CineSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ButtonHeight)
            .clip(ButtonShape)
            .background(CineTextPrimary.copy(alpha = .045f))
            .border(1.dp, CineOutline, ButtonShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.titleMedium,
            color = CineTextPrimary
        )
    }
}
