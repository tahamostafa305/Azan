package com.taha.azanquran.data.cloud

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.taha.azanquran.BuildConfig
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

/**
 * Logs structured JSON diagnostics for every Firestore failure so permission, schema,
 * and authentication issues can be traced immediately without leaking secrets or PII.
 */
fun handleFirestoreError(
  error: Exception,
  operationType: OperationType,
  path: String?,
): Exception {
  val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
  val providerList = JSONArray().apply {
    currentUser?.providerData?.forEach { info ->
      put(
        JSONObject().apply {
          put("providerId", info.providerId)
        }
      )
    }
  }
  val errInfo = JSONObject().apply {
    put("error", error.message ?: error.toString())
    put("operationType", operationType.value)
    put("path", path ?: JSONObject.NULL)
    put(
      "authInfo",
      JSONObject().apply {
        put("isSignedIn", currentUser != null)
        if (BuildConfig.DEBUG) {
          put("userId", currentUser?.uid ?: JSONObject.NULL)
        }
        put("emailVerified", currentUser?.isEmailVerified ?: false)
        put("isAnonymous", currentUser?.isAnonymous ?: false)
        put("providerInfo", providerList)
      },
    )
  }
  Log.e("FirestoreError", errInfo.toString(), error)
  return error
}
