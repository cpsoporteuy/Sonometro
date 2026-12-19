package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AcousticReference
import com.example.audio.SoundFrame
import com.example.ui.theme.LocalAcousticColors
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Composable
fun ReferenceScreen(
  frame: SoundFrame,
  modifier: Modifier = Modifier
) {
  val acoustic = LocalAcousticColors.current
  val currentClass = if (frame.hasData) AcousticReference.classify(frame.currentDb) else null

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .padding(horizontal = 16.dp),
      contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      item {
        Column {
          Text(
            text = stringResource(R.string.reference_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
          )
          Text(
            text = "Guía práctica de niveles sonoros basada en referencias OMS / NIOSH",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
      }

      if (frame.hasData && currentClass != null) {
        item {
          val liveColor = acoustic.colorFor(currentClass.tier)
          Surface(
            color = liveColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, liveColor.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Nivel actual: ${currentClass.title}",
                  style = MaterialTheme.typography.titleSmall,
                  color = liveColor
                )
                Text(
                  text = "${String.format(Locale.US, "%.1f", frame.currentDb)} dB",
                  fontFamily = MonoFontFamily,
                  fontWeight = FontWeight.Bold,
                  style = MaterialTheme.typography.titleMedium,
                  color = liveColor
                )
              }
              LinearProgressIndicator(
                progress = { (frame.currentDb / 130f).coerceIn(0f, 1f) },
                color = liveColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(RoundedCornerShape(4.dp))
              )
              Text(
                text = currentClass.safeExposure,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
        }
      }

      items(AcousticReference.scaleItems) { item ->
        val accent = acoustic.colorFor(item.tier)
        val isHighlighted = frame.hasData && kotlin.math.abs(frame.currentDb - item.db) <= 8f

        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) {
              accent.copy(alpha = 0.10f)
            } else {
              MaterialTheme.colorScheme.surface
            }
          ),
          border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) accent else MaterialTheme.colorScheme.outlineVariant
          ),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Box(
              modifier = Modifier
                .size(width = 6.dp, height = 52.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(accent)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = item.title,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                  text = item.rangeLabel,
                  fontFamily = MonoFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  style = MaterialTheme.typography.labelMedium,
                  color = accent
                )
              }
              Text(
                text = item.example,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = item.guidance,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
              )
            }
          }
        }
      }
    }
  }
}
