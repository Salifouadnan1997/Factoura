package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.InvoiceItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class InvoiceConverters {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    
    private val listType = Types.newParameterizedType(List::class.java, InvoiceItem::class.java)
    private val adapter = moshi.adapter<List<InvoiceItem>>(listType)

    @TypeConverter
    fun fromItemsList(items: List<InvoiceItem>?): String {
        return items?.let { adapter.toJson(it) } ?: "[]"
    }

    @TypeConverter
    fun toItemsList(json: String?): List<InvoiceItem> {
        if (json.isNullOrEmpty()) return emptyList()
        return try {
            adapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
