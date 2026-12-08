package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.ClockThemeConfig
import com.example.model.SurfaceMode
import com.example.ui.components.ConnectedButtonGroup
import com.example.ui.components.ExpressiveSwitch
import com.example.ui.theme.LocalExpressiveTokens

@Composable
internal fun AppSettingsDialog(
  theme: ClockThemeConfig,
  autoTimeZoneActive: Boolean,
  onSaveAppName: (String) -> Unit,
  onResetAppName: () -> Unit,
  onSelectSurface: (SurfaceMode) -> Unit,
  onToggle24h: () -> Unit,
  onToggleShowAmPm: () -> Unit,
  onToggleSeconds: () -> Unit,
  onToggleNumbers: () -> Unit,
  onOpenTimeSync: () -> Unit,
  onOpenThemeStudio: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.colorScheme
  val tokens = LocalExpressiveTokens.current
  val view = LocalView.current

  val defaultName = remember { ClockThemeConfig().customAppName }
  var draftName by remember(theme.customAppName) { mutableStateOf(theme.customAppName) }
  val trimmedDraft = draftName.trim().take(36)
  val canSave = trimmedDraft.isNotEmpty() && trimmedDraft != theme.customAppName
  val canReset = theme.customAppName != defaultName || draftName != defaultName

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(tokens.radii.xl),
      color = colors.surfaceContainerHigh,
      border = BorderStroke(1.dp, colors.outlineVariant),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("app_settings_dialog"),
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = theme.customAppName.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = colors.primary,
              maxLines = 1,
            )
            Text(
              text = stringResource(R.string.app_settings_title),
              style = MaterialTheme.typography.headlineMedium,
              color = colors.onSurface,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
          }
        }

        HorizontalDivider(color = colors.outlineVariant)

        // App Name Editor Card
        Surface(
          shape = RoundedCornerShape(tokens.radii.lg),
          color = colors.surfaceContainer,
          border = BorderStroke(1.dp, colors.outlineVariant),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = null,
                  tint = colors.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = stringResource(R.string.app_name_editor_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = colors.onSurface,
                )
              }
              Text(
                text = "${draftName.length}/36",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFamily),
                color = colors.onSurfaceVariant,
              )
            }

            OutlinedTextField(
              value = draftName,
              onValueChange = { if (it.length <= 36) draftName = it },
              placeholder = { Text(stringResource(R.string.app_name_editor_hint)) },
              singleLine = true,
              trailingIcon = {
                if (draftName.isNotEmpty()) {
                  IconButton(onClick = { draftName = "" }) {
                    Icon(Icons.Rounded.Clear, contentDescription = "Clear app name")
                  }
                }
              },
              shape = RoundedCornerShape(tokens.radii.md),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("app_name_input"),
            )

            Text(
              text = stringResource(R.string.app_name_editor_helper),
              style = MaterialTheme.typography.bodyMedium,
              color = colors.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = {
                  view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                  draftName = defaultName
                  onResetAppName()
                },
                enabled = canReset,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("reset_app_name_button"),
              ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.reset_default), maxLines = 1)
              }

              Button(
                onClick = {
                  view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK)
                  onSaveAppName(trimmedDraft)
                },
                enabled = canSave,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("save_app_name_button"),
              ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.save_name), maxLines = 1)
              }
            }
          }
        }

        // Display & Surface Mode
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "DISPLAY & SURFACE",
            style = MaterialTheme.typography.labelSmall,
            color = colors.primary,
          )
          ConnectedButtonGroup(
            items = SurfaceMode.entries,
            selectedItem = theme.surface,
            labelFor = { it.label },
            onSelect = onSelectSurface,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        Surface(
          shape = RoundedCornerShape(tokens.radii.md),
          color = colors.surfaceContainer,
        ) {
          Column {
            SettingsSwitchRow(
              title = "24-Hour Time",
              subtitle = "Use 00:00–23:59 on home & world clocks",
              checked = theme.use24h,
              onToggle = onToggle24h,
              modifier = Modifier.testTag("settings_switch_24h"),
            )
            HorizontalDivider(color = colors.outlineVariant)
            SettingsSwitchRow(
              title = stringResource(R.string.show_ampm_title),
              subtitle = stringResource(R.string.show_ampm_subtitle),
              checked = theme.showAmPm,
              onToggle = onToggleShowAmPm,
              modifier = Modifier.testTag("settings_switch_ampm"),
            )
            HorizontalDivider(color = colors.outlineVariant)
            SettingsSwitchRow(
              title = "Show Seconds",
              subtitle = "Display live seconds on clock & dial",
              checked = theme.showSeconds,
              onToggle = onToggleSeconds,
              modifier = Modifier.testTag("settings_switch_seconds"),
            )
            HorizontalDivider(color = colors.outlineVariant)
            SettingsSwitchRow(
              title = "Dial Numbers",
              subtitle = "Show 12, 3, 6, 9 numerals on analog face",
              checked = theme.showNumbers,
              onToggle = onToggleNumbers,
              modifier = Modifier.testTag("settings_switch_numbers"),
            )
          }
        }

        // Quick Actions
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = {
              onDismiss()
              onOpenTimeSync()
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = colors.secondaryContainer,
              contentColor = colors.onSecondaryContainer,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(
              text = if (autoTimeZoneActive) "Sync (Auto TZ)" else "Time & Zone",
              maxLines = 1,
            )
          }

          Button(
            onClick = {
              onDismiss()
              onOpenThemeStudio()
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
              containerColor = colors.tertiaryContainer,
              contentColor = colors.onTertiaryContainer,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("AOD & Theme", maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
      Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    }
    ExpressiveSwitch(
      checked = checked,
      onCheckedChange = onToggle,
    )
  }
}
