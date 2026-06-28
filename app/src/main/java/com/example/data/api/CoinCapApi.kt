package com.example.data.api

import com.example.data.model.CoinCapResponse
import com.example.data.model.HistoryResponse
import com.example.data.model.SingleAssetResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface CoinCapApi {

    @GET("assets")
    suspend fun getTopAssets(
        @Header("Authorization") auth: String = "Bearer f4577307549a47c784eee10522988fa8",
        @Query("limit") limit: Int = 50
    ): CoinCapResponse

    @GET("assets")
    suspend fun searchAssets(
        @Header("Authorization") auth: String = "Bearer f4577307549a47c784eee10522988fa8",
        @Query("search") query: String,
        @Query("limit") limit: Int = 15
    ): CoinCapResponse

    @GET("assets/{id}")
    suspend fun getAsset(
        @Header("Authorization") auth: String = "Bearer f4577307549a47c784eee10522988fa8",
        @Path("id") id: String
    ): SingleAssetResponse

    @GET("assets/{id}/history")
    suspend fun getAssetHistory(
        @Header("Authorization") auth: String = "Bearer f4577307549a47c784eee10522988fa8",
        @Path("id") id: String,
        @Query("interval") interval: String,
        @Query("start") start: Long,
        @Query("end") end: Long
    ): HistoryResponse
}
