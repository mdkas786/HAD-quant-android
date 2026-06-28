package com.example.data.repository

import com.example.data.api.CoinCapApi
import com.example.data.model.CryptoAsset
import com.example.data.model.HistoryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CryptoRepository(private val api: CoinCapApi) {

    suspend fun getTopAssets(limit: Int = 50): Result<List<CryptoAsset>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getTopAssets(limit = limit)
            Result.success(response.data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchAssets(query: String, limit: Int = 15): Result<List<CryptoAsset>> = withContext(Dispatchers.IO) {
        try {
            val response = api.searchAssets(query = query, limit = limit)
            Result.success(response.data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAsset(id: String): Result<CryptoAsset> = withContext(Dispatchers.IO) {
        try {
            val response = api.getAsset(id = id)
            Result.success(response.data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAssetHistory(
        id: String,
        interval: String,
        start: Long,
        end: Long
    ): Result<List<HistoryPoint>> = withContext(Dispatchers.IO) {
        try {
            val response = api.getAssetHistory(id = id, interval = interval, start = start, end = end)
            Result.success(response.data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
