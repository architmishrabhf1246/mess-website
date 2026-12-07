package com.architmishra.messledger.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.architmishra.messledger.ui.theme.MessAccent
import com.architmishra.messledger.ui.theme.MessBg
import com.architmishra.messledger.ui.theme.MessBorder
import com.architmishra.messledger.ui.theme.MessBorderStrong
import com.architmishra.messledger.ui.theme.MessDanger
import com.architmishra.messledger.ui.theme.MessDangerSoft
import com.architmishra.messledger.ui.theme.MessLedgerTheme
import com.architmishra.messledger.ui.theme.MessSurface
import com.architmishra.messledger.ui.theme.MessSurfaceSubtle
import com.architmishra.messledger.ui.theme.MessText
import com.architmishra.messledger.ui.theme.MessTextMuted

@Composable
fun LoginScreen(
  isBusy: Boolean,
  errorText: String?,
  onGoogleClick: () -> Unit,
  onEmailSubmit: (email: String, password: String, name: String) -> Unit
) {
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var name by remember { mutableStateOf("") }
  var showNameField by remember { mutableStateOf(false) }

  val bgBrush = Brush.verticalGradient(
    colors = listOf(
      Color(0xFFEEF5F3),
      MessBg,
      Color(0xFFFAF5EC)
    )
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(bgBrush)
      .safeDrawingPadding()
      .imePadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 24.dp),
    contentAlignment = Alignment.Center
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 440.dp),
      shape = RoundedCornerShape(18.dp),
      color = MessSurface,
      border = BorderStroke(1.dp, MessBorder),
      shadowElevation = 6.dp
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // Brand Header
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          Box(
            modifier = Modifier
              .size(46.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(MessAccent),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "M",
              color = Color.White,
              fontSize = 22.sp,
              fontWeight = FontWeight.ExtraBold
            )
          }
          Column {
            Text(
              text = "MessLedger",
              color = MessText,
              fontSize = 22.sp,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = "Synced with your website across devices",
              color = MessTextMuted,
              fontSize = 13.sp
            )
          }
        }

        // Google Sign-In
        OutlinedButton(
          onClick = onGoogleClick,
          enabled = !isBusy,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(11.dp),
          border = BorderStroke(1.dp, MessBorderStrong),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MessSurface,
            contentColor = MessText
          ),
          contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
          Box(
            modifier = Modifier
              .size(22.dp)
              .clip(CircleShape)
              .background(Color(0xFFF3F4F6)),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "G",
              color = Color(0xFF4285F4),
              fontWeight = FontWeight.ExtraBold,
              fontSize = 14.sp
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Continue with Google",
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
          )
        }

        // Divider
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          HorizontalDivider(modifier = Modifier.weight(1f), color = MessBorder)
          Text(
            text = "OR SIGN IN WITH EMAIL",
            color = MessTextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
          )
          HorizontalDivider(modifier = Modifier.weight(1f), color = MessBorder)
        }

        // Email + Password
        val fieldColors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = MessAccent,
          unfocusedBorderColor = MessBorderStrong,
          focusedContainerColor = MessSurface,
          unfocusedContainerColor = MessSurfaceSubtle,
          focusedTextColor = MessText,
          unfocusedTextColor = MessText
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email Address") },
            placeholder = { Text("you@example.com") },
            singleLine = true,
            enabled = !isBusy,
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Email,
              imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(10.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
          )

          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Passcode (6+ characters)") },
            placeholder = { Text("Required for cloud sync") },
            singleLine = true,
            enabled = !isBusy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Password,
              imeAction = if (showNameField) ImeAction.Next else ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
              onDone = {
                if (!showNameField && !isBusy) {
                  onEmailSubmit(email, password, name)
                }
              }
            ),
            shape = RoundedCornerShape(10.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
          )

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MessSurfaceSubtle,
            border = BorderStroke(1.dp, MessBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { showNameField = !showNameField },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Add display name (optional)",
                  color = MessTextMuted,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold
                )
                Text(
                  text = if (showNameField) "−" else "+",
                  color = MessAccent,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Bold
                )
              }

              AnimatedVisibility(visible = showNameField) {
                OutlinedTextField(
                  value = name,
                  onValueChange = { name = it },
                  label = { Text("Name") },
                  placeholder = { Text("Your name") },
                  singleLine = true,
                  enabled = !isBusy,
                  shape = RoundedCornerShape(10.dp),
                  colors = fieldColors,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                )
              }
            }
          }
        }

        if (!errorText.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MessDangerSoft,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = errorText,
              color = MessDanger,
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
          }
        }

        Button(
          onClick = { onEmailSubmit(email, password, name) },
          enabled = !isBusy,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(11.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MessAccent,
            contentColor = Color.White
          )
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = Color.White,
              strokeWidth = 2.dp
            )
          } else {
            Text(
              text = "Continue with Email",
              fontWeight = FontWeight.SemiBold,
              fontSize = 15.sp
            )
          }
        }

        Text(
          text = "Use the same Google account or email & passcode on the website to sync live.",
          color = MessTextMuted,
          fontSize = 12.sp,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
  MessLedgerTheme {
    LoginScreen(
      isBusy = false,
      errorText = null,
      onGoogleClick = {},
      onEmailSubmit = { _, _, _ -> }
    )
  }
}
