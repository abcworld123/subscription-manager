package com.abcworld.submanager.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.abcworld.submanager.domain.model.Category

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val colorHex: String
) {
    fun toDomain() = Category(id = id, name = name, colorHex = colorHex)

    companion object {
        fun fromDomain(category: Category) = CategoryEntity(
            id = category.id,
            name = category.name,
            colorHex = category.colorHex
        )
    }
}
