package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.model.CampusPresets
import com.example.data.model.College
import com.example.data.model.StudentProfile
import com.example.data.remote.ImageUploadHelper
import com.example.data.remote.SupabaseClientProvider
import com.example.data.remote.SupabaseConfig
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

@Serializable
private data class ProfileUpsertDto(
  val id: String,
  @SerialName("full_name") val fullName: String,
  @SerialName("college_id") val collegeId: String? = null,
  @SerialName("college_name") val collegeName: String,
  val course: String,
  val branch: String,
  @SerialName("academic_year") val academicYear: String,
  val bio: String = "",
  @SerialName("avatar_url") val avatarUrl: String? = null,
)

sealed interface AuthSessionState {
  data object Initializing : AuthSessionState
  data class Authenticated(val userId: String) : AuthSessionState
  data object Unauthenticated : AuthSessionState
}

class AuthRepository {
  private val client
    get() = SupabaseClientProvider.client

  val isConfigured: Boolean
    get() = SupabaseConfig.isConfigured

  fun observeAuthSession(): Flow<AuthSessionState> =
    client.auth.sessionStatus.map { status ->
      when (status) {
        SessionStatus.Initializing -> AuthSessionState.Initializing
        is SessionStatus.Authenticated -> {
          val id = status.session.user?.id
          if (id != null) AuthSessionState.Authenticated(id) else AuthSessionState.Unauthenticated
        }
        else -> AuthSessionState.Unauthenticated
      }
    }

  fun currentUserId(): String? =
    if (!isConfigured) null else client.auth.currentUserOrNull()?.id

  fun currentUserEmail(): String? =
    if (!isConfigured) null else client.auth.currentUserOrNull()?.email

  suspend fun fetchColleges(): List<College> {
    if (!isConfigured) return CampusPresets.defaultColleges
    return runCatching {
      client.from("colleges").select().decodeList<College>().ifEmpty {
        CampusPresets.defaultColleges
      }
    }.getOrDefault(CampusPresets.defaultColleges)
  }

  suspend fun signIn(emailInput: String, passwordInput: String): Result<StudentProfile?> = runCatching {
    require(isConfigured) { "Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets first." }
    client.auth.signInWith(Email) {
      email = emailInput.trim()
      password = passwordInput
    }
    val user = client.auth.currentUserOrNull() ?: error("Login did not return a user session.")
    var profile = fetchProfile(user.id)
    if (profile == null) {
      // Auto-hydrate missing profile from auth metadata (handles email-confirmation edge cases)
      val meta = user.userMetadata
      val metaName = meta?.get("full_name")?.jsonPrimitive?.contentOrNull?.takeIf { it.length >= 2 }
        ?: user.email?.substringBefore("@")?.takeIf { it.length >= 2 }
        ?: "Campus Student"
      val metaCollegeId = meta?.get("college_id")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
      val metaCollegeName = meta?.get("college_name")?.jsonPrimitive?.contentOrNull ?: ""
      val metaCourse = meta?.get("course")?.jsonPrimitive?.contentOrNull ?: "B.Tech"
      val metaBranch = meta?.get("branch")?.jsonPrimitive?.contentOrNull ?: ""
      val metaYear = meta?.get("academic_year")?.jsonPrimitive?.contentOrNull ?: "1st Year"
      runCatching {
        client.from("profiles").upsert(
          ProfileUpsertDto(
            id = user.id,
            fullName = metaName,
            collegeId = metaCollegeId,
            collegeName = metaCollegeName,
            course = metaCourse,
            branch = metaBranch,
            academicYear = metaYear,
          )
        )
      }
      profile = fetchProfile(user.id)
    }
    if (profile?.isSuspended == true) {
      client.auth.signOut()
      error("Your CampusLoop account is suspended. Contact campus moderation.")
    }
    heartbeatPresence()
    profile
  }

