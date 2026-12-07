package com.architmishra.messledger.ui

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.architmishra.messledger.ui.theme.MessColors
import com.architmishra.messledger.ui.theme.MessLedgerTheme

@Composable
fun LoginScreen(
  isBusy: Boolean,
  errorText: String?,
  isDarkTheme: Boolean = false,
  onToggleTheme: () -> Unit = {},
  onGoogleClick: () -> Unit,
  onSignInEmail: (email: String, password: String) -> Unit,
  onSignUpEmail: (email: String, password: String, confirmPassword: String, name: String) -> Unit
) {
  val c = MessColors.current
  var isNewUserMode by remember { mutableStateOf(false) }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var name by remember { mutableStateOf("") }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(c.bg)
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
      shape = RoundedCornerShape(16.dp),
      color = c.surface,
      border = BorderStroke(1.dp, c.border),
      shadowElevation = 1.dp
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // Brand Header + Theme Toggle
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          MessBrandLogo(size = 44.dp, cornerRadius = 12.dp)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "MessLedger",
              color = c.text,
              fontSize = 20.sp,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = "Synced across web and Android",
              color = c.textMuted,
              fontSize = 13.sp
            )
          }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = c.surfaceSubtle,
            border = BorderStroke(1.dp, c.border),
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(10.dp))
              .clickable { onToggleTheme() }
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = if (isDarkTheme) "Switch to light mode" else "Switch to dark mode",
                tint = c.textMuted,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }

        // Google Sign-In
        OutlinedButton(
          onClick = onGoogleClick,
          enabled = !isBusy,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, c.borderStrong),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = c.surfaceSubtle,
            contentColor = c.text
          ),
          contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
          Box(
            modifier = Modifier
              .size(20.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(c.surface),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "G",
              color = Color(0xFF4285F4),
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Continue with Google",
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp
          )
        }

        // Divider
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          HorizontalDivider(modifier = Modifier.weight(1f), color = c.border)
          Text(
            text = "Or use email",
            color = c.textMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
          )
          HorizontalDivider(modifier = Modifier.weight(1f), color = c.border)
        }

        // Existing User / New User segmented selector
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = c.surfaceSubtle,
          border = BorderStroke(1.dp, c.border),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(modifier = Modifier.padding(4.dp)) {
            listOf(false to "Sign in", true to "New user").forEach { (isSignUp, label) ->
              val active = isNewUserMode == isSignUp
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (active) c.segmentActiveBg else Color.Transparent,
                shadowElevation = if (active && !c.isDark) 1.dp else 0.dp,
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(enabled = !isBusy) { isNewUserMode = isSignUp }
              ) {
                Text(
                  text = label,
                  color = if (active) c.text else c.textMuted,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)
                )
              }
            }
          }
        }

        val fieldColors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = c.accent,
          unfocusedBorderColor = c.borderStrong,
          focusedContainerColor = c.surface,
          unfocusedContainerColor = c.surfaceSubtle,
          focusedTextColor = c.text,
          unfocusedTextColor = c.text,
          focusedLabelColor = c.accent,
          unfocusedLabelColor = c.textMuted,
          focusedPlaceholderColor = c.textMuted,
          unfocusedPlaceholderColor = c.textMuted,
          cursorColor = c.accent
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          if (isNewUserMode) {
            OutlinedTextField(
              value = name,
              onValueChange = { name = it },
              label = { Text("Full name") },
              placeholder = { Text("Your name") },
              singleLine = true,
              enabled = !isBusy,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
              shape = RoundedCornerShape(10.dp),
              colors = fieldColors,
              modifier = Modifier.fillMaxWidth()
            )
          }

          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email address") },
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
            label = { Text(if (isNewUserMode) "Password (6+ chars)" else "Password") },
            placeholder = { Text(if (isNewUserMode) "At least 6 characters" else "Enter password") },
            singleLine = true,
            enabled = !isBusy,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Password,
              imeAction = if (isNewUserMode) ImeAction.Next else ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
              onDone = {
                if (!isNewUserMode && !isBusy) {
                  onSignInEmail(email, password)
                }
              }
            ),
            shape = RoundedCornerShape(10.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
          )

          if (isNewUserMode) {
            OutlinedTextField(
              value = confirmPassword,
              onValueChange = { confirmPassword = it },
              label = { Text("Confirm password") },
              placeholder = { Text("Re-enter password") },
              singleLine = true,
              enabled = !isBusy,
              visualTransformation = PasswordVisualTransformation(),
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
              ),
              keyboardActions = KeyboardActions(
                onDone = {
                  if (!isBusy) {
                    onSignUpEmail(email, password, confirmPassword, name)
                  }
                }
              ),
              shape = RoundedCornerShape(10.dp),
              colors = fieldColors,
              modifier = Modifier.fillMaxWidth()
            )
          }
        }

        if (!errorText.isNullOrBlank()) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = c.dangerSoft,
            border = BorderStroke(1.dp, c.dangerBorder),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = errorText,
              color = c.danger,
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
          }
        }

        Button(
          onClick = {
            if (isNewUserMode) {
              onSignUpEmail(email, password, confirmPassword, name)
            } else {
              onSignInEmail(email, password)
            }
          },
          enabled = !isBusy,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = c.accentDark,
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
              text = if (isNewUserMode) "Create account" else "Sign in",
              fontWeight = FontWeight.Medium,
              fontSize = 15.sp
            )
          }
        }

        Text(
          text = "Use the same account from the MessLedger website to view your saved menu and monthly credits.",
          color = c.textMuted,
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
      onSignInEmail = { _, _ -> },
      onSignUpEmail = { _, _, _, _ -> }
    )
  }
}
