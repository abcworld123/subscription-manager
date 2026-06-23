package com.abcworld.submanager.data.repository

import com.abcworld.submanager.data.db.dao.CategoryDao
import com.abcworld.submanager.data.db.entity.CategoryEntity
import com.abcworld.submanager.domain.model.Category
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CategoryRepository(private val dao: CategoryDao) {
    fun getAll(): Flow<List<Category>> = dao.getAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getById(id: Long): Category? = dao.getById(id)?.toDomain()

    suspend fun insert(category: Category): Long = dao.insert(CategoryEntity.fromDomain(category))

    suspend fun update(category: Category) = dao.update(CategoryEntity.fromDomain(category))

    suspend fun delete(category: Category) = dao.delete(CategoryEntity.fromDomain(category))

    suspend fun deleteAll() = dao.deleteAll()
}
