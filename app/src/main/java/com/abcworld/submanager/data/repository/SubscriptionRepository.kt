package com.abcworld.submanager.data.repository

import com.abcworld.submanager.data.db.dao.SubscriptionDao
import com.abcworld.submanager.data.db.entity.SubscriptionEntity
import com.abcworld.submanager.domain.model.Subscription
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SubscriptionRepository(private val dao: SubscriptionDao) {
    fun getAll(): Flow<List<Subscription>> = dao.getAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getById(id: Long): Subscription? = dao.getById(id)?.toDomain()

    suspend fun insert(subscription: Subscription): Long =
        dao.insert(SubscriptionEntity.fromDomain(subscription))

    suspend fun update(subscription: Subscription) =
        dao.update(SubscriptionEntity.fromDomain(subscription))

    suspend fun delete(subscription: Subscription) =
        dao.delete(SubscriptionEntity.fromDomain(subscription))

    suspend fun deleteAll() = dao.deleteAll()
}