  suspend fun signUpStudent(
    context: Context,
    fullName: String,
    emailInput: String,
    passwordInput: String,
    college: College?,
    customCollegeName: String,
    course: String,
    branch: String,
    academicYear: String,
    avatarUri: Uri?,
  ): Result<Boolean> = runCatching {
    require(isConfigured) { "Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets first." }
    val trimmedEmail = emailInput.trim()
    val resolvedCollegeName = college?.name ?: customCollegeName.trim().ifBlank { "Indian College" }
    val resolvedCollegeId = college?.id?.takeIf { it.isNotBlank() && !it.startsWith("col-") }

    client.auth.signUpWith(Email) {
      email = trimmedEmail
      password = passwordInput
      data = buildJsonObject {
        put("full_name", fullName.trim())
        if (resolvedCollegeId != null) put("college_id", resolvedCollegeId)
        put("college_name", resolvedCollegeName)
        put("course", course)
        put("branch", branch.trim())
        put("academic_year", academicYear)
      }
    }
    val userId = client.auth.currentUserOrNull()?.id
    // If Supabase email confirmation is enabled and returns no active session yet, DB trigger handles initial profile
    if (userId == null) {
      return@runCatching false
    }

    val avatarUrl = avatarUri?.let { uri ->
      uploadAvatar(context, userId, uri).getOrNull()
    }

    client.from("profiles").upsert(
      ProfileUpsertDto(
        id = userId,
        fullName = fullName.trim(),
        collegeId = resolvedCollegeId,
        collegeName = resolvedCollegeName,
        course = course,
        branch = branch.trim(),
        academicYear = academicYear,
        avatarUrl = avatarUrl,
      )
    )
    heartbeatPresence()
    true
  }

  suspend fun sendPasswordReset(emailInput: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured yet." }
    client.auth.resetPasswordForEmail(emailInput.trim())
  }

  suspend fun resendVerificationEmail(emailInput: String): Result<Unit> = runCatching {
    require(isConfigured) { "Supabase is not configured yet." }
    client.auth.resendEmail(io.github.jan.supabase.auth.OtpType.Email.SIGNUP, emailInput.trim())
  }

  suspend fun signOut(): Result<Unit> = runCatching {
    if (isConfigured) client.auth.signOut()
  }

  suspend fun fetchProfile(userId: String): StudentProfile? {
    if (!isConfigured) return null
    return runCatching {
      client.from("profiles")
        .select { filter { eq("id", userId) } }
        .decodeSingleOrNull<StudentProfile>()
    }.getOrNull()
  }

  suspend fun heartbeatPresence() {
    if (!isConfigured) return
    runCatching { client.postgrest.rpc("heartbeat_presence") }
  }

  suspend fun updateProfile(
    context: Context,
    userId: String,
    fullName: String,
    college: College?,
    collegeNameFallback: String,
    course: String,
    branch: String,
    academicYear: String,
    bio: String,
    existingAvatarUrl: String?,
    newAvatarUri: Uri?,
  ): Result<StudentProfile> = runCatching {
    require(isConfigured) { "Supabase is not configured yet." }
    val finalAvatar = if (newAvatarUri != null) {
      uploadAvatar(context, userId, newAvatarUri).getOrThrow()
    } else existingAvatarUrl

    val resolvedCollegeId = college?.id?.takeIf { it.isNotBlank() && !it.startsWith("col-") }
    val resolvedCollegeName = college?.name ?: collegeNameFallback.trim()

    client.from("profiles").upsert(
      ProfileUpsertDto(
        id = userId,
        fullName = fullName.trim(),
        collegeId = resolvedCollegeId,
        collegeName = resolvedCollegeName,
        course = course,
        branch = branch.trim(),
        academicYear = academicYear,
        bio = bio.trim(),
        avatarUrl = finalAvatar,
      )
    )
    fetchProfile(userId) ?: error("Could not reload updated profile.")
  }

  private suspend fun uploadAvatar(context: Context, userId: String, uri: Uri): Result<String> = runCatching {
    val payload = ImageUploadHelper.validateAndCompress(context, uri).getOrThrow()
    val path = "$userId/avatar_${UUID.randomUUID()}.${payload.extension}"
    val bucket = client.storage.from("avatars")
    bucket.upload(path, payload.bytes) {
      upsert = true
      contentType = ContentType.Image.JPEG
    }
    bucket.publicUrl(path)
  }
}
