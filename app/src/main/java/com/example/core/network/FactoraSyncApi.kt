package com.example.core.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Replaceable remote synchronization contract.
 * Supabase or any custom REST backend can implement these endpoints without altering UI/domain code.
 */
data class SyncSnapshotDto(
    val businessId: Long,
    val clientTimestamp: Long,
    val invoicesCount: Int,
    val productsCount: Int,
    val customersCount: Int,
    val payloadVersion: Int = 1,
)

data class SyncResultDto(
    val status: String,
    val serverTimestamp: Long,
    val conflictsResolved: Int = 0,
)

interface FactoraSyncApi {
    @POST("v1/sync/push")
    suspend fun pushSnapshot(@Body snapshot: SyncSnapshotDto): Response<SyncResultDto>

    @GET("v1/sync/status")
    suspend fun checkStatus(@Query("businessId") businessId: Long): Response<SyncResultDto>
}

interface SyncGateway {
    suspend fun syncBusiness(snapshot: SyncSnapshotDto): Result<SyncResultDto>
}

/**
 * Safe offline-first implementation used until a remote backend URL is configured.
 * Keeps no hardcoded secrets or credentials in the client.
 */
class OfflineSyncGateway : SyncGateway {
    override suspend fun syncBusiness(snapshot: SyncSnapshotDto): Result<SyncResultDto> {
        return Result.success(
            SyncResultDto(
                status = "LOCAL_ONLY",
                serverTimestamp = System.currentTimeMillis(),
                conflictsResolved = 0,
            )
        )
    }
}

object SyncClientFactory {
    fun createRetrofitApi(baseUrl: String): FactoraSyncApi {
        val client = OkHttpClient.Builder()
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(FactoraSyncApi::class.java)
    }
}
