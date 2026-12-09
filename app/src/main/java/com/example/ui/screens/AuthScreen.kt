package com.example.ui.screens

import android.net.Uri
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CampusPresets
import com.example.data.model.College
import com.example.ui.components.CampusLoopLogo
import com.example.ui.components.FallingSakuraPetalsOverlay
import com.example.ui.components.SakuraTreeArtwork
import com.example.ui.components.SupabaseSetupBanner
import com.example.ui.theme.LocalCampusColors
import com.example.ui.viewmodel.CampusLoopUiState

private enum class AuthViewMode {
  LOGIN,
  SIGNUP,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
  uiState: CampusLoopUiState,
  onSignIn: (email: String, password: String, rememberMe: Boolean) -> Unit,
  onSignUp: (
    fullName: String,
    email: String,
    password: String,
    college: College?,
    customCollegeName: String,
    course: String,
    branch: String,
    academicYear: String,
    avatarUri: Uri?,
  ) -> Unit,
  onSendPasswordReset: (String) -> Unit,
  onResendVerification: (String) -> Unit,
  onClearError: () -> Unit,
) {
  val campusColors = LocalCampusColors.current
  var authMode by remember { mutableStateOf(AuthViewMode.LOGIN) }
  var showForgotDialog by remember { mutableStateOf(false) }

  // Login fields (pre-filled if Remember Me saved an email)
  var loginEmail by remember { mutableStateOf(uiState.rememberedCredentials.email) }
  var loginPassword by remember { mutableStateOf("") }
  var loginPasswordVisible by remember { mutableStateOf(false) }
  var rememberMe by remember { mutableStateOf(uiState.rememberedCredentials.rememberMe) }

  LaunchedEffect(uiState.rememberedCredentials) {
    if (loginEmail.isBlank() && uiState.rememberedCredentials.email.isNotBlank()) {
      loginEmail = uiState.rememberedCredentials.email
    }
    rememberMe = uiState.rememberedCredentials.rememberMe
  }

  // Signup fields
  var fullName by remember { mutableStateOf("") }
  var signUpEmail by remember { mutableStateOf("") }
  var signUpPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var signUpPasswordVisible by remember { mutableStateOf(false) }
  var confirmPasswordVisible by remember { mutableStateOf(false) }
  var selectedCollege by remember { mutableStateOf<College?>(uiState.colleges.firstOrNull()) }
  var useCustomCollege by remember { mutableStateOf(false) }
  var customCollegeName by remember { mutableStateOf("") }
  var selectedCourse by remember { mutableStateOf(CampusPresets.courses.first()) }
  var branch by remember { mutableStateOf("") }
  var selectedYear by remember { mutableStateOf(CampusPresets.academicYears.first()) }
  var avatarUri by remember { mutableStateOf<Uri?>(null) }

  var collegeMenuExpanded by remember { mutableStateOf(false) }
  var courseMenuExpanded by remember { mutableStateOf(false) }
  var localValidationError by remember { mutableStateOf<String?>(null) }

  BackHandler(enabled = authMode == AuthViewMode.SIGNUP) {
    authMode = AuthViewMode.LOGIN
    localValidationError = null
    onClearError()
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri -> if (uri != null) avatarUri = uri }

  val institutionalDomainMatch = remember(signUpEmail, selectedCollege) {
    val domain = signUpEmail.substringAfter("@", "").lowercase().trim()
    domain.isNotBlank() && (
      selectedCollege?.emailDomains?.any { it.equals(domain, ignoreCase = true) } == true ||
        domain.endsWith(".ac.in") ||
        domain.endsWith(".edu.in") ||
        domain.endsWith(".edu")
      )
  }

  val inputColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = campusColors.sageBorder,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    cursorColor = MaterialTheme.colorScheme.primary,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
  )

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(
            campusColors.sakuraWarmCanvas,
            campusColors.sakuraLightBlush.copy(alpha = 0.45f),
            campusColors.sakuraWarmCanvas,
          )
        )
      ),
  ) {
    val isCompactScreen = maxWidth < 680.dp

    // Layer 1: Full-screen Sakura tree with right-side trunk/branches and lush top canopy bushes & leaves
    SakuraTreeArtwork(
      isCompactScreen = isCompactScreen,
      modifier = Modifier.fillMaxSize(),
    )

    // Layer 2: Continuous falling petals flowing across the screen behind the portal
    FallingSakuraPetalsOverlay(
      isCompactScreen = isCompactScreen,
      foregroundOnly = false,
      modifier = Modifier.fillMaxSize(),
    )

    // Layer 3: Truly Centered Login / Signup Portal (scrolls cleanly when keyboard or Signup grows)
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.statusBars)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .imePadding(),
    ) {
      val viewportHeight = maxHeight
      Box(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState()),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = viewportHeight)
            .padding(
              start = 24.dp,
              end = 24.dp,
              top = if (isCompactScreen && authMode == AuthViewMode.LOGIN) 96.dp else if (isCompactScreen) 48.dp else 32.dp,
              bottom = 28.dp,
            ),
          contentAlignment = Alignment.Center,
        ) {
          SakuraAuthCard(
        uiState = uiState,
        authMode = authMode,
        localValidationError = localValidationError,
        loginEmail = loginEmail,
        onLoginEmailChange = { loginEmail = it; localValidationError = null },
        loginPassword = loginPassword,
        onLoginPasswordChange = { loginPassword = it; localValidationError = null },
        loginPasswordVisible = loginPasswordVisible,
        onToggleLoginPasswordVisible = { loginPasswordVisible = !loginPasswordVisible },
        rememberMe = rememberMe,
        onRememberMeChange = { rememberMe = it },
        onForgotPasswordClick = { showForgotDialog = true },
        onSubmitLogin = {
          when {
            !Patterns.EMAIL_ADDRESS.matcher(loginEmail.trim()).matches() ->
              localValidationError = "Enter a valid email address."
            loginPassword.length < 6 ->
              localValidationError = "Password must be at least 6 characters."
            else -> onSignIn(loginEmail, loginPassword, rememberMe)
          }
        },
        onSwitchToSignup = {
          authMode = AuthViewMode.SIGNUP
          localValidationError = null
          onClearError()
        },
        onSwitchToLogin = {
          authMode = AuthViewMode.LOGIN
          localValidationError = null
          onClearError()
        },
        fullName = fullName,
        onFullNameChange = { fullName = it; localValidationError = null },
        signUpEmail = signUpEmail,
        onSignUpEmailChange = { signUpEmail = it; localValidationError = null },
        signUpPassword = signUpPassword,
        onSignUpPasswordChange = { signUpPassword = it; localValidationError = null },
        confirmPassword = confirmPassword,
        onConfirmPasswordChange = { confirmPassword = it; localValidationError = null },
        signUpPasswordVisible = signUpPasswordVisible,
        onToggleSignUpPasswordVisible = { signUpPasswordVisible = !signUpPasswordVisible },
        confirmPasswordVisible = confirmPasswordVisible,
        onToggleConfirmPasswordVisible = { confirmPasswordVisible = !confirmPasswordVisible },
        selectedCollege = selectedCollege,
        useCustomCollege = useCustomCollege,
        customCollegeName = customCollegeName,
        onCustomCollegeNameChange = { customCollegeName = it },
        collegeMenuExpanded = collegeMenuExpanded,
        onCollegeMenuExpandedChange = { collegeMenuExpanded = it },
        onSelectCollege = { col, custom ->
          selectedCollege = col
          useCustomCollege = custom
          collegeMenuExpanded = false
        },
        selectedCourse = selectedCourse,
        courseMenuExpanded = courseMenuExpanded,
        onCourseMenuExpandedChange = { courseMenuExpanded = it },
        onSelectCourse = { selectedCourse = it; courseMenuExpanded = false },
        branch = branch,
        onBranchChange = { branch = it },
        selectedYear = selectedYear,
        onSelectYear = { selectedYear = it },
        avatarUri = avatarUri,
        onPickAvatar = {
          photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        institutionalDomainMatch = institutionalDomainMatch,
        onSubmitSignUp = {
          when {
            fullName.trim().length < 2 -> localValidationError = "Enter your full name."
            useCustomCollege && customCollegeName.trim().length < 3 -> localValidationError = "Enter your college name."
            !Patterns.EMAIL_ADDRESS.matcher(signUpEmail.trim()).matches() -> localValidationError = "Enter a valid email address."
            signUpPassword.length < 6 -> localValidationError = "Password must be at least 6 characters."
            signUpPassword != confirmPassword -> localValidationError = "Passwords do not match."
            branch.trim().isBlank() -> localValidationError = "Enter your branch or department."
            else -> onSignUp(
              fullName,
              signUpEmail,
              signUpPassword,
              selectedCollege,
              customCollegeName,
              selectedCourse,
              branch,
              selectedYear,
              avatarUri,
            )
          }
        },
        onResendVerification = onResendVerification,
        inputColors = inputColors,
        modifier = Modifier.widthIn(max = 416.dp),
          )
        }
      }
    }

    // Layer 4: Subtle foreground petals drifting across edges for depth
    FallingSakuraPetalsOverlay(
      isCompactScreen = isCompactScreen,
      foregroundOnly = true,
      modifier = Modifier.fillMaxSize(),
    )
  }

  if (showForgotDialog) {
    var resetEmail by remember { mutableStateOf(loginEmail) }
    AlertDialog(
      onDismissRequest = { showForgotDialog = false },
      title = { Text("Reset Password") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Enter your registered email address and we'll send a password reset link.", style = MaterialTheme.typography.bodyMedium)
          OutlinedTextField(
            value = resetEmail,
            onValueChange = { resetEmail = it },
            label = { Text("Email address") },
            singleLine = true,
            colors = inputColors,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (Patterns.EMAIL_ADDRESS.matcher(resetEmail.trim()).matches()) {
              onSendPasswordReset(resetEmail)
              showForgotDialog = false
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) { Text("Send Link") }
      },
      dismissButton = {
        OutlinedButton(onClick = { showForgotDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SakuraAuthCard(
  uiState: CampusLoopUiState,
  authMode: AuthViewMode,
  localValidationError: String?,
  loginEmail: String,
  onLoginEmailChange: (String) -> Unit,
  loginPassword: String,
  onLoginPasswordChange: (String) -> Unit,
  loginPasswordVisible: Boolean,
  onToggleLoginPasswordVisible: () -> Unit,
  rememberMe: Boolean,
  onRememberMeChange: (Boolean) -> Unit,
  onForgotPasswordClick: () -> Unit,
  onSubmitLogin: () -> Unit,
  onSwitchToSignup: () -> Unit,
  onSwitchToLogin: () -> Unit,
  fullName: String,
  onFullNameChange: (String) -> Unit,
  signUpEmail: String,
  onSignUpEmailChange: (String) -> Unit,
  signUpPassword: String,
  onSignUpPasswordChange: (String) -> Unit,
  confirmPassword: String,
  onConfirmPasswordChange: (String) -> Unit,
  signUpPasswordVisible: Boolean,
  onToggleSignUpPasswordVisible: () -> Unit,
  confirmPasswordVisible: Boolean,
  onToggleConfirmPasswordVisible: () -> Unit,
  selectedCollege: College?,
  useCustomCollege: Boolean,
  customCollegeName: String,
  onCustomCollegeNameChange: (String) -> Unit,
  collegeMenuExpanded: Boolean,
  onCollegeMenuExpandedChange: (Boolean) -> Unit,
  onSelectCollege: (College?, Boolean) -> Unit,
  selectedCourse: String,
  courseMenuExpanded: Boolean,
  onCourseMenuExpandedChange: (Boolean) -> Unit,
  onSelectCourse: (String) -> Unit,
  branch: String,
  onBranchChange: (String) -> Unit,
  selectedYear: String,
  onSelectYear: (String) -> Unit,
  avatarUri: Uri?,
  onPickAvatar: () -> Unit,
  institutionalDomainMatch: Boolean,
  onSubmitSignUp: () -> Unit,
  onResendVerification: (String) -> Unit,
  inputColors: androidx.compose.material3.TextFieldColors,
  modifier: Modifier = Modifier,
) {
  val campusColors = LocalCampusColors.current
  val shownError = localValidationError ?: uiState.authErrorMessage

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (!uiState.isSupabaseConfigured) {
      SupabaseSetupBanner()
    }

    uiState.pendingEmailVerification?.let { pendingEmail ->
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = campusColors.mintContainer),
        border = BorderStroke(1.dp, campusColors.mintHighlight),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Verify Your College Email", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            "Confirmation link sent to $pendingEmail. Verify it in your inbox, then sign in below.",
            style = MaterialTheme.typography.bodySmall,
          )
          TextButton(onClick = { onResendVerification(pendingEmail) }) {
            Text("Resend verification email")
          }
        }
      }
    }

    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
      border = BorderStroke(1.dp, campusColors.sakuraSoftPink.copy(alpha = 0.55f)),
      elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      AnimatedContent(
        targetState = authMode,
        transitionSpec = {
          val direction = if (targetState == AuthViewMode.SIGNUP) 1 else -1
          (slideInHorizontally(animationSpec = tween(280)) { width -> direction * width / 3 } + fadeIn(tween(240)))
            .togetherWith(slideOutHorizontally(animationSpec = tween(240)) { width -> -direction * width / 3 } + fadeOut(tween(180)))
        },
        label = "auth_mode_transition",
      ) { mode ->
        Column(modifier = Modifier.padding(24.dp)) {
          if (mode == AuthViewMode.LOGIN) {
            CampusLoopLogo()
            Spacer(modifier = Modifier.height(18.dp))
            Text(
              text = "Welcome Back!",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Your campus marketplace is just a step away.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(20.dp))

            if (shownError != null) {
              AuthErrorBanner(shownError)
              Spacer(modifier = Modifier.height(12.dp))
            }

            OutlinedTextField(
              value = loginEmail,
              onValueChange = onLoginEmailChange,
              label = { Text("Email address") },
              leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = inputColors,
              modifier = Modifier.fillMaxWidth().testTag("login_email_input"),
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
              value = loginPassword,
              onValueChange = onLoginPasswordChange,
              label = { Text("Password") },
              leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
              trailingIcon = {
                IconButton(onClick = onToggleLoginPasswordVisible) {
                  Icon(
                    if (loginPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = "Toggle password visibility",
                  )
                }
              },
              visualTransformation = if (loginPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = inputColors,
              modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onRememberMeChange(!rememberMe) },
              ) {
                Checkbox(
                  checked = rememberMe,
                  onCheckedChange = onRememberMeChange,
                  colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                  modifier = Modifier.testTag("remember_me_checkbox"),
                )
                Text("Remember me", style = MaterialTheme.typography.bodySmall)
              }
              TextButton(onClick = onForgotPasswordClick, modifier = Modifier.testTag("forgot_password_btn")) {
                Text("Forgot password?", color = MaterialTheme.colorScheme.primary)
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedPrimaryAuthButton(
              label = "Login",
              isLoading = uiState.isAuthLoading,
              onClick = onSubmitLogin,
              modifier = Modifier.testTag("login_submit_btn"),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Don't have an account?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              TextButton(onClick = onSwitchToSignup, modifier = Modifier.testTag("go_to_signup_btn")) {
                Text("Sign up", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
              }
            }
          } else {
            // SIGNUP FORM
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TextButton(
                onClick = onSwitchToLogin,
                modifier = Modifier.testTag("back_to_login_top_btn"),
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Back to Login")
              }
              CampusLoopLogo()
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Create Student Account",
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Join your verified campus community.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (shownError != null) {
              AuthErrorBanner(shownError)
              Spacer(modifier = Modifier.height(12.dp))
            }

            // Profile picture upload
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
              Box(
                modifier = Modifier
                  .size(62.dp)
                  .clip(CircleShape)
                  .background(campusColors.sakuraLightBlush)
                  .clickable(onClick = onPickAvatar)
                  .testTag("signup_avatar_picker"),
                contentAlignment = Alignment.Center,
              ) {
                if (avatarUri != null) {
                  AsyncImage(
                    model = avatarUri,
                    contentDescription = "Selected profile picture",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                  )
                } else {
                  Icon(Icons.Default.AddAPhoto, contentDescription = "Upload profile picture", tint = MaterialTheme.colorScheme.primary)
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text("Upload profile picture", style = MaterialTheme.typography.titleSmall)
                Text(
                  "Tap to choose a student photo (optional)",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
              value = fullName,
              onValueChange = onFullNameChange,
              label = { Text("Full name *") },
              leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = inputColors,
              modifier = Modifier.fillMaxWidth().testTag("signup_name_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))

            ExposedDropdownMenuBox(
              expanded = collegeMenuExpanded,
              onExpandedChange = onCollegeMenuExpandedChange,
            ) {
              OutlinedTextField(
                value = if (useCustomCollege) "Other College / University" else (selectedCollege?.name ?: "Select College"),
                onValueChange = {},
                readOnly = true,
                label = { Text("College name *") },
                leadingIcon = { Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = collegeMenuExpanded) },
                shape = RoundedCornerShape(14.dp),
                colors = inputColors,
                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
              )
              ExposedDropdownMenu(expanded = collegeMenuExpanded, onDismissRequest = { onCollegeMenuExpandedChange(false) }) {
                uiState.colleges.forEach { college ->
                  DropdownMenuItem(
                    text = { Text("${college.name} (${college.city})") },
                    onClick = { onSelectCollege(college, false) },
                  )
                }
                DropdownMenuItem(
                  text = { Text("Other College / University") },
                  onClick = { onSelectCollege(null, true) },
                )
              }
            }
            if (useCustomCollege) {
              Spacer(modifier = Modifier.height(10.dp))
              OutlinedTextField(
                value = customCollegeName,
                onValueChange = onCustomCollegeNameChange,
                label = { Text("Enter college name *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = inputColors,
                modifier = Modifier.fillMaxWidth(),
              )
            }
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
              value = signUpEmail,
              onValueChange = onSignUpEmailChange,
              label = { Text("Email address *") },
              supportingText = {
                val hint = if (institutionalDomainMatch) {
                  "Institutional domain detected — Verified Student badge unlocked!"
                } else {
                  "Use college email (.ac.in / .edu.in) for instant verification."
                }
                Text(hint, color = if (institutionalDomainMatch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
              },
              leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = inputColors,
              modifier = Modifier.fillMaxWidth().testTag("signup_email_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
              value = signUpPassword,
              onValueChange = onSignUpPasswordChange,
              label = { Text("Password *") },
              leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
              trailingIcon = {
                IconButton(onClick = onToggleSignUpPasswordVisible) {
                  Icon(if (signUpPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Toggle password")
                }
              },
              visualTransformation = if (signUpPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = inputColors,
              modifier = Modifier.fillMaxWidth().testTag("signup_password_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
              value = confirmPassword,
              onValueChange = onConfirmPasswordChange,
              label = { Text("Confirm password *") },
              leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
              trailingIcon = {
                IconButton(onClick = onToggleConfirmPasswordVisible) {
                  Icon(if (confirmPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Toggle confirm password")
                }
              },
              visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = inputColors,
              modifier = Modifier.fillMaxWidth().testTag("signup_confirm_password_input"),
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              ExposedDropdownMenuBox(
                expanded = courseMenuExpanded,
                onExpandedChange = onCourseMenuExpandedChange,
                modifier = Modifier.weight(1f),
              ) {
                OutlinedTextField(
                  value = selectedCourse,
                  onValueChange = {},
                  readOnly = true,
                  label = { Text("Course *") },
                  trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseMenuExpanded) },
                  shape = RoundedCornerShape(14.dp),
                  colors = inputColors,
                  modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                )
                ExposedDropdownMenu(expanded = courseMenuExpanded, onDismissRequest = { onCourseMenuExpandedChange(false) }) {
                  CampusPresets.courses.forEach { course ->
                    DropdownMenuItem(text = { Text(course) }, onClick = { onSelectCourse(course) })
                  }
                }
              }
              OutlinedTextField(
                value = branch,
                onValueChange = onBranchChange,
                label = { Text("Branch *") },
                placeholder = { Text("CSE, ECE") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = inputColors,
                modifier = Modifier.weight(1.1f).testTag("signup_branch_input"),
              )
            }
            Spacer(modifier = Modifier.height(10.dp))

            Text("Academic year", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              CampusPresets.academicYears.forEach { year ->
                FilterChip(
                  selected = selectedYear == year,
                  onClick = { onSelectYear(year) },
                  label = { Text(year) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = campusColors.mintContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                  ),
                )
              }
            }
            Spacer(modifier = Modifier.height(16.dp))

            AnimatedPrimaryAuthButton(
              label = "Create Account",
              isLoading = uiState.isAuthLoading,
              onClick = onSubmitSignUp,
              modifier = Modifier.testTag("signup_submit_btn"),
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
              TextButton(onClick = onSwitchToLogin, modifier = Modifier.testTag("back_to_login_bottom_btn")) {
                Text("Already have an account? Back to Login", color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AuthErrorBanner(message: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.errorContainer,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onErrorContainer,
      modifier = Modifier.padding(12.dp),
    )
  }
}

@Composable
private fun AnimatedPrimaryAuthButton(
  label: String,
  isLoading: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.98f else 1f,
    animationSpec = tween(120),
    label = "auth_btn_scale",
  )

  Button(
    onClick = onClick,
    enabled = !isLoading,
    interactionSource = interactionSource,
    colors = ButtonDefaults.buttonColors(
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = MaterialTheme.colorScheme.onPrimary,
    ),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier
      .fillMaxWidth()
      .height(52.dp)
      .scale(scale),
  ) {
    if (isLoading) {
      CircularProgressIndicator(
        modifier = Modifier.size(20.dp),
        color = MaterialTheme.colorScheme.onPrimary,
        strokeWidth = 2.dp,
      )
    } else {
      Text(label, style = MaterialTheme.typography.titleMedium)
    }
  }
}
