package com.example.data.db

import androidx.room.TypeConverter
import com.example.model.Subject
import org.json.JSONArray

class Converters {
    @TypeConverter
    fun fromStringList(list: List<String>?): String {
        if (list == null) return "[]"
        val array = JSONArray()
        list.forEach { array.put(it) }
        return array.toString()
    }

    @TypeConverter
    fun toStringList(data: String?): List<String> {
        if (data.isNullOrEmpty()) return emptyList()
        val list = mutableListOf<String>()
        try {
            val array = JSONArray(data)
            for (i in 0 until array.length()) {
                list.add(array.getString(i))
            }
        } catch (_: Exception) {}
        return list
    }

    @TypeConverter
    fun fromIntList(list: List<Int>?): String {
        if (list == null) return "[]"
        val array = JSONArray()
        list.forEach { array.put(it) }
        return array.toString()
    }

    @TypeConverter
    fun toIntList(data: String?): List<Int> {
        if (data.isNullOrEmpty()) return emptyList()
        val list = mutableListOf<Int>()
        try {
            val array = JSONArray(data)
            for (i in 0 until array.length()) {
                list.add(array.getInt(i))
            }
        } catch (_: Exception) {}
        return list
    }

    @TypeConverter
    fun fromDifficultyLevel(level: DifficultyLevel?): String {
        return level?.name ?: DifficultyLevel.EASY.name
    }

    @TypeConverter
    fun toDifficultyLevel(name: String?): DifficultyLevel {
        return try {
            name?.let { DifficultyLevel.valueOf(it) } ?: DifficultyLevel.EASY
        } catch (_: Exception) {
            DifficultyLevel.EASY
        }
    }

    @TypeConverter
    fun fromSubject(subject: Subject?): String {
        return subject?.name ?: Subject.CHINESE.name
    }

    @TypeConverter
    fun toSubject(name: String?): Subject {
        return try {
            name?.let { Subject.valueOf(it) } ?: Subject.CHINESE
        } catch (_: Exception) {
            Subject.CHINESE
        }
    }
}
