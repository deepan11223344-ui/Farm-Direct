package com.agon.app.data.sheets

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

/**
 * Google Apps Script Web App — free, no billing, no OAuth needed for public sheets.
 *
 * HOW TO SET UP (one-time, 5 minutes):
 * 1. Open your Google Sheet:
 *    https://docs.google.com/spreadsheets/d/1Y17MrdSEkhoqS3ZwNVdWSYQL33FZThBvGI0dFfxwN18
 * 2. Click Extensions → Apps Script
 * 3. Delete all existing code, paste the Apps Script code from:
 *    app/src/main/assets/apps_script.js  (created below)
 * 4. Click Deploy → New Deployment → Web App
 *    - Execute as: Me
 *    - Who has access: Anyone (anonymous)
 * 5. Copy the Web App URL and paste it as SHEETS_WEB_APP_URL below
 * 6. That's it — free, unlimited reads/writes to your sheet!
 */
const val SHEETS_WEB_APP_URL =
    "https://script.google.com/macros/s/AKfycbxPLACEHOLDER_REPLACE_WITH_YOUR_DEPLOYMENT_URL/exec"

// ===== REQUEST / RESPONSE models =====

data class SheetWriteRequest(
    @SerializedName("action")  val action: String,
    @SerializedName("sheet")   val sheet: String,
    @SerializedName("data")    val data: Map<String, Any?> = emptyMap(),
    @SerializedName("rowId")   val rowId: String = ""
)

data class SheetReadResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data")    val data: List<Map<String, Any?>> = emptyList(),
    @SerializedName("message") val message: String = ""
)

data class SheetWriteResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("rowIndex")val rowIndex: Int = -1,
    @SerializedName("message") val message: String = ""
)

// ===== RETROFIT INTERFACE =====
interface SheetsApiService {

    /** GET all rows from a sheet tab */
    @GET(".")
    suspend fun readSheet(
        @Query("action") action: String = "read",
        @Query("sheet")  sheet: String
    ): SheetReadResponse

    /** POST — insert or update a row */
    @POST(".")
    @retrofit2.http.FormUrlEncoded
    suspend fun writeRow(
        @Field("action")  action: String,
        @Field("sheet")   sheet: String,
        @Field("payload") payload: String   // JSON string
    ): SheetWriteResponse
}

object SheetsRetrofit {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    val service: SheetsApiService by lazy {
        Retrofit.Builder()
            .baseUrl(SHEETS_WEB_APP_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SheetsApiService::class.java)
    }
}

// Sheet tab names — must match exactly what Apps Script creates
object SheetTabs {
    const val USERS          = "Users"
    const val PRODUCTS       = "Products"
    const val ORDERS         = "Orders"
    const val ORDER_ITEMS    = "OrderItems"
    const val DELIVERY_TASKS = "DeliveryTasks"
    const val ACTIVITY_LOGS  = "ActivityLogs"
}
