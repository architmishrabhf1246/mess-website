package com.architmishra.messledger.data

import com.architmishra.messledger.domain.MessCreditEngine
import com.architmishra.messledger.model.FoodItem
import com.architmishra.messledger.model.MealCategory
import com.architmishra.messledger.model.MealLog
import com.architmishra.messledger.model.MonthRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class CloudLedgerSnapshot(
  val months: List<MonthRecord> = emptyList(),
  val foodItems: List<FoodItem> = emptyList(),
  val logs: List<MealLog> = emptyList()
)

class MessFirebaseRepository(
  private val auth: FirebaseAuth = Firebase.auth,
  private val db: FirebaseFirestore = Firebase.firestore
) {

  val currentUserFlow: Flow<FirebaseUser?> = callbackFlow {
    trySend(auth.currentUser)
    val listener = FirebaseAuth.AuthStateListener { fa ->
      trySend(fa.currentUser)
    }
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
  }

  fun currentUser(): FirebaseUser? = auth.currentUser

  suspend fun signInWithGoogleIdToken(idToken: String): FirebaseUser {
    val credential = GoogleAuthProvider.getCredential(idToken, null)
    val result = auth.signInWithCredential(credential).await()
    val user = result.user ?: error("Google sign-in returned no user.")
    syncUserProfile(user, provider = "google")
    return user
  }

  suspend fun signInWithEmailOnly(email: String, password: String): FirebaseUser {
    val cleanEmail = email.trim().lowercase()
    val result = try {
      auth.signInWithEmailAndPassword(cleanEmail, password).await()
    } catch (err: Exception) {
      val code = (err as? com.google.firebase.auth.FirebaseAuthException)?.errorCode
      if (
        err is FirebaseAuthInvalidUserException ||
        code == "ERROR_USER_NOT_FOUND" ||
        code == "ERROR_WRONG_PASSWORD" ||
        code == "ERROR_INVALID_CREDENTIAL"
      ) {
        throw IllegalArgumentException(
          "Wrong email or password. If you are new, switch to \"New User\" above."
        )
      }
      throw err
    }
    val user = result.user ?: error("Email sign-in failed.")
    syncUserProfile(user, provider = "password")
    return user
  }

  suspend fun registerWithEmail(
    email: String,
    password: String,
    displayName: String
  ): FirebaseUser {
    val cleanEmail = email.trim().lowercase()
    val cleanName = displayName.trim()
    val result = try {
      val created = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
      if (cleanName.isNotEmpty()) {
        created.user?.updateProfile(userProfileChangeRequest { this.displayName = cleanName })
          ?.await()
      }
      created
    } catch (err: Exception) {
      if (err is FirebaseAuthUserCollisionException) {
        throw IllegalArgumentException(
          "An account with this email already exists. Switch to \"Existing User\" or use Continue with Google."
        )
      }
      throw err
    }
    val user = result.user ?: error("Could not create account.")
    syncUserProfile(user, provider = "password", overrideName = cleanName.ifBlank { null })
    return user
  }

  fun signOut() {
    auth.signOut()
  }

  private suspend fun syncUserProfile(
    user: FirebaseUser,
    provider: String,
    overrideName: String? = null
  ) {
    val email = (user.email ?: return).trim().lowercase()
    val name = (overrideName ?: user.displayName ?: email.substringBefore("@"))
      .trim()
      .ifBlank { "User" }
      .take(80)
    db.collection("users").document(user.uid).set(
      mapOf(
        "email" to email,
        "name" to name,
        "provider" to provider,
        "updatedAt" to MessCreditEngine.isoNow()
      )
    ).await()
  }

  fun observeUserLedger(uid: String): Flow<CloudLedgerSnapshot> {
    val monthsFlow = callbackFlow {
      val reg = db.collection("users").document(uid).collection("months")
        .addSnapshotListener { snap, err ->
          if (err != null) {
            close(err)
            return@addSnapshotListener
          }
          val list = snap?.documents?.mapNotNull { doc ->
            val mk = doc.getString("monthKey") ?: doc.id
            MonthRecord(
              monthKey = mk,
              monthlyQuota = MessCreditEngine.roundCredits(doc.getDouble("monthlyQuota") ?: 0.0),
              quotaSetForMonth = doc.getBoolean("quotaSetForMonth") ?: false,
              updatedAt = doc.getString("updatedAt") ?: ""
            )
          }.orEmpty()
          trySend(list)
        }
      awaitClose { reg.remove() }
    }

    val itemsFlow = callbackFlow {
      val reg = db.collection("users").document(uid).collection("foodItems")
        .addSnapshotListener { snap, err ->
          if (err != null) {
            close(err)
            return@addSnapshotListener
          }
          val list = snap?.documents?.map { doc ->
            FoodItem(
              id = doc.id,
              name = doc.getString("name") ?: "",
              rate = MessCreditEngine.roundCredits(doc.getDouble("rate") ?: 0.0),
              category = MealCategory.fromLabel(doc.getString("category")).label,
              createdAt = doc.getString("createdAt") ?: "",
              updatedAt = doc.getString("updatedAt") ?: ""
            )
          }.orEmpty().sortedByDescending { it.createdAt }
          trySend(list)
        }
      awaitClose { reg.remove() }
    }

    val logsFlow = callbackFlow {
      val reg = db.collection("users").document(uid).collection("logs")
        .addSnapshotListener { snap, err ->
          if (err != null) {
            close(err)
            return@addSnapshotListener
          }
          val list = snap?.documents?.map { doc ->
            val date = doc.getString("date") ?: ""
            MealLog(
              id = doc.id,
              itemId = doc.getString("itemId") ?: "",
              name = doc.getString("name") ?: "Meal",
              rate = MessCreditEngine.roundCredits(doc.getDouble("rate") ?: 0.0),
              category = MealCategory.fromLabel(doc.getString("category")).label,
              date = date,
              monthKey = doc.getString("monthKey") ?: date.take(7),
              timestamp = doc.getString("timestamp") ?: ""
            )
          }.orEmpty().sortedByDescending { it.timestamp }
          trySend(list)
        }
      awaitClose { reg.remove() }
    }

    return combine(monthsFlow, itemsFlow, logsFlow) { months, items, logs ->
      CloudLedgerSnapshot(months = months, foodItems = items, logs = logs)
    }
  }

  suspend fun saveMonthQuota(uid: String, monthKey: String, monthlyQuota: Double) {
    val cleanQuota = MessCreditEngine.roundCredits(monthlyQuota)
    db.collection("users").document(uid).collection("months").document(monthKey)
      .set(
        mapOf(
          "monthKey" to monthKey,
          "monthlyQuota" to cleanQuota,
          "quotaSetForMonth" to true,
          "updatedAt" to MessCreditEngine.isoNow()
        )
      ).await()
  }

  suspend fun addFoodItem(
    uid: String,
    name: String,
    rate: Double,
    category: MealCategory
  ): FoodItem {
    val cleanName = name.trim().take(80)
    val cleanRate = MessCreditEngine.roundCredits(rate)
    val nowIso = MessCreditEngine.isoNow()
    val id = "item_${UUID.randomUUID()}"
    db.collection("users").document(uid).collection("foodItems").document(id)
      .set(
        mapOf(
          "name" to cleanName,
          "rate" to cleanRate,
          "category" to category.label,
          "createdAt" to nowIso,
          "updatedAt" to nowIso
        )
      ).await()
    return FoodItem(
      id = id,
      name = cleanName,
      rate = cleanRate,
      category = category.label,
      createdAt = nowIso,
      updatedAt = nowIso
    )
  }

  suspend fun updateFoodItem(
    uid: String,
    itemId: String,
    name: String,
    rate: Double,
    category: MealCategory
  ) {
    db.collection("users").document(uid).collection("foodItems").document(itemId)
      .update(
        mapOf(
          "name" to name.trim().take(80),
          "rate" to MessCreditEngine.roundCredits(rate),
          "category" to category.label,
          "updatedAt" to MessCreditEngine.isoNow()
        )
      ).await()
  }

  suspend fun deleteFoodItem(uid: String, itemId: String) {
    db.collection("users").document(uid).collection("foodItems").document(itemId)
      .delete().await()
  }

  suspend fun createLogs(uid: String, item: FoodItem, dateKey: String, count: Int) {
    if (count <= 0) return
    val batch = db.batch()
    val logsRef = db.collection("users").document(uid).collection("logs")
    val monthKey = dateKey.take(7)
    repeat(count) { idx ->
      val logId = "log_${UUID.randomUUID()}"
      val ts = MessCreditEngine.isoNow()
      batch.set(
        logsRef.document(logId),
        mapOf(
          "itemId" to item.id,
          "name" to item.name.take(80),
          "rate" to MessCreditEngine.roundCredits(item.rate),
          "category" to item.category,
          "date" to dateKey,
          "monthKey" to monthKey,
          "timestamp" to ts
        )
      )
    }
    batch.commit().await()
  }

  suspend fun deleteLogs(uid: String, logIds: List<String>) {
    if (logIds.isEmpty()) return
    val batch = db.batch()
    val logsRef = db.collection("users").document(uid).collection("logs")
    logIds.forEach { id -> batch.delete(logsRef.document(id)) }
    batch.commit().await()
  }
}
